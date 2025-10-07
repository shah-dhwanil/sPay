-- Create money_requests table
CREATE TABLE money_requests (
    id UUID PRIMARY KEY,
    requester_id UUID NOT NULL,
    recipient_id UUID NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    description VARCHAR(500),
    status VARCHAR(20) NOT NULL,
    due_date TIMESTAMP,
    declined_reason TEXT,
    created_at TIMESTAMP NOT NULL,
    paid_at TIMESTAMP
);

CREATE INDEX idx_requester_id ON money_requests(requester_id);
CREATE INDEX idx_recipient_id ON money_requests(recipient_id);
CREATE INDEX idx_money_request_status ON money_requests(status);
