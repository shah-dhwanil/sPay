CREATE TABLE transactions (
    id UUID PRIMARY KEY,
    payer_id UUID NOT NULL,
    payee_id UUID NOT NULL,
    amount DOUBLE PRECISION NOT NULL,
    remarks VARCHAR(255),
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_payer FOREIGN KEY (payer_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_payee FOREIGN KEY (payee_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT chk_amount_positive CHECK (amount > 0),
    CONSTRAINT chk_different_users CHECK (payer_id != payee_id)
);

-- Create indexes for better query performance
CREATE INDEX idx_transactions_payer_id ON transactions(payer_id);
CREATE INDEX idx_transactions_payee_id ON transactions(payee_id);
CREATE INDEX idx_transactions_created_at ON transactions(created_at DESC);
CREATE INDEX idx_transactions_amount ON transactions(amount);
