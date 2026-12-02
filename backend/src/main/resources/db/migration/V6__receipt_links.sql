CREATE TABLE receipt_links (
    receipt_id UUID PRIMARY KEY REFERENCES receipts(id) ON DELETE CASCADE,
    transaction_id UUID NOT NULL UNIQUE REFERENCES bank_transactions(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_receipt_links_user ON receipt_links(user_id, created_at DESC);
