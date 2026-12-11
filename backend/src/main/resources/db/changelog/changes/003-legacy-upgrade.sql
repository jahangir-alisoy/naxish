--liquibase formatted sql

--changeset naxish:003-01
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT count(*) FROM information_schema.tables WHERE table_schema = current_schema() AND table_name = 'user_roles'
DELETE FROM users u
WHERE u.id = '40000000-0000-0000-0000-000000000001'
  AND NOT EXISTS (SELECT 1 FROM orders o WHERE o.user_id = u.id);
DROP TABLE user_roles;

UPDATE users SET
    email = split_part(email, '@', 1) || '@naxish.test',
    email_canonical = split_part(email_canonical, '@', 1) || '@naxish.test',
    updated_at = now()
WHERE id::text LIKE '40000000-%';

ALTER TABLE audit_logs DROP CONSTRAINT audit_logs_actor_type_check;
UPDATE audit_logs SET actor_type = 'USER' WHERE actor_type = 'ADMIN';
ALTER TABLE audit_logs ADD CONSTRAINT audit_logs_actor_type_check CHECK (actor_type IN ('USER', 'SYSTEM'));

ALTER TABLE business_settings DROP COLUMN updated_by;

ALTER TABLE inventory_movements DROP CONSTRAINT inventory_movements_movement_type_check;
DELETE FROM inventory_movements WHERE movement_type = 'ADJUSTMENT';
ALTER TABLE inventory_movements ADD CONSTRAINT inventory_movements_movement_type_check CHECK (movement_type IN ('RESERVE', 'RELEASE', 'SELL', 'RESTOCK'));
ALTER TABLE inventory_movements DROP COLUMN reason;
ALTER TABLE inventory_movements DROP COLUMN actor_user_id;

ALTER TABLE loyalty_ledger_entries DROP CONSTRAINT loyalty_ledger_entries_source_type_check;
UPDATE loyalty_ledger_entries SET source_type = 'SYSTEM' WHERE source_type = 'ADMIN';
ALTER TABLE loyalty_ledger_entries ADD CONSTRAINT loyalty_ledger_entries_source_type_check CHECK (source_type IN ('ORDER_ITEM', 'ORDER', 'TASK', 'SYSTEM'));
ALTER TABLE loyalty_ledger_entries DROP COLUMN actor_user_id;

ALTER TABLE refunds DROP COLUMN initiated_by;
ALTER TABLE redemptions DROP COLUMN redeemed_by;

ALTER TABLE memberships DROP CONSTRAINT memberships_source_check;
UPDATE memberships SET source = 'GIFT', granted_by = NULL WHERE source = 'ADMIN';
ALTER TABLE memberships ADD CONSTRAINT memberships_source_check CHECK (source IN ('DEFAULT', 'EARNED', 'GIFT', 'SUBSCRIPTION'));

ALTER TABLE referrals DROP CONSTRAINT referrals_status_check;
UPDATE referrals SET status = 'REJECTED' WHERE status = 'UNDER_REVIEW';
ALTER TABLE referrals ADD CONSTRAINT referrals_status_check CHECK (status IN ('PENDING', 'QUALIFIED', 'REJECTED', 'REVERSED'));
ALTER TABLE referrals RENAME COLUMN review_note TO note;
ALTER TABLE referrals DROP COLUMN reviewed_by;
--rollback SELECT 1;
