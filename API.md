# sPay API Documentation

This document contains curl commands to test all the APIs in the sPay application (PayPal Clone).

## Base URL
```
http://localhost:8080
```

## Table of Contents
1. [User Management APIs](#user-management-apis)
2. [Wallet APIs](#wallet-apis)
3. [Payment APIs](#payment-apis)
4. [Money Request APIs](#money-request-apis)

---

## User Management APIs

### 1. Register User (Individual Account)

Create a new individual user account.

```bash
curl -X POST http://localhost:8080/api/v1/users/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john.doe@example.com",
    "phoneNumber": "9876543210",
    "password": "password123",
    "firstName": "John",
    "lastName": "Doe",
    "accountType": "INDIVIDUAL",
    "dateOfBirth": "1990-05-15"
  }'
```

**Response:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "paypalId": "PAY_USER_123456789",
  "email": "john.doe@example.com",
  "firstName": "John",
  "lastName": "Doe"
}
```

### 2. Register User (Business Account)

Create a new business user account.

```bash
curl -X POST http://localhost:8080/api/v1/users/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "business@company.com",
    "phoneNumber": "9876543211",
    "password": "password123",
    "firstName": "Tech",
    "lastName": "Company",
    "accountType": "BUSINESS",
    "businessName": "Tech Solutions Pvt Ltd",
    "businessRegistrationNumber": "U12345KA2020PTC123456"
  }'
```

### 3. Login

Authenticate and get JWT token.

```bash
curl -X POST http://localhost:8080/api/v1/users/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john.doe@example.com",
    "password": "password123"
  }'
```

**Response:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "paypalId": "PAY_USER_123456789",
  "email": "john.doe@example.com",
  "firstName": "John",
  "lastName": "Doe"
}
```

**Save the token for subsequent requests:**
```bash
export TOKEN="eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
```

### 4. Get User Profile

Get the authenticated user's profile.

```bash
curl -X GET http://localhost:8080/api/v1/users/profile \
  -H "Authorization: Bearer $TOKEN"
```

**Response:**
```json
{
  "paypalId": "PAY_USER_123456789",
  "email": "john.doe@example.com",
  "phoneNumber": "9876543210",
  "firstName": "John",
  "lastName": "Doe",
  "accountType": "INDIVIDUAL",
  "dateOfBirth": "1990-05-15",
  "businessName": null,
  "kycStatus": "PENDING",
  "status": "ACTIVE",
  "emailVerified": false,
  "phoneVerified": false,
  "createdAt": "2025-10-07T10:30:00"
}
```

### 5. Search User by PayPal ID

Search for another user by their PayPal ID, email, or phone number.

```bash
curl -X GET "http://localhost:8080/api/v1/users/search?paypalId=PAY_USER_987654321" \
  -H "Authorization: Bearer $TOKEN"
```

---

## Wallet APIs

### 1. Get Wallet Balance

Get the current wallet balance.

```bash
curl -X GET http://localhost:8080/api/v1/wallet/balance \
  -H "Authorization: Bearer $TOKEN"
```

**Response:**
```json
{
  "balance": 5000.00,
  "currency": "INR",
  "status": "ACTIVE"
}
```

### 2. Get Transaction History

Get paginated transaction history.

```bash
# Default pagination (page 0, size 20)
curl -X GET http://localhost:8080/api/v1/wallet/transactions \
  -H "Authorization: Bearer $TOKEN"

# With pagination parameters
curl -X GET "http://localhost:8080/api/v1/wallet/transactions?page=0&size=10&sort=createdAt,desc" \
  -H "Authorization: Bearer $TOKEN"
```

**Response:**
```json
{
  "content": [
    {
      "id": "uuid-here",
      "orderId": "order-uuid",
      "transactionType": "CREDIT",
      "amount": 1000.00,
      "currency": "INR",
      "description": "Money added to wallet",
      "status": "SUCCESS",
      "balanceAfter": 5000.00,
      "createdAt": "2025-10-07T10:30:00"
    }
  ],
  "pageable": {...},
  "totalPages": 5,
  "totalElements": 50,
  "size": 10,
  "number": 0
}
```

---

## Payment APIs

### 1. Add Money to Wallet

Add money to wallet using various payment methods.

#### Using Debit Card

```bash
curl -X POST http://localhost:8080/api/v1/wallet/add-money \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "amount": 1000.00,
    "paymentMethod": "DEBIT_CARD",
    "idempotencyKey": "add-money-'$(date +%s)'"
  }'
```

#### Using UPI

```bash
curl -X POST http://localhost:8080/api/v1/wallet/add-money \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "amount": 2000.00,
    "paymentMethod": "UPI",
    "idempotencyKey": "add-money-upi-'$(date +%s)'"
  }'
```

#### Using Net Banking

```bash
curl -X POST http://localhost:8080/api/v1/wallet/add-money \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "amount": 5000.00,
    "paymentMethod": "NET_BANKING",
    "idempotencyKey": "add-money-nb-'$(date +%s)'"
  }'
```

**Response:**
```json
{
  "id": "order-uuid",
  "orderType": "ADD_MONEY",
  "amount": 1000.00,
  "currency": "INR",
  "status": "COMPLETED",
  "paymentMethod": "DEBIT_CARD",
  "createdAt": "2025-10-07T10:30:00",
  "completedAt": "2025-10-07T10:30:05"
}
```

### 2. Withdraw Money

Withdraw money from wallet to bank account.

```bash
curl -X POST http://localhost:8080/api/v1/wallet/withdraw \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "amount": 500.00,
    "paymentMethodId": "payment-method-uuid",
    "idempotencyKey": "withdraw-'$(date +%s)'"
  }'
```

**Response:**
```json
{
  "id": "order-uuid",
  "orderType": "WITHDRAW",
  "amount": 500.00,
  "currency": "INR",
  "status": "COMPLETED",
  "paymentMethod": "BANK_ACCOUNT",
  "createdAt": "2025-10-07T10:30:00",
  "completedAt": "2025-10-07T10:30:05"
}
```

### 3. Send Money to Another User

Send money to another user using PayPal ID, email, or phone number.

#### By PayPal ID

```bash
curl -X POST http://localhost:8080/api/v1/payments/send-money \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "recipientIdentifier": "PAY_USER_987654321",
    "amount": 250.00,
    "description": "Payment for lunch",
    "idempotencyKey": "send-money-'$(date +%s)'"
  }'
```

#### By Email

```bash
curl -X POST http://localhost:8080/api/v1/payments/send-money \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "recipientIdentifier": "jane.doe@example.com",
    "amount": 500.00,
    "description": "Rent payment",
    "idempotencyKey": "send-money-email-'$(date +%s)'"
  }'
```

#### By Phone Number

```bash
curl -X POST http://localhost:8080/api/v1/payments/send-money \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "recipientIdentifier": "9876543211",
    "amount": 100.00,
    "description": "Movie tickets",
    "idempotencyKey": "send-money-phone-'$(date +%s)'"
  }'
```

**Response:**
```json
{
  "id": "order-uuid",
  "orderType": "SEND_MONEY",
  "amount": 250.00,
  "currency": "INR",
  "status": "COMPLETED",
  "paymentMethod": "WALLET",
  "createdAt": "2025-10-07T10:30:00",
  "completedAt": "2025-10-07T10:30:05"
}
```

### 4. Bill Payment

Pay bills using wallet or other payment methods.

#### Electricity Bill (Using Wallet)

```bash
curl -X POST http://localhost:8080/api/v1/payments/bill-payment \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "billerName": "State Electricity Board",
    "billerCategory": "UTILITY",
    "billerId": "ELEC001",
    "consumerNumber": "1234567890",
    "billAmount": 1500.00,
    "dueDate": "2025-10-15",
    "paymentMethod": "WALLET",
    "idempotencyKey": "bill-elec-'$(date +%s)'"
  }'
```

#### Mobile Recharge (Using UPI)

```bash
curl -X POST http://localhost:8080/api/v1/payments/bill-payment \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "billerName": "Airtel",
    "billerCategory": "MOBILE",
    "billerId": "AIRTEL",
    "consumerNumber": "9876543210",
    "billAmount": 399.00,
    "paymentMethod": "UPI",
    "idempotencyKey": "bill-mobile-'$(date +%s)'"
  }'
```

#### DTH Recharge

```bash
curl -X POST http://localhost:8080/api/v1/payments/bill-payment \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "billerName": "Tata Play",
    "billerCategory": "DTH",
    "billerId": "TATAPLAY",
    "consumerNumber": "1234567890123",
    "billAmount": 450.00,
    "paymentMethod": "WALLET",
    "idempotencyKey": "bill-dth-'$(date +%s)'"
  }'
```

#### Credit Card Bill

```bash
curl -X POST http://localhost:8080/api/v1/payments/bill-payment \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "billerName": "HDFC Bank",
    "billerCategory": "CREDIT_CARD",
    "billerId": "HDFCCC",
    "consumerNumber": "4532123456789012",
    "billAmount": 5000.00,
    "dueDate": "2025-10-20",
    "paymentMethod": "WALLET",
    "idempotencyKey": "bill-cc-'$(date +%s)'"
  }'
```

**Response:**
```json
{
  "id": "order-uuid",
  "orderType": "BILL_PAYMENT",
  "amount": 1500.00,
  "currency": "INR",
  "status": "COMPLETED",
  "paymentMethod": "WALLET",
  "createdAt": "2025-10-07T10:30:00",
  "completedAt": "2025-10-07T10:30:05"
}
```

---

## Money Request APIs

### 1. Create Money Request

Request money from another user.

```bash
curl -X POST http://localhost:8080/api/v1/money-requests/create \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "recipientIdentifier": "PAY_USER_987654321",
    "amount": 500.00,
    "description": "Dinner split payment",
    "dueDate": "2025-10-15T23:59:59"
  }'
```

**Response:**
```json
{
  "id": "request-uuid",
  "requesterPaypalId": "PAY_USER_123456789",
  "recipientPaypalId": "PAY_USER_987654321",
  "amount": 500.00,
  "currency": "INR",
  "description": "Dinner split payment",
  "status": "PENDING",
  "dueDate": "2025-10-15T23:59:59",
  "createdAt": "2025-10-07T10:30:00",
  "paidAt": null
}
```

### 2. Get Received Money Requests

Get all money requests received by the authenticated user.

```bash
# Default pagination
curl -X GET http://localhost:8080/api/v1/money-requests/received \
  -H "Authorization: Bearer $TOKEN"

# With pagination
curl -X GET "http://localhost:8080/api/v1/money-requests/received?page=0&size=10" \
  -H "Authorization: Bearer $TOKEN"
```

**Response:**
```json
{
  "content": [
    {
      "id": "request-uuid",
      "requesterPaypalId": "PAY_USER_123456789",
      "recipientPaypalId": "PAY_USER_987654321",
      "amount": 500.00,
      "currency": "INR",
      "description": "Dinner split payment",
      "status": "PENDING",
      "dueDate": "2025-10-15T23:59:59",
      "createdAt": "2025-10-07T10:30:00",
      "paidAt": null
    }
  ],
  "pageable": {...},
  "totalPages": 2,
  "totalElements": 15,
  "size": 10,
  "number": 0
}
```

### 3. Get Sent Money Requests

Get all money requests sent by the authenticated user.

```bash
curl -X GET http://localhost:8080/api/v1/money-requests/sent \
  -H "Authorization: Bearer $TOKEN"
```

### 4. Pay Money Request

Pay a pending money request.

```bash
curl -X POST http://localhost:8080/api/v1/money-requests/{request-id}/pay \
  -H "Authorization: Bearer $TOKEN"

# Example with actual UUID
curl -X POST http://localhost:8080/api/v1/money-requests/123e4567-e89b-12d3-a456-426614174000/pay \
  -H "Authorization: Bearer $TOKEN"
```

**Response:**
```json
{
  "id": "order-uuid",
  "orderType": "MONEY_REQUEST_PAYMENT",
  "amount": 500.00,
  "currency": "INR",
  "status": "COMPLETED",
  "paymentMethod": "WALLET",
  "createdAt": "2025-10-07T10:35:00",
  "completedAt": "2025-10-07T10:35:05"
}
```

### 5. Decline Money Request

Decline a pending money request.

```bash
curl -X POST http://localhost:8080/api/v1/money-requests/{request-id}/decline \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "reason": "Already paid via cash"
  }'

# Example with actual UUID
curl -X POST http://localhost:8080/api/v1/money-requests/123e4567-e89b-12d3-a456-426614174000/decline \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "reason": "Already paid via cash"
  }'
```

**Response:** 200 OK (No body)

---

## Complete Test Flow

Here's a complete test flow to demonstrate the entire system:

```bash
# 1. Register User 1
curl -X POST http://localhost:8080/api/v1/users/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "alice@example.com",
    "phoneNumber": "9876543210",
    "password": "password123",
    "firstName": "Alice",
    "lastName": "Smith",
    "accountType": "INDIVIDUAL",
    "dateOfBirth": "1992-03-20"
  }'

# Save the token
export TOKEN1="<token-from-response>"

# 2. Register User 2
curl -X POST http://localhost:8080/api/v1/users/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "bob@example.com",
    "phoneNumber": "9876543211",
    "password": "password123",
    "firstName": "Bob",
    "lastName": "Johnson",
    "accountType": "INDIVIDUAL",
    "dateOfBirth": "1988-07-15"
  }'

# Save the token and PayPal ID
export TOKEN2="<token-from-response>"
export BOB_PAYPAL_ID="<paypalId-from-response>"

# 3. Alice adds money to wallet
curl -X POST http://localhost:8080/api/v1/wallet/add-money \
  -H "Authorization: Bearer $TOKEN1" \
  -H "Content-Type: application/json" \
  -d '{
    "amount": 5000.00,
    "paymentMethod": "UPI",
    "idempotencyKey": "add-money-alice-'$(date +%s)'"
  }'

# 4. Alice checks balance
curl -X GET http://localhost:8080/api/v1/wallet/balance \
  -H "Authorization: Bearer $TOKEN1"

# 5. Alice sends money to Bob
curl -X POST http://localhost:8080/api/v1/payments/send-money \
  -H "Authorization: Bearer $TOKEN1" \
  -H "Content-Type: application/json" \
  -d "{
    \"recipientIdentifier\": \"$BOB_PAYPAL_ID\",
    \"amount\": 500.00,
    \"description\": \"Payment for concert tickets\",
    \"idempotencyKey\": \"send-money-$(date +%s)\"
  }"

# 6. Bob checks his balance
curl -X GET http://localhost:8080/api/v1/wallet/balance \
  -H "Authorization: Bearer $TOKEN2"

# 7. Bob creates a money request to Alice
curl -X POST http://localhost:8080/api/v1/money-requests/create \
  -H "Authorization: Bearer $TOKEN2" \
  -H "Content-Type: application/json" \
  -d '{
    "recipientIdentifier": "alice@example.com",
    "amount": 200.00,
    "description": "Dinner split",
    "dueDate": "2025-10-15T23:59:59"
  }'

# Save the money request ID
export REQUEST_ID="<id-from-response>"

# 8. Alice views received money requests
curl -X GET http://localhost:8080/api/v1/money-requests/received \
  -H "Authorization: Bearer $TOKEN1"

# 9. Alice pays the money request
curl -X POST "http://localhost:8080/api/v1/money-requests/$REQUEST_ID/pay" \
  -H "Authorization: Bearer $TOKEN1"

# 10. Alice pays electricity bill
curl -X POST http://localhost:8080/api/v1/payments/bill-payment \
  -H "Authorization: Bearer $TOKEN1" \
  -H "Content-Type: application/json" \
  -d '{
    "billerName": "State Electricity Board",
    "billerCategory": "UTILITY",
    "billerId": "ELEC001",
    "consumerNumber": "1234567890",
    "billAmount": 1500.00,
    "dueDate": "2025-10-15",
    "paymentMethod": "WALLET",
    "idempotencyKey": "bill-'$(date +%s)'"
  }'

# 11. Alice views transaction history
curl -X GET http://localhost:8080/api/v1/wallet/transactions \
  -H "Authorization: Bearer $TOKEN1"

# 12. Alice views profile
curl -X GET http://localhost:8080/api/v1/users/profile \
  -H "Authorization: Bearer $TOKEN1"
```

---

## Error Responses

### Validation Error (400 Bad Request)

```json
{
  "email": "Invalid email format",
  "amount": "Minimum amount is 100"
}
```

### Authentication Error (401 Unauthorized)

```json
{
  "errorCode": "UNAUTHORIZED",
  "message": "Invalid or expired token",
  "timestamp": "2025-10-07T10:30:00",
  "path": "/api/v1/wallet/balance"
}
```

### Insufficient Balance (400 Bad Request)

```json
{
  "errorCode": "INSUFFICIENT_BALANCE",
  "message": "Insufficient wallet balance",
  "timestamp": "2025-10-07T10:30:00",
  "path": "/api/v1/payments/send-money"
}
```

### User Not Found (404 Not Found)

```json
{
  "errorCode": "USER_NOT_FOUND",
  "message": "User not found with identifier: PAY_USER_123",
  "timestamp": "2025-10-07T10:30:00",
  "path": "/api/v1/payments/send-money"
}
```

### Duplicate Transaction (409 Conflict)

```json
{
  "errorCode": "DUPLICATE_TRANSACTION",
  "message": "Order with this idempotency key already exists",
  "timestamp": "2025-10-07T10:30:00",
  "path": "/api/v1/wallet/add-money"
}
```

---

## Notes

1. **Authentication**: All endpoints except `/register` and `/login` require a JWT token in the Authorization header.

2. **Idempotency Keys**: For payment operations, always provide a unique idempotency key to prevent duplicate transactions.

3. **Pagination**: Most list endpoints support pagination with parameters:
   - `page`: Page number (0-indexed)
   - `size`: Number of items per page
   - `sort`: Sort field and direction (e.g., `createdAt,desc`)

4. **Amount Limits**:
   - Add money: Minimum ₹100
   - Withdraw: Minimum ₹500
   - Send money: Minimum ₹1

5. **Date Format**: ISO 8601 format (e.g., `2025-10-15T23:59:59`)

6. **Currency**: Currently supports INR only

7. **Server**: Make sure the application is running on `http://localhost:8080` before testing these APIs.
