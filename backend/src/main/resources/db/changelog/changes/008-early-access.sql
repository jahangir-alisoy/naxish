--liquibase formatted sql

--changeset naxish:008-01
ALTER TABLE business_settings DROP CONSTRAINT business_settings_key_check;
ALTER TABLE business_settings ADD CONSTRAINT business_settings_key_check
    CHECK (key IN ('pricing', 'loyalty', 'membership', 'recommendation', 'notifications'));
INSERT INTO business_settings (key, value, updated_at, version)
VALUES ('notifications', '{"superDealMinSavingsPercent": 20}'::jsonb, now(), 0)
ON CONFLICT (key) DO NOTHING;
UPDATE business_settings SET value = value || '{"earlyAccessHours": 48}'::jsonb, updated_at = now() WHERE key = 'membership';
UPDATE membership_plans SET features = features || '["EARLY_ACCESS"]'::jsonb, updated_at = now()
WHERE code = 'PLUS' AND NOT features @> '["EARLY_ACCESS"]'::jsonb;
--rollback SELECT 1;

--changeset naxish:008-02
ALTER TABLE offers ADD COLUMN plus_announced_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE offers ADD COLUMN public_announced_at TIMESTAMP WITH TIME ZONE;
UPDATE offers SET plus_announced_at = now(), public_announced_at = now();
ALTER TABLE user_preferences ADD COLUMN deal_emails BOOLEAN NOT NULL DEFAULT TRUE;

CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    kind VARCHAR(20) NOT NULL CHECK (kind IN ('EARLY_ACCESS', 'EXCLUSIVE', 'SUPER_DEAL', 'LEAGUE_PRIZE', 'GIFT_REDEEMED')),
    offer_id UUID REFERENCES offers (id) ON DELETE CASCADE,
    params JSONB NOT NULL DEFAULT '{}'::jsonb,
    dedupe_key VARCHAR(120) NOT NULL,
    read_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_notifications_dedupe UNIQUE (user_id, dedupe_key)
);
CREATE INDEX idx_notifications_user_created ON notifications (user_id, created_at DESC);
--rollback DROP TABLE notifications; ALTER TABLE user_preferences DROP COLUMN deal_emails; ALTER TABLE offers DROP COLUMN public_announced_at; ALTER TABLE offers DROP COLUMN plus_announced_at;
