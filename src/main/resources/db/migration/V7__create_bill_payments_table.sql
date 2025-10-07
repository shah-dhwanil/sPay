-- Create bill_payments table
CREATE TABLE bill_payments (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL,
    user_id UUID NOT NULL,
    biller_name VARCHAR(255) NOT NULL,
    biller_category VARCHAR(50) NOT NULL,
    biller_id VARCHAR(100) NOT NULL,
    consumer_number VARCHAR(100) NOT NULL,
    bill_amount NUMERIC(19, 2) NOT NULL,
    due_date DATE,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    paid_at TIMESTAMP
);

CREATE INDEX idx_bill_payment_order_id ON bill_payments(order_id);
CREATE INDEX idx_bill_payment_user_id ON bill_payments(user_id);
