-- Create wallet table
CREATE TABLE wallet (
    id UUID PRIMARY KEY,
    balance DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    currency VARCHAR(10) NOT NULL,
    status VARCHAR(20) NOT NULL
);

-- Create indexes for wallet table
CREATE INDEX idx_wallet_status ON wallet(status);

-- Add wallet_id column to users table and create foreign key relationship
ALTER TABLE users ADD COLUMN wallet_id UUID;
ALTER TABLE users ADD CONSTRAINT fk_users_wallet FOREIGN KEY (wallet_id) REFERENCES wallet(id);