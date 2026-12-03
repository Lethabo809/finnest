CREATE TABLE bank_accounts (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    bank_name VARCHAR(50) NOT NULL,
    nickname VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_bank_accounts_user ON bank_accounts(user_id);

ALTER TABLE bank_imports ADD COLUMN account_id UUID REFERENCES bank_accounts(id) ON DELETE SET NULL;
ALTER TABLE bank_imports ADD COLUMN period_start DATE;
ALTER TABLE bank_imports ADD COLUMN period_end DATE;

UPDATE bank_imports i
SET period_start = s.first_date, period_end = s.last_date
FROM (
    SELECT import_id, MIN(tx_date) AS first_date, MAX(tx_date) AS last_date
    FROM bank_transactions
    GROUP BY import_id
) s
WHERE s.import_id = i.id;

CREATE INDEX idx_bank_imports_account ON bank_imports(account_id);

CREATE TABLE profile_items (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    kind VARCHAR(10) NOT NULL CHECK (kind IN ('INCOME', 'EXPENSE')),
    item_key VARCHAR(80) NOT NULL,
    label VARCHAR(120) NOT NULL,
    amount NUMERIC(12,2) NOT NULL CHECK (amount >= 0),
    frequency VARCHAR(10) NOT NULL DEFAULT 'MONTHLY',
    expected_day INT CHECK (expected_day IS NULL OR expected_day BETWEEN 1 AND 31),
    source VARCHAR(10) NOT NULL DEFAULT 'DECLARED',
    is_custom BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, item_key)
);

CREATE INDEX idx_profile_items_user ON profile_items(user_id, kind);

CREATE TABLE onboarding_state (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    declared_account_count INT CHECK (declared_account_count IS NULL OR declared_account_count BETWEEN 1 AND 10),
    status VARCHAR(12) NOT NULL DEFAULT 'IN_PROGRESS',
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
