# Product Requirements Document: PayPal Clone

## 1. Product Overview

### 1.1 Purpose
Build a digital wallet and payment processing platform that enables users to send, receive, and manage money online. The system will support multiple payment methods, account types, and ensure transaction reliability through idempotent operations.

### 1.2 Technology Stack
- **Backend Framework**: Spring Boot with Spring Web
- **Data Access**: Spring Data JPA
- **Database**: PostgreSQL
- **Additional**: Spring Security, Spring Validation

### 1.3 Target Users
- Individual users seeking a digital wallet solution
- Business users requiring payment processing capabilities
- Users who want to pay bills and request money from others

## 2. User Types & Account Management

### 2.1 Account Types

#### Individual Account
- Personal use for sending/receiving money
- Single user ownership
- Simplified KYC requirements
- Transaction limits applicable
- Features: wallet management, bill payments, money requests

#### Business Account
- Commercial entity registration
- Business verification required
- Higher transaction limits
- Additional features: invoicing, business analytics
- Multiple user access (optional future enhancement)

### 2.2 User Registration & Identification

**Unique PayPal ID**
- Each user receives a unique PayPal ID upon registration
- Format: alphanumeric string (e.g., `PAY_USER_123456789`)
- Used for money requests and user identification
- Alternative identifiers: email, phone number

**Registration Fields**
- Email address (unique, verified)
- Phone number (unique, verified)
- Full name
- Password (encrypted)
- Account type selection
- Date of birth (for individual accounts)
- Business details (for business accounts)

## 3. Core Features

### 3.1 Wallet Management

**Wallet Entity**
```
Wallet
- id (Primary Key)
- userId (Foreign Key to User)
- balance (Decimal, default: 0.00)
- currency (String, default: USD/INR)
- status (Enum: ACTIVE, FROZEN, SUSPENDED)
- createdAt (Timestamp)
- updatedAt (Timestamp)
```

**Operations**
- **Add Money**: Load funds into wallet from external sources
- **Withdraw**: Transfer funds from wallet to bank account
- **View Balance**: Check current wallet balance
- **Transaction History**: View all wallet transactions

### 3.2 Add Money to Wallet

**Supported Methods**
1. Debit Card
2. UPI (Unified Payments Interface)
3. Net Banking
4. Bank Transfer

**Process Flow**
1. User initiates add money request
2. System creates Order entity with PENDING status
3. User selects payment method
4. Payment gateway integration processes payment
5. On success: Update wallet balance and Order status to COMPLETED
6. On failure: Mark Order status as FAILED
7. Return confirmation to user

**Validation**
- Minimum amount: ₹100 or $10
- Maximum amount: Based on account limits
- Verify payment method details

### 3.3 Withdraw Money

**Process Flow**
1. User initiates withdrawal request
2. Verify sufficient wallet balance
3. Create Order entity for withdrawal
4. Validate linked bank account
5. Process withdrawal to bank account
6. Update wallet balance
7. Mark Order as COMPLETED

**Requirements**
- Linked and verified bank account
- Minimum withdrawal: ₹500 or $20
- Processing time: 1-3 business days
- Withdrawal limits based on account type

### 3.4 Bill Payments

**Payment Sources**
1. **PayPal Wallet** (primary)
2. **Debit Card**
3. **UPI**
4. **Net Banking**

**Bill Categories**
- Utilities (electricity, water, gas)
- Mobile recharge
- DTH/Cable TV
- Credit card bills
- Insurance premiums

**Payment Flow**
1. User selects bill category and enters details
2. System fetches bill amount (if available via biller integration)
3. User selects payment method
4. System creates Order entity
5. Process payment via selected method
6. Update Order status
7. Send payment confirmation

**Idempotency Handling**
- Each payment request generates unique Order ID
- Duplicate requests with same Order ID are rejected
- Client-side idempotency key in request header

### 3.5 Money Requests

**Request Flow**
1. User creates money request with:
   - Recipient's PayPal ID/email/phone
   - Amount
   - Description/Note
   - Due date (optional)
2. System creates MoneyRequest entity
3. Notification sent to recipient
4. Recipient can:
   - Accept and pay
   - Decline with reason
   - Ignore (expires after 30 days)
5. On payment: Creates transaction and updates wallets

**Request Entity**
```
MoneyRequest
- id (Primary Key)
- requesterId (Foreign Key to User)
- recipientId (Foreign Key to User)
- amount (Decimal)
- currency (String)
- description (String)
- status (Enum: PENDING, PAID, DECLINED, EXPIRED)
- dueDate (Timestamp, nullable)
- createdAt (Timestamp)
- paidAt (Timestamp, nullable)
```

### 3.6 Send Money

