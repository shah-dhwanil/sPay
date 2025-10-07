-- Create transactions table
CREATE TABLE transactions (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL,
    from_user_id UUID,
    to_user_id UUID,
    transaction_type VARCHAR(20) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    balance_before NUMERIC(19, 2),
    balance_after NUMERIC(19, 2),
    description VARCHAR(500),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_order_id ON transactions(order_id);
CREATE INDEX idx_from_user_id ON transactions(from_user_id);
CREATE INDEX idx_to_user_id ON transactions(to_user_id);
CREATE INDEX idx_created_at ON transactions(created_at);
