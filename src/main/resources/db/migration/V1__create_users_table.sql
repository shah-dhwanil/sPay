-- Create users table
CREATE TABLE users (
    id UUID PRIMARY KEY,
    paypal_id VARCHAR(255) UNIQUE NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    phone_number VARCHAR(20) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    account_type VARCHAR(20) NOT NULL,
    date_of_birth DATE,
    business_name VARCHAR(255),
    business_registration_number VARCHAR(100),
    kyc_status VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    phone_verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    last_login_at TIMESTAMP
);

CREATE INDEX idx_paypal_id ON users(paypal_id);
CREATE INDEX idx_email ON users(email);
CREATE INDEX idx_phone_number ON users(phone_number);