CREATE TABLE bank_imports (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    filename VARCHAR(255) NOT NULL,
    bank VARCHAR(50),
    total_rows INT NOT NULL,
    imported_count INT NOT NULL,
    duplicate_count INT NOT NULL,
    error_count INT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE bank_transactions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    import_id UUID NOT NULL REFERENCES bank_imports(id) ON DELETE CASCADE,
    tx_date DATE NOT NULL,
    description VARCHAR(500) NOT NULL,
    amount NUMERIC(12,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'ZAR',
    balance NUMERIC(12,2),
    dedupe_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_bank_tx_dedupe UNIQUE (user_id, dedupe_hash)
);

CREATE INDEX idx_bank_imports_user ON bank_imports(user_id, created_at DESC);
CREATE INDEX idx_bank_tx_user_date ON bank_transactions(user_id, tx_date DESC);
CREATE INDEX idx_bank_tx_import ON bank_transactions(import_id);
