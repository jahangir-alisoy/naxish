--liquibase formatted sql

--changeset naxish:006-01
ALTER TABLE loyalty_ledger_entries DROP CONSTRAINT ck_ledger_sign;
ALTER TABLE loyalty_ledger_entries DROP CONSTRAINT loyalty_ledger_entries_entry_type_check;
ALTER TABLE loyalty_ledger_entries DROP CONSTRAINT loyalty_ledger_entries_source_type_check;
ALTER TABLE loyalty_ledger_entries ADD CONSTRAINT loyalty_ledger_entries_entry_type_check
    CHECK (entry_type IN ('EARN_PURCHASE', 'EARN_TASK', 'EARN_BONUS', 'REDEEM', 'REVERSAL', 'ADJUSTMENT'));
ALTER TABLE loyalty_ledger_entries ADD CONSTRAINT loyalty_ledger_entries_source_type_check
    CHECK (source_type IN ('ORDER_ITEM', 'ORDER', 'TASK', 'CHECK_IN', 'LEAGUE', 'PROMO', 'REFERRAL', 'SYSTEM'));
ALTER TABLE loyalty_ledger_entries ADD CONSTRAINT ck_ledger_sign CHECK (
    (entry_type IN ('EARN_PURCHASE', 'EARN_TASK', 'EARN_BONUS') AND points > 0)
    OR (entry_type = 'REDEEM' AND points < 0)
    OR entry_type IN ('REVERSAL', 'ADJUSTMENT'));
CREATE INDEX idx_ledger_created ON loyalty_ledger_entries (created_at);
DELETE FROM task_progress WHERE task_id IN (SELECT id FROM loyalty_tasks WHERE task_type = 'REFERRAL');
DELETE FROM loyalty_tasks WHERE task_type = 'REFERRAL';
ALTER TABLE loyalty_tasks DROP CONSTRAINT loyalty_tasks_task_type_check;
ALTER TABLE loyalty_tasks ADD CONSTRAINT loyalty_tasks_task_type_check
    CHECK (task_type IN ('DISTINCT_PARTNERS', 'BUNDLE_PURCHASE', 'EVENT_ATTENDANCE', 'NEW_CATEGORY'));
--rollback SELECT 1;

--changeset naxish:006-02
CREATE TABLE daily_check_ins (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    day DATE NOT NULL,
    streak INTEGER NOT NULL CHECK (streak >= 1),
    points INTEGER NOT NULL CHECK (points >= 0),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_daily_check_ins_day UNIQUE (user_id, day)
);
--rollback DROP TABLE daily_check_ins;

--changeset naxish:006-03
UPDATE business_settings
SET value = jsonb_set(value || '{"checkInPoints": [5, 5, 10, 10, 15, 15, 30], "leaguePrizes": [150, 100, 50]}'::jsonb,
        '{referral,rewardPoints}', '50'::jsonb), updated_at = now()
WHERE key = 'loyalty';
--rollback SELECT 1;
