# sPay Transaction Flows

This document provides detailed flowcharts and step-by-step explanations for each type of transaction in the sPay application.

## Table of Contents
1. [User Registration Flow](#user-registration-flow)
2. [User Login Flow](#user-login-flow)
3. [Add Money to Wallet Flow](#add-money-to-wallet-flow)
4. [Withdraw Money Flow](#withdraw-money-flow)
5. [Send Money Flow](#send-money-flow)
6. [Bill Payment Flow](#bill-payment-flow)
7. [Money Request Creation Flow](#money-request-creation-flow)
8. [Money Request Payment Flow](#money-request-payment-flow)
9. [Idempotency Handling Flow](#idempotency-handling-flow)

---

## User Registration Flow

### Overview
Creates a new user account and automatically creates an associated wallet.

### Flow Diagram
```
┌─────────────┐
│   Client    │
└──────┬──────┘
       │
       │ POST /api/v1/users/register
       │ {email, phone, password, firstName, lastName, accountType}
       │
       ▼
┌──────────────────┐
│ UserController   │
└────────┬─────────┘
         │
         │ validate request
         │
         ▼
┌──────────────────┐
│  UserService     │
└────────┬─────────┘
         │
         ├──► Check if email exists ──► YES ──► Throw DuplicateUserException
         │                            │
         │                            NO
         │                            │
         ├──► Check if phone exists ──► YES ──► Throw DuplicateUserException
         │                            │
         │                            NO
         │                            │
         ├──► Generate unique PayPal ID (PAY_USER_XXXXXXXXX)
         │
         ├──► Encrypt password using BCrypt
         │
         ├──► Create User entity
         │    - paypalId, email, phone, passwordHash
         │    - firstName, lastName, accountType
         │    - kycStatus = PENDING
         │    - status = ACTIVE
         │
         ├──► Save User to database
         │
         ├──► Create Wallet entity
         │    - userId = user.id
         │    - balance = 0.00
         │    - currency = INR
         │    - status = ACTIVE
         │
         ├──► Save Wallet to database
         │
         ├──► Generate JWT token
         │
         ▼
┌──────────────────┐
│  Return Response │
│  - token         │
│  - paypalId      │
│  - email         │
│  - firstName     │
│  - lastName      │
└──────────────────┘
```

### Steps
1. Client sends registration request with user details
2. Controller validates request format
3. Service checks if email/phone already exists
4. Generate unique PayPal ID
5. Encrypt password with BCrypt
6. Create and save User entity
7. Create and save Wallet entity with zero balance
8. Generate JWT token for immediate login
9. Return authentication response

### Database State After Registration
```
Users Table:
+------+----------------+------------------+-------------+--------+--------------+
| id   | paypalId       | email            | phone       | status | kycStatus    |
+------+----------------+------------------+-------------+--------+--------------+
| uuid | PAY_USER_12345 | user@example.com | 9876543210  | ACTIVE | PENDING      |
+------+----------------+------------------+-------------+--------+--------------+

Wallets Table:
+------+---------+---------+----------+--------+
| id   | userId  | balance | currency | status |
+------+---------+---------+----------+--------+
| uuid | uuid    | 0.00    | INR      | ACTIVE |
+------+---------+---------+----------+--------+
```

---

## User Login Flow

### Flow Diagram
```
┌─────────────┐
│   Client    │
└──────┬──────┘
       │
       │ POST /api/v1/users/login
       │ {email, password}
       │
       ▼
┌──────────────────┐
│ UserController   │
└────────┬─────────┘
         │
         ▼
┌──────────────────┐
│  UserService     │
└────────┬─────────┘
         │
         ├──► Find user by email ──► NOT FOUND ──► Throw UserNotFoundException
         │                        │
         │                        FOUND
         │                        │
         ├──► Verify password ────► INVALID ──► Throw UserNotFoundException
         │                        │
         │                        VALID
         │                        │
         ├──► Check account status ──► SUSPENDED ──► Throw UserNotFoundException
         │                          │
         │                          ACTIVE
         │                          │
         ├──► Update lastLoginAt = now()
         │
         ├──► Generate JWT token
         │
         ▼
┌──────────────────┐
│  Return Response │
│  - token         │
│  - paypalId      │
│  - email         │
│  - firstName     │
│  - lastName      │
└──────────────────┘
```

---

## Add Money to Wallet Flow

### Overview
User adds money to their wallet from external payment sources (Debit Card, UPI, Net Banking).

### Flow Diagram
```
┌─────────────┐
│   Client    │
└──────┬──────┘
       │
       │ POST /api/v1/wallet/add-money
       │ {amount, paymentMethod, idempotencyKey}
       │ Authorization: Bearer <token>
       │
       ▼
┌──────────────────┐
│ Security Filter  │ ──► Validate JWT ──► INVALID ──► 401 Unauthorized
└────────┬─────────┘                   │
         │                             VALID
         │                             │
         ▼                             ▼
┌──────────────────┐            Extract email
│PaymentController │            from token
└────────┬─────────┘
         │
         ▼
┌──────────────────┐
│ PaymentService   │
└────────┬─────────┘
         │
         ├──► Get user by email
         │
         ├──► Check idempotency key exists ──► YES ──► Return existing order
         │                                   │
         │                                   NO
         │                                   │
         ├──► Validate amount >= 100 ──► NO ──► Throw ValidationException
         │                             │
         │                             YES
         │                             │
         ├──► Check transaction limits
         │    - Individual: max 25,000 per transaction
         │    - Business: max 2,00,000 per transaction
         │
         ├──► Create Order entity
         │    - orderType = ADD_MONEY
         │    - amount, paymentMethod
         │    - status = PENDING
         │    - idempotencyKey
         │    - userId
         │
         ├──► Save Order to database
         │
         ├──► Simulate payment gateway processing
         │    (In production: integrate with actual gateway)
         │
         │    Payment Success?
         │         │
         │    ┌────┴────┐
         │    │         │
         │   YES       NO
         │    │         │
         │    ▼         ▼
         │  Process   Mark order FAILED
         │  Success   Return response
         │    │
         │    ├──► Start Database Transaction
         │    │
         │    ├──► Get wallet with PESSIMISTIC_WRITE lock
         │    │
         │    ├──► Calculate new balance
         │    │    balanceBefore = wallet.balance
         │    │    balanceAfter = balanceBefore + amount
         │    │
         │    ├──► Update wallet balance
         │    │
         │    ├──► Create Transaction entity
         │    │    - orderId, toUserId
         │    │    - type = CREDIT
         │    │    - amount, balanceBefore, balanceAfter
         │    │    - description = "Money added to wallet"
         │    │    - status = SUCCESS
         │    │
         │    ├──► Save Transaction
         │    │
         │    ├──► Update Order status = COMPLETED
         │    │    completedAt = now()
         │    │
         │    ├──► Commit transaction
         │    │
         │    ▼
┌──────────────────────┐
│  Return OrderResponse│
│  - id, orderType     │
│  - amount, status    │
│  - paymentMethod     │
│  - createdAt         │
│  - completedAt       │
└──────────────────────┘
```

### Database State After Add Money (Success)
```
Orders Table:
+------+---------+------------+--------+----------+---------------+------------------+
| id   | userId  | orderType  | amount | status   | paymentMethod | idempotencyKey   |
+------+---------+------------+--------+----------+---------------+------------------+
| uuid | uuid    | ADD_MONEY  | 1000   | COMPLETED| UPI           | add-money-123    |
+------+---------+------------+--------+----------+---------------+------------------+

Wallets Table:
+------+---------+---------+----------+
| id   | userId  | balance | currency |
+------+---------+---------+----------+
| uuid | uuid    | 1000.00 | INR      |
+------+---------+---------+----------+

Transactions Table:
+------+---------+------------+--------+---------------+--------------+--------+
| id   | orderId | type       | amount | balanceBefore | balanceAfter | status |
+------+---------+------------+--------+---------------+--------------+--------+
| uuid | uuid    | CREDIT     | 1000   | 0.00          | 1000.00      | SUCCESS|
+------+---------+------------+--------+---------------+--------------+--------+
```

---

## Withdraw Money Flow

### Flow Diagram
```
┌─────────────┐
│   Client    │
└──────┬──────┘
       │
       │ POST /api/v1/wallet/withdraw
       │ {amount, paymentMethodId, idempotencyKey}
       │ Authorization: Bearer <token>
       │
       ▼
┌──────────────────┐
│ Security Filter  │ ──► Validate JWT
└────────┬─────────┘
         │
         ▼
┌──────────────────┐
│PaymentController │
└────────┬─────────┘
         │
         ▼
┌──────────────────┐
│ PaymentService   │
└────────┬─────────┘
         │
         ├──► Get user by email
         │
         ├──► Check idempotency key ──► EXISTS ──► Return existing order
         │                            │
         │                            NOT EXISTS
         │                            │
         ├──► Validate amount >= 500 ──► NO ──► Throw ValidationException
         │                             │
         │                             YES
         │                             │
         ├──► Get wallet balance
         │
         ├──► Check sufficient balance ──► NO ──► Throw InsufficientBalanceException
         │                                │
         │                                YES
         │                                │
         ├──► Get and validate payment method
         │    - Must be BANK_ACCOUNT type
         │    - Must be verified
         │    - Must belong to user
         │
         ├──► Create Order entity
         │    - orderType = WITHDRAW
         │    - status = PENDING
         │
         ├──► Save Order
         │
         ├──► Start Database Transaction
         │
         ├──► Get wallet with PESSIMISTIC_WRITE lock
         │
         ├──► Calculate new balance
         │    balanceBefore = wallet.balance
         │    balanceAfter = balanceBefore - amount - withdrawalFee
         │    (withdrawalFee = 10 INR)
         │
         ├──► Update wallet balance
         │
         ├──► Create Transaction entity (Debit)
         │    - type = DEBIT
         │    - amount = amount + fee
         │    - description = "Withdrawal to bank"
         │    - status = SUCCESS
         │
         ├──► Save Transaction
         │
         ├──► Update Order status = COMPLETED
         │
         ├──► Commit transaction
         │
         ├──► Initiate bank transfer (async)
         │    (In production: integrate with banking API)
         │
         ▼
┌──────────────────────┐
│  Return OrderResponse│
└──────────────────────┘
```

### Database State After Withdrawal
```
Orders Table:
+------+---------+------------+--------+-----------+---------------+
| id   | userId  | orderType  | amount | status    | paymentMethod |
+------+---------+------------+--------+-----------+---------------+
| uuid | uuid    | WITHDRAW   | 500    | COMPLETED | BANK_ACCOUNT  |
+------+---------+------------+--------+-----------+---------------+

Wallets Table (balance reduced by amount + fee):
+------+---------+---------+
| id   | userId  | balance |
+------+---------+---------+
| uuid | uuid    | 490.00  | (1000 - 500 - 10 fee)
+------+---------+---------+

Transactions Table:
+------+---------+-------+--------+---------------+--------------+
| id   | orderId | type  | amount | balanceBefore | balanceAfter |
+------+---------+-------+--------+---------------+--------------+
| uuid | uuid    | DEBIT | 510    | 1000.00       | 490.00       |
+------+---------+-------+--------+---------------+--------------+
```

---

## Send Money Flow

### Overview
Transfer money from one user's wallet to another user's wallet.

### Flow Diagram
```
┌─────────────┐
│   Client    │
└──────┬──────┘
       │
       │ POST /api/v1/payments/send-money
       │ {recipientIdentifier, amount, description, idempotencyKey}
       │ Authorization: Bearer <token>
       │
       ▼
┌──────────────────┐
│ Security Filter  │
└────────┬─────────┘
         │
         ▼
┌──────────────────┐
│PaymentController │
└────────┬─────────┘
         │
         ▼
┌──────────────────┐
│ PaymentService   │
└────────┬─────────┘
         │
         ├──► Get sender by email (from token)
         │
         ├──► Check idempotency key ──► EXISTS ──► Return existing order
         │                            │
         │                            NOT EXISTS
         │                            │
         ├──► Find recipient by identifier
         │    (Try PayPal ID → Email → Phone)
         │    │
         │    ├──► NOT FOUND ──► Throw UserNotFoundException
         │    │
         │    FOUND
         │    │
         ├──► Validate recipient != sender
         │
         ├──► Validate amount >= 1 ──► NO ──► Throw ValidationException
         │                          │
         │                          YES
         │                          │
         ├──► Check transaction limits
         │    - Individual: max 25,000 per transaction
         │    - Business: max 2,00,000 per transaction
         │
         ├──► Check sender wallet balance ──► INSUFFICIENT ──► Throw InsufficientBalanceException
         │                                  │
         │                                  SUFFICIENT
         │                                  │
         ├──► Create Order entity
         │    - orderType = SEND_MONEY
         │    - status = PENDING
         │    - paymentMethod = WALLET
         │
         ├──► Save Order
         │
         ├──► Start Database Transaction
         │    (ACID properties ensure atomicity)
         │
         ├──► Get sender wallet with PESSIMISTIC_WRITE lock
         │
         ├──► Get recipient wallet with PESSIMISTIC_WRITE lock
         │
         ├──► Debit from sender
         │    senderBalanceBefore = senderWallet.balance
         │    senderBalanceAfter = senderBalanceBefore - amount
         │    senderWallet.balance = senderBalanceAfter
         │
         ├──► Credit to recipient
         │    recipientBalanceBefore = recipientWallet.balance
         │    recipientBalanceAfter = recipientBalanceBefore + amount
         │    recipientWallet.balance = recipientBalanceAfter
         │
         ├──► Save both wallets
         │
         ├──► Create Transaction (Sender - DEBIT)
         │    - orderId, fromUserId = sender.id
         │    - type = DEBIT
         │    - amount, balanceBefore, balanceAfter
         │    - description = "Sent to {recipient}"
         │    - status = SUCCESS
         │
         ├──► Create Transaction (Recipient - CREDIT)
         │    - orderId, toUserId = recipient.id
         │    - type = CREDIT
         │    - amount, balanceBefore, balanceAfter
         │    - description = "Received from {sender}"
         │    - status = SUCCESS
         │
         ├──► Save both transactions
         │
         ├──► Update Order status = COMPLETED
         │
         ├──► Commit transaction
         │    (All or nothing - if any step fails, entire transaction rolls back)
         │
         ▼
┌──────────────────────┐
│  Return OrderResponse│
└──────────────────────┘
```

### Database State After Send Money
```
Orders Table:
+------+----------+------------+--------+-----------+---------------+
| id   | userId   | orderType  | amount | status    | paymentMethod |
+------+----------+------------+--------+-----------+---------------+
| uuid | sender   | SEND_MONEY | 250    | COMPLETED | WALLET        |
+------+----------+------------+--------+-----------+---------------+

Wallets Table:
+------+----------+---------+
| id   | userId   | balance |
+------+----------+---------+
| uuid | sender   | 240.00  | (490 - 250)
| uuid | recipient| 250.00  | (0 + 250)
+------+----------+---------+

Transactions Table:
+------+---------+------------+----------+--------+--------+---------------+--------------+
| id   | orderId | fromUserId | toUserId | type   | amount | balanceBefore | balanceAfter |
+------+---------+------------+----------+--------+--------+---------------+--------------+
| uuid | uuid    | sender     | NULL     | DEBIT  | 250    | 490.00        | 240.00       |
| uuid | uuid    | NULL       | recipient| CREDIT | 250    | 0.00          | 250.00       |
+------+---------+------------+----------+--------+--------+---------------+--------------+
```

### Rollback Scenario
If any step fails during the transaction:
```
Example: Insufficient balance discovered after order creation

1. Order created with status = PENDING
2. Transaction started
3. Sender wallet locked
4. Check balance → INSUFFICIENT
5. Transaction ROLLED BACK
6. Order status remains PENDING (can be marked as FAILED)
7. No changes to wallet balances
8. No transaction records created
9. Exception thrown to client
```

---

## Bill Payment Flow

### Flow Diagram
```
┌─────────────┐
│   Client    │
└──────┬──────┘
       │
       │ POST /api/v1/payments/bill-payment
       │ {billerName, billerCategory, billerId, consumerNumber,
       │  billAmount, dueDate, paymentMethod, idempotencyKey}
       │ Authorization: Bearer <token>
       │
       ▼
┌──────────────────┐
│ Security Filter  │
└────────┬─────────┘
         │
         ▼
┌──────────────────┐
│PaymentController │
└────────┬─────────┘
         │
         ▼
┌──────────────────┐
│ PaymentService   │
└────────┬─────────┘
         │
         ├──► Get user by email
         │
         ├──► Check idempotency key ──► EXISTS ──► Return existing order
         │                            │
         │                            NOT EXISTS
         │                            │
         ├──► Validate bill amount >= 1
         │
         ├──► Determine payment method
         │    │
         │    ├─► WALLET
         │    │   │
         │    │   ├──► Check wallet balance
         │    │   │    INSUFFICIENT ──► Throw InsufficientBalanceException
         │    │   │    SUFFICIENT ──► Continue
         │    │   │
         │    │   └──► No convenience fee
         │    │
         │    └─► DEBIT_CARD / UPI / NET_BANKING
         │        │
         │        ├──► Validate payment method details
         │        │
         │        └──► Apply 1% convenience fee
         │
         ├──► Calculate total amount
         │    totalAmount = billAmount + convenienceFee
         │
         ├──► Create Order entity
         │    - orderType = BILL_PAYMENT
         │    - amount = totalAmount
         │    - status = PENDING
         │    - paymentMethod
         │
         ├──► Save Order
         │
         ├──► Create BillPayment entity
         │    - orderId, userId
         │    - billerName, billerCategory
         │    - billerId, consumerNumber
         │    - billAmount, dueDate
         │    - status = PENDING
         │
         ├──► Save BillPayment
         │
         ├──► Process payment based on method
         │    │
         │    ├─► If WALLET
         │    │   │
         │    │   ├──► Start Database Transaction
         │    │   │
         │    │   ├──► Get wallet with lock
         │    │   │
         │    │   ├──► Debit amount from wallet
         │    │   │
         │    │   ├──► Create Transaction (DEBIT)
         │    │   │
         │    │   └──► Commit
         │    │
         │    └─► If CARD/UPI/NET_BANKING
         │        │
         │        └──► Simulate payment gateway
         │
         ├──► Simulate biller integration
         │    (In production: integrate with biller's API)
         │    │
         │    └──► Send payment to biller
         │
         ├──► Update Order status = COMPLETED
         │    completedAt = now()
         │
         ├──► Update BillPayment status = PAID
         │    paidAt = now()
         │
         ▼
┌──────────────────────┐
│  Return OrderResponse│
└──────────────────────┘
```

### Database State After Bill Payment
```
Orders Table:
+------+---------+--------------+--------+-----------+---------------+
| id   | userId  | orderType    | amount | status    | paymentMethod |
+------+---------+--------------+--------+-----------+---------------+
| uuid | uuid    | BILL_PAYMENT | 1500   | COMPLETED | WALLET        |
+------+---------+--------------+--------+-----------+---------------+

BillPayments Table:
+------+---------+---------+------------------------+----------+-----------+--------+
| id   | orderId | userId  | billerName             | category | billAmount| status |
+------+---------+---------+------------------------+----------+-----------+--------+
| uuid | uuid    | uuid    | State Electricity Board| UTILITY  | 1500.00   | PAID   |
+------+---------+---------+------------------------+----------+-----------+--------+

Wallets Table:
+------+---------+---------+
| id   | userId  | balance |
+------+---------+---------+
| uuid | uuid    | -1260.00| (240 - 1500) [Would fail if negative!]
+------+---------+---------+

Transactions Table:
+------+---------+-------+--------+---------------+--------------+
| id   | orderId | type  | amount | balanceBefore | balanceAfter |
+------+---------+-------+--------+---------------+--------------+
| uuid | uuid    | DEBIT | 1500   | 240.00        | -1260.00     |
+------+---------+-------+--------+---------------+--------------+
```

---

## Money Request Creation Flow

### Flow Diagram
```
┌─────────────┐
│   Client    │
└──────┬──────┘
       │
       │ POST /api/v1/money-requests/create
       │ {recipientIdentifier, amount, description, dueDate}
       │ Authorization: Bearer <token>
       │
       ▼
┌──────────────────────┐
│ Security Filter      │
└────────┬─────────────┘
         │
         ▼
┌──────────────────────┐
│MoneyRequestController│
└────────┬─────────────┘
         │
         ▼
┌──────────────────────┐
│MoneyRequestService   │
└────────┬─────────────┘
         │
         ├──► Get requester by email (from token)
         │
         ├──► Find recipient by identifier
         │    (PayPal ID → Email → Phone)
         │    │
         │    ├──► NOT FOUND ──► Throw UserNotFoundException
         │    │
         │    FOUND
         │    │
         ├──► Validate recipient != requester
         │
         ├──► Validate amount >= 1
         │
         ├──► Create MoneyRequest entity
         │    - requesterId = requester.id
         │    - recipientId = recipient.id
         │    - amount, description
         │    - status = PENDING
         │    - dueDate (optional)
         │    - createdAt = now()
         │
         ├──► Save MoneyRequest
         │
         ├──► Send notification to recipient
         │    (Email/SMS/Push notification)
         │    "You have a money request from {requester}"
         │
         ▼
┌────────────────────────────┐
│ Return MoneyRequestResponse│
│ - id, status = PENDING     │
│ - requesterPaypalId        │
│ - recipientPaypalId        │
│ - amount, description      │
│ - dueDate, createdAt       │
└────────────────────────────┘
```

### Database State After Money Request
```
MoneyRequests Table:
+------+-------------+-------------+--------+----------+--------+-----------+
| id   | requesterId | recipientId | amount | currency | status | dueDate   |
+------+-------------+-------------+--------+----------+--------+-----------+
| uuid | requester   | recipient   | 500    | INR      | PENDING| 2025-10-15|
+------+-------------+-------------+--------+----------+--------+-----------+

Notes:
- No wallet balance changes
- No order created yet
- No transaction created yet
- Recipient will see this in "received requests"
- Requester will see this in "sent requests"
```

---

## Money Request Payment Flow

### Flow Diagram
```
┌─────────────┐
│   Client    │
│ (Recipient) │
└──────┬──────┘
       │
       │ POST /api/v1/money-requests/{id}/pay
       │ Authorization: Bearer <token>
       │
       ▼
┌──────────────────────┐
│ Security Filter      │
└────────┬─────────────┘
         │
         ▼
┌──────────────────────┐
│MoneyRequestController│
└────────┬─────────────┘
         │
         ▼
┌──────────────────────┐
│MoneyRequestService   │
└────────┬─────────────┘
         │
         ├──► Get payer (recipient) by email
         │
         ├──► Get MoneyRequest by id
         │    │
         │    ├──► NOT FOUND ──► Throw ResourceNotFoundException
         │    │
         │    FOUND
         │    │
         ├──► Validate request.recipientId == payer.id
         │    NO ──► Throw UnauthorizedException
         │    YES
         │    │
         ├──► Validate request.status == PENDING
         │    NO ──► Throw InvalidStateException
         │    YES
         │    │
         ├──► Get requester details
         │
         ├──► Check payer wallet balance
         │    INSUFFICIENT ──► Throw InsufficientBalanceException
         │    SUFFICIENT
         │    │
         ├──► Generate idempotency key
         │    "money-request-payment-{requestId}"
         │
         ├──► Create Order entity
         │    - orderType = MONEY_REQUEST_PAYMENT
         │    - amount = request.amount
         │    - status = PENDING
         │    - paymentMethod = WALLET
         │    - idempotencyKey
         │    - metadata = {moneyRequestId}
         │
         ├──► Save Order
         │
         ├──► Start Database Transaction
         │
         ├──► Get payer wallet with PESSIMISTIC_WRITE lock
         │
         ├──► Get requester wallet with PESSIMISTIC_WRITE lock
         │
         ├──► Debit from payer (recipient)
         │    payerBalanceBefore = payerWallet.balance
         │    payerBalanceAfter = payerBalanceBefore - amount
         │
         ├──► Credit to requester
         │    requesterBalanceBefore = requesterWallet.balance
         │    requesterBalanceAfter = requesterBalanceBefore + amount
         │
         ├──► Update both wallets
         │
         ├──► Create Transaction (Payer - DEBIT)
         │    - description = "Paid money request"
         │
         ├──► Create Transaction (Requester - CREDIT)
         │    - description = "Money request paid"
         │
         ├──► Update MoneyRequest
         │    - status = PAID
         │    - paidAt = now()
         │
         ├──► Update Order status = COMPLETED
         │    completedAt = now()
         │
         ├──► Commit transaction
         │
         ├──► Send notification to requester
         │    "Your money request has been paid"
         │
         ▼
┌──────────────────────┐
│  Return OrderResponse│
└──────────────────────┘
```

### Database State After Money Request Payment
```
MoneyRequests Table (Updated):
+------+-------------+-------------+--------+--------+---------+
| id   | requesterId | recipientId | amount | status | paidAt  |
+------+-------------+-------------+--------+--------+---------+
| uuid | requester   | recipient   | 500    | PAID   | now()   |
+------+-------------+-------------+--------+--------+---------+

Orders Table:
+------+---------+------------------------+--------+-----------+---------------+
| id   | userId  | orderType              | amount | status    | paymentMethod |
+------+---------+------------------------+--------+-----------+---------------+
| uuid | payer   | MONEY_REQUEST_PAYMENT  | 500    | COMPLETED | WALLET        |
+------+---------+------------------------+--------+-----------+---------------+

Wallets Table:
+------+---------+---------+
| id   | userId  | balance |
+------+---------+---------+
| uuid | payer   | -1260.00| (previous balance - 500)
| uuid | requester| 500.00 | (previous balance + 500)
+------+---------+---------+

Transactions Table:
+------+---------+------------+-------------+--------+--------+
| id   | orderId | fromUserId | toUserId    | type   | amount |
+------+---------+------------+-------------+--------+--------+
| uuid | uuid    | payer      | NULL        | DEBIT  | 500    |
| uuid | uuid    | NULL       | requester   | CREDIT | 500    |
+------+---------+------------+-------------+--------+--------+
```

---

## Idempotency Handling Flow

### Overview
Ensures that duplicate payment requests don't create duplicate transactions.

### Flow Diagram
```
┌─────────────┐
│   Client    │
└──────┬──────┘
       │
       │ POST /api/v1/wallet/add-money
       │ {amount: 1000, paymentMethod: UPI, idempotencyKey: "key-123"}
       │
       ▼
┌──────────────────┐
│ PaymentService   │
└────────┬─────────┘
         │
         ├──► Check if order exists with idempotencyKey "key-123"
         │    │
         │    ├──► ORDER EXISTS
         │    │    │
         │    │    ├──► Get existing order
         │    │    │
         │    │    ├──► Check order status
         │    │    │    │
         │    │    │    ├─► COMPLETED
         │    │    │    │   │
         │    │    │    │   └──► Return cached response
         │    │    │    │       (Same response as first request)
         │    │    │    │
         │    │    │    ├─► PENDING
         │    │    │    │   │
         │    │    │    │   └──► Return "Request in progress"
         │    │    │    │
         │    │    │    └─► FAILED (older than 24 hours)
         │    │    │        │
         │    │    │        └──► Allow retry
         │    │    │            (Process as new request)
         │    │    │
         │    └──► ORDER DOES NOT EXIST
         │         │
         │         └──► Process new order
         │              │
         │              ├──► Create new order with idempotencyKey
         │              │
         │              ├──► Process payment
         │              │
         │              └──► Return new response
         │
         ▼
┌────────────────────┐
│  Return Response   │
└────────────────────┘
```

### Scenarios

#### Scenario 1: First Request (Success)
```
Request 1: POST /api/v1/wallet/add-money
{
  "amount": 1000,
  "paymentMethod": "UPI",
  "idempotencyKey": "unique-key-123"
}

Flow:
1. Check idempotency key → NOT FOUND
2. Create order with idempotencyKey = "unique-key-123"
3. Process payment successfully
4. Update order status = COMPLETED
5. Return response with orderId

Response:
{
  "id": "order-uuid-1",
  "status": "COMPLETED",
  "amount": 1000
}
```

#### Scenario 2: Duplicate Request (Within seconds)
```
Request 2: POST /api/v1/wallet/add-money
{
  "amount": 1000,
  "paymentMethod": "UPI",
  "idempotencyKey": "unique-key-123"  // SAME KEY
}

Flow:
1. Check idempotency key → FOUND (order-uuid-1)
2. Get existing order
3. Order status = COMPLETED
4. Return cached response (no new processing)

Response:
{
  "id": "order-uuid-1",  // SAME ORDER ID
  "status": "COMPLETED",
  "amount": 1000
}

Result:
- No duplicate wallet credit
- No duplicate transaction record
- Same response as first request
- User's balance only increased once
```

#### Scenario 3: Network Retry (Request in progress)
```
Request 1: POST /api/v1/wallet/add-money (Processing...)
Request 2: POST /api/v1/wallet/add-money (Client retry)

Flow for Request 2:
1. Check idempotency key → FOUND
2. Get existing order
3. Order status = PENDING (still processing)
4. Return "Request in progress" response

Response:
{
  "id": "order-uuid-1",
  "status": "PENDING",
  "message": "Request is being processed"
}
```

#### Scenario 4: Failed Request Retry (After 24 hours)
```
Request 1 (24+ hours ago): 
- idempotencyKey = "key-123"
- Status = FAILED
- failureReason = "Payment gateway timeout"

Request 2 (now):
- idempotencyKey = "key-123" (SAME KEY)

Flow:
1. Check idempotency key → FOUND
2. Get existing order
3. Check order status = FAILED
4. Check created time > 24 hours ago → YES
5. Allow retry (process as new request)
6. Create new order with same idempotency key
7. Process payment

Result:
- Old failed order remains in database
- New order created and processed
- If successful, wallet is credited
```

### Database Constraints for Idempotency
```sql
-- Unique constraint on idempotency_key
CREATE UNIQUE INDEX idx_idempotency_key ON orders(idempotency_key);

-- This ensures:
-- 1. No two orders can have same idempotency key (database level)
-- 2. Concurrent requests with same key will fail fast
-- 3. One request wins, others get constraint violation
```

### Concurrent Request Handling
```
Time: 0ms - Request A arrives (idempotencyKey = "key-123")
Time: 5ms - Request B arrives (idempotencyKey = "key-123")

Request A:
├─ Check key → NOT FOUND
├─ Start creating order
├─ INSERT INTO orders (idempotency_key = "key-123") ✓
├─ Process payment
└─ Return success

Request B:
├─ Check key → NOT FOUND (A's order not committed yet)
├─ Start creating order
├─ INSERT INTO orders (idempotency_key = "key-123") ✗
│  └─ Database constraint violation
├─ Re-check key → FOUND (A's order now visible)
└─ Return A's order response
```

---

## Transaction State Machine

### Order Status Flow
```
           ┌─────────┐
           │ PENDING │
           └────┬────┘
                │
      ┌─────────┴─────────┐
      │                   │
      ▼                   ▼
┌────────────┐      ┌──────────┐
│ PROCESSING │      │  FAILED  │
└─────┬──────┘      └──────────┘
      │                   │
      │                   │ (24+ hours)
      │                   │ Retry allowed
      ▼                   ▼
┌───────────┐       ┌─────────┐
│ COMPLETED │◄──────┤ PENDING │
└───────────┘       └─────────┘
      │
      │ (Refund scenario)
      ▼
┌───────────┐
│ REFUNDED  │
└───────────┘
```

### Money Request Status Flow
```
┌─────────┐
│ PENDING │
└────┬────┘
     │
 ┌───┴───┬─────────┬─────────┐
 │       │         │         │
 ▼       ▼         ▼         ▼
PAID  DECLINED  EXPIRED  CANCELLED
 │
 └── (Final state, no further changes)
```

---

## Error Handling Flows

### Insufficient Balance Error
```
Request: Send Money (₹1000)
Current Balance: ₹500

Flow:
1. Validate amount → OK
2. Check balance → INSUFFICIENT
3. Throw InsufficientBalanceException
4. No order created
5. No wallet changes
6. Return 400 Bad Request

Response:
{
  "errorCode": "INSUFFICIENT_BALANCE",
  "message": "Insufficient wallet balance. Available: 500, Required: 1000"
}
```

### User Not Found Error
```
Request: Send Money to "PAY_USER_INVALID"

Flow:
1. Try find by PayPal ID → NOT FOUND
2. Try find by Email → NOT FOUND
3. Try find by Phone → NOT FOUND
4. Throw UserNotFoundException
5. No order created
6. Return 404 Not Found

Response:
{
  "errorCode": "USER_NOT_FOUND",
  "message": "User not found with identifier: PAY_USER_INVALID"
}
```

### Payment Gateway Error
```
Request: Add Money (₹1000) via UPI

Flow:
1. Create order → OK
2. Call payment gateway API → TIMEOUT
3. Throw PaymentGatewayException
4. Mark order as FAILED
5. failureReason = "Payment gateway timeout"
6. Wallet not credited
7. Return 502 Bad Gateway

Response:
{
  "errorCode": "PAYMENT_GATEWAY_ERROR",
  "message": "Payment processing failed. Please try again."
}
```

---

## Performance Optimizations

### 1. Database Locking Strategy
```
For wallet updates:
- Use PESSIMISTIC_WRITE lock
- Prevents race conditions
- Ensures consistent balance updates
- Short lock duration (milliseconds)

Example:
@Lock(LockModeType.PESSIMISTIC_WRITE)
Optional<Wallet> findByUserIdForUpdate(UUID userId);
```

### 2. Transaction Isolation
```
All payment operations use:
- ISOLATION_SERIALIZABLE (highest level)
- Prevents dirty reads
- Prevents phantom reads
- Ensures ACID properties
```

### 3. Idempotency Cache
```
Future optimization:
- Cache completed orders in Redis
- Key: idempotencyKey
- Value: OrderResponse
- TTL: 24 hours
- Reduces database queries for duplicate requests
```

### 4. Async Processing
```
Non-critical operations (async):
- Sending notifications
- Logging to audit system
- Updating analytics
- External biller integration

Critical operations (sync):
- Wallet balance updates
- Transaction recording
- Order status updates
```

---

## Summary

Each transaction type follows these principles:

1. **Atomicity**: All operations succeed or all fail (no partial updates)
2. **Consistency**: Data remains valid (no negative balances, correct totals)
3. **Isolation**: Concurrent transactions don't interfere
4. **Durability**: Completed transactions are permanent
5. **Idempotency**: Duplicate requests are safely handled
6. **Auditability**: All changes are tracked in transaction table

The system ensures financial integrity through:
- Database transactions
- Pessimistic locking
- Idempotency keys
- Comprehensive error handling
- Detailed audit trails
