--liquibase formatted sql

--changeset naxish:005-01
UPDATE business_settings
SET value = value - 'redemptionStepPoints' - 'minRedeemPoints' - 'maxPointsDiscountPercent', updated_at = now()
WHERE key = 'loyalty';
UPDATE business_settings
SET value = value || '{"minPaymentAmount": 1.00}'::jsonb, updated_at = now()
WHERE key = 'pricing';
--rollback SELECT 1;