**Transfer Types**
1. **Internal Transfer**: Between PayPal users (instant)
2. **External Transfer**: To non-PayPal users via email/phone

**Process Flow**
1. User enters recipient details and amount
2. System validates recipient and sender balance
3. Creates Order entity
4. Initiates transaction
5. Deduct from sender wallet
6. Credit to recipient wallet
7. Mark Order as COMPLETED
8. Send notifications to both parties

## 4. Transaction Management & Idempotency

### 4.1 Order Entity (Idempotency Key)

```
Order
- id (Primary Key, UUID)
- userId (Foreign Key to User)
- orderType (Enum: ADD_MONEY, WITHDRAW, BILL_PAYMENT, 
             SEND_MONEY, MONEY_REQUEST_PAYMENT)
- amount (Decimal)
- currency (String)
- status (Enum: PENDING, PROCESSING, COMPLETED, 
          FAILED, CANCELLED, REFUNDED)
- paymentMethod (Enum: WALLET, DEBIT_CARD, UPI, NET_BANKING)
- idempotencyKey (String, unique, indexed)
- metadata (JSON - additional order details)
- createdAt (Timestamp)
- updatedAt (Timestamp)
- completedAt (Timestamp, nullable)
- failureReason (String, nullable)
```

### 4.2 Transaction Entity

```
Transaction
- id (Primary Key)
- orderId (Foreign Key to Order)
- fromUserId (Foreign Key to User, nullable for add money)
- toUserId (Foreign Key to User, nullable for withdrawal)
- transactionType (Enum: CREDIT, DEBIT)
- amount (Decimal)
- currency (String)
- balanceBefore (Decimal)
- balanceAfter (Decimal)
- description (String)
- status (Enum: SUCCESS, FAILED, REVERSED)
- createdAt (Timestamp)
```

### 4.3 Idempotency Implementation

**Request Level**
- Client sends `Idempotency-Key` header with each payment request
- Server checks if key exists in Order table
- If exists: Return cached response
- If new: Process request and store result

**Database Level**
- Unique constraint on `idempotencyKey` in Order table
- Optimistic locking on Wallet entity using version field
- Database transactions for wallet updates

**Retry Logic**
- Failed orders can be retried with same idempotency key
- Orders in FAILED status for >24 hours can be reprocessed
- Maximum 3 retry attempts per order

## 5. Data Models

### 5.1 User Entity
```
User
- id (Primary Key, UUID)
- paypalId (String, unique, indexed - e.g., "PAY_USER_123456")
- email (String, unique, indexed)
- phoneNumber (String, unique, indexed)
- passwordHash (String)
- firstName (String)
- lastName (String)
- accountType (Enum: INDIVIDUAL, BUSINESS)
- dateOfBirth (Date, for individual)
- businessName (String, nullable, for business)
- businessRegistrationNumber (String, nullable)
- kycStatus (Enum: PENDING, VERIFIED, REJECTED)
- status (Enum: ACTIVE, SUSPENDED, CLOSED)
- createdAt (Timestamp)
- updatedAt (Timestamp)
- lastLoginAt (Timestamp)
```

### 5.2 PaymentMethod Entity
```
PaymentMethod
- id (Primary Key)
- userId (Foreign Key to User)
- methodType (Enum: DEBIT_CARD, BANK_ACCOUNT, UPI)
- isDefault (Boolean)
- status (Enum: ACTIVE, EXPIRED, REMOVED)
- cardLastFour (String, nullable)
- cardBrand (String, nullable)
- cardExpiryMonth (Integer, nullable)
- cardExpiryYear (Integer, nullable)
- bankName (String, nullable)
- accountNumber (String, encrypted, nullable)
- ifscCode (String, nullable)
- upiId (String, nullable)
- createdAt (Timestamp)
- verifiedAt (Timestamp, nullable)
```

### 5.3 BillPayment Entity
```
BillPayment
- id (Primary Key)
- orderId (Foreign Key to Order)
- userId (Foreign Key to User)
- billerName (String)
- billerCategory (Enum: UTILITY, MOBILE, DTH, CREDIT_CARD, INSURANCE)
- billerId (String)
- consumerNumber (String)
- billAmount (Decimal)
- dueDate (Date, nullable)
- status (Enum: PENDING, PAID, FAILED)
- paidAt (Timestamp, nullable)
```

## 6. API Endpoints

### 6.1 User Management
- `POST /api/v1/users/register` - Register new user
- `POST /api/v1/users/login` - User authentication
- `GET /api/v1/users/profile` - Get user profile
- `PUT /api/v1/users/profile` - Update profile
- `GET /api/v1/users/search?paypalId={id}` - Search user by PayPal ID

