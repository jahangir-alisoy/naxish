--liquibase formatted sql

--changeset naxish:007-01
CREATE TABLE promo_codes (
    id UUID PRIMARY KEY,
    code VARCHAR(32) NOT NULL,
    code_key VARCHAR(32) NOT NULL,
    kind VARCHAR(20) NOT NULL CHECK (kind IN ('DISCOUNT', 'PLUS_DAYS')),
    source VARCHAR(20) NOT NULL CHECK (source IN ('NAXISH', 'CAMPAIGN', 'PARTNER', 'PERSON', 'GIFT')),
    percent_off INTEGER CHECK (percent_off BETWEEN 1 AND 100),
    plus_days INTEGER CHECK (plus_days > 0),
    owner_user_id UUID REFERENCES users (id) ON DELETE SET NULL,
    owner_reward_points INTEGER NOT NULL DEFAULT 0 CHECK (owner_reward_points >= 0),
    max_redemptions INTEGER CHECK (max_redemptions > 0),
    redemption_count INTEGER NOT NULL DEFAULT 0 CHECK (redemption_count >= 0),
    starts_at TIMESTAMP WITH TIME ZONE,
    ends_at TIMESTAMP WITH TIME ZONE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    paid_amount NUMERIC(12, 2),
    provider_reference VARCHAR(80),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_promo_codes_key UNIQUE (code_key),
    CONSTRAINT uq_promo_codes_provider_reference UNIQUE (provider_reference),
    CONSTRAINT ck_promo_codes_kind CHECK (
        (kind = 'DISCOUNT' AND percent_off IS NOT NULL AND plus_days IS NULL)
        OR (kind = 'PLUS_DAYS' AND plus_days IS NOT NULL AND percent_off IS NULL))
);
CREATE INDEX idx_promo_codes_owner ON promo_codes (owner_user_id, created_at DESC);

CREATE TABLE promo_redemptions (
    id UUID PRIMARY KEY,
    promo_code_id UUID NOT NULL REFERENCES promo_codes (id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_promo_redemptions UNIQUE (promo_code_id, user_id)
);
CREATE INDEX idx_promo_redemptions_user ON promo_redemptions (user_id);

ALTER TABLE membership_purchases ADD COLUMN promo_code_id UUID REFERENCES promo_codes (id) ON DELETE SET NULL;
--rollback ALTER TABLE membership_purchases DROP COLUMN promo_code_id; DROP TABLE promo_redemptions; DROP TABLE promo_codes;

--changeset naxish:007-02 context:demo
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT count(*) FROM promo_codes WHERE id::text LIKE '90000000-%'
INSERT INTO promo_codes (id, code, code_key, kind, source, percent_off, plus_days, owner_user_id, owner_reward_points, max_redemptions, redemption_count, starts_at, ends_at, active, paid_amount, provider_reference, created_at, updated_at, version) VALUES
('90000000-0000-0000-0000-000000000001', 'WELCOME50', 'WELCOME50', 'DISCOUNT', 'NAXISH', 50, NULL, NULL, 0, NULL, 0, NULL, NULL, TRUE, NULL, NULL, now(), now(), 0),
('90000000-0000-0000-0000-000000000002', 'NAXISH7', 'NAXISH7', 'PLUS_DAYS', 'CAMPAIGN', NULL, 7, NULL, 0, 1000, 0, NULL, NULL, TRUE, NULL, NULL, now(), now(), 0),
('90000000-0000-0000-0000-000000000003', 'LEYLA20', 'LEYLA20', 'DISCOUNT', 'PERSON', 20, NULL, '40000000-0000-0000-0000-000000000004', 30, NULL, 0, NULL, NULL, TRUE, NULL, NULL, now(), now(), 0),
('90000000-0000-0000-0000-000000000004', 'NX-7QAM-K2PD', 'NX7QAMK2PD', 'PLUS_DAYS', 'GIFT', NULL, 30, '40000000-0000-0000-0000-000000000003', 0, 1, 0, NULL, NULL, TRUE, 4.99, NULL, now() - interval '3 days', now(), 0);
--rollback DELETE FROM promo_codes WHERE id::text LIKE '90000000-%';
