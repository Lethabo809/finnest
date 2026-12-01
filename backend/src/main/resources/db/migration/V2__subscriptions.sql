CREATE TABLE subscriptions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    amount NUMERIC(12,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'ZAR',
    billing_cycle VARCHAR(10) NOT NULL,
    next_renewal_date DATE,
    is_trial BOOLEAN NOT NULL DEFAULT FALSE,
    trial_end_date DATE,
    status VARCHAR(10) NOT NULL DEFAULT 'ACTIVE',
    cancelled_on DATE,
    cancellation_confirmation VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_subscriptions_user ON subscriptions(user_id);
CREATE INDEX idx_subscriptions_user_status ON subscriptions(user_id, status);