### 6.2 Wallet Operations
- `GET /api/v1/wallet/balance` - Get wallet balance
- `POST /api/v1/wallet/add-money` - Add money to wallet
- `POST /api/v1/wallet/withdraw` - Withdraw from wallet
- `GET /api/v1/wallet/transactions` - Get transaction history

### 6.3 Payment Operations
- `POST /api/v1/payments/bill-payment` - Pay bills
- `POST /api/v1/payments/send-money` - Send money to another user
- `GET /api/v1/payments/history` - Get payment history

### 6.4 Money Requests
- `POST /api/v1/money-requests/create` - Create money request
- `GET /api/v1/money-requests/received` - Get received requests
- `GET /api/v1/money-requests/sent` - Get sent requests
- `POST /api/v1/money-requests/{id}/pay` - Pay a money request
- `POST /api/v1/money-requests/{id}/decline` - Decline request

### 6.5 Payment Methods
- `POST /api/v1/payment-methods` - Add payment method
- `GET /api/v1/payment-methods` - List payment methods
- `DELETE /api/v1/payment-methods/{id}` - Remove payment method
- `PUT /api/v1/payment-methods/{id}/default` - Set as default

## 7. Security Requirements

### 7.1 Authentication & Authorization
- JWT-based authentication
- Role-based access control (INDIVIDUAL, BUSINESS, ADMIN)
- Session management with timeout
- Two-factor authentication (2FA) for sensitive operations

### 7.2 Data Security
- Password hashing using BCrypt
- Encryption of sensitive data (card numbers, account numbers)
- SSL/TLS for all communications
- PCI DSS compliance for card data

### 7.3 Transaction Security
- Transaction signing for high-value transfers
- Fraud detection mechanisms
- Rate limiting on API endpoints
- IP whitelisting for withdrawals

### 7.4 Audit & Compliance
- Audit log for all financial transactions
- KYC/AML compliance
- GDPR compliance for data privacy
- Regular security audits

## 8. Business Rules & Validations

### 8.1 Transaction Limits

**Individual Accounts**
- Minimum wallet balance: ₹0
- Maximum wallet balance: ₹1,00,000
- Daily transaction limit: ₹50,000
- Per transaction limit: ₹25,000

**Business Accounts**
- Minimum wallet balance: ₹0
- Maximum wallet balance: ₹10,00,000
- Daily transaction limit: ₹5,00,000
- Per transaction limit: ₹2,00,000

### 8.2 Fees & Charges
- Add money to wallet: Free
- Withdrawal to bank: ₹10 per transaction
- Send money (internal): Free
- Bill payment via wallet: Free
- Bill payment via card/UPI: 1% convenience fee
- Money request: Free

### 8.3 Validation Rules
- Email and phone must be verified before transactions
- Minimum one payment method required for bill payments
- Bank account verification required for withdrawals
- Balance check before any debit operation
- Currency consistency across transactions

## 9. Error Handling

### 9.1 Error Codes
- `INSUFFICIENT_BALANCE` - Not enough funds in wallet
- `INVALID_PAYMENT_METHOD` - Payment method invalid or expired
- `DUPLICATE_TRANSACTION` - Idempotency key already used
- `USER_NOT_FOUND` - Recipient user doesn't exist
- `PAYMENT_GATEWAY_ERROR` - External payment failure
- `LIMIT_EXCEEDED` - Transaction limit exceeded
- `ACCOUNT_SUSPENDED` - User account suspended

### 9.2 Rollback Mechanisms
- Database transactions with ACID properties
- Compensating transactions for failed operations
- Automatic refund for failed bill payments
- Manual reconciliation process for edge cases

## 10. Monitoring & Analytics

### 10.1 Metrics to Track
- Total transactions per day
- Success rate of transactions
- Average transaction value
- Wallet balance distribution
- Payment method preferences
- Failed transaction reasons

### 10.2 Dashboards
- User dashboard: Balance, recent transactions, requests
- Business dashboard: Revenue analytics, transaction volume
- Admin dashboard: System health, fraud alerts, user statistics


## 11. Development Phases

### Phase 1: Core MVP (8 weeks)
- User registration and authentication
- Wallet creation and management
- Add money functionality
- Basic send money between users
- Order-based idempotency

### Phase 2: Payment Features (6 weeks)
- Bill payment integration
- Withdrawal functionality
- Money request feature
- Payment method management
- Transaction history

### Phase 3: Security & Compliance (4 weeks)
- Enhanced security measures
- KYC integration
- Audit logging
- Fraud detection basics

### Phase 4: Polish & Launch (2 weeks)
- Notification system
- Dashboard analytics
- Performance optimization
- Bug fixes and testing