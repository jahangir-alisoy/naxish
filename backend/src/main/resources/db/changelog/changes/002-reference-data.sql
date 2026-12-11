--liquibase formatted sql

--changeset naxish:002-01
INSERT INTO business_settings (key, value, updated_at) VALUES
('pricing', '{"paymentFeePercent": 2.50, "paymentFeeFixed": 0.20, "otherVariableCostPercent": 0.00, "otherVariableCostFixed": 0.30, "minMarginAmount": 1.00, "minMarginPercent": 5.00, "lowStockThreshold": 5, "reservationTtlMinutes": 15}'::jsonb, now()),
('loyalty', '{"pointsPerAzn": 1, "pointValueAzn": 0.01, "expectedRedemptionPercent": 70.00, "redemptionStepPoints": 100, "minRedeemPoints": 100, "maxPointsDiscountPercent": 20.00, "awardTrigger": "FULFILLED", "tierWindowMonths": 0, "referral": {"minFirstOrderAmount": 10.00, "maxRewardsPerMonth": 5, "maxRefereeAccountAgeDays": 30}}'::jsonb, now()),
('membership', '{"plusQualifyingSpendAmount": 100.00, "plusQualifyingWindowDays": 180, "earnedPlusDurationDays": 365}'::jsonb, now()),
('recommendation', '{"weights": {"interest": 30, "budget": 20, "value": 15, "loyalty": 15, "discovery": 10, "business": 10}, "signalWeights": {"purchase": 5.0, "explicitPreference": 4.0, "favorite": 3.0, "cartAdd": 2.0, "detailView": 0.5, "search": 0.5}, "minRelevance": 20, "explorationPercent": 15, "decayHalfLifeDays": 60, "eventRetentionDays": 180, "frequencyCap": {"maxServes": 3, "windowDays": 7}, "diversity": {"maxPerPartnerTop10": 2, "maxPerCategoryTop10": 3}, "variants": [{"name": "control", "allocationPercent": 100}]}'::jsonb, now())
ON CONFLICT (key) DO NOTHING;
--rollback SELECT 1;

--changeset naxish:002-02
INSERT INTO categories (id, slug, name, icon_key, sort_order, active, created_at, updated_at) VALUES
('10000000-0000-0000-0000-000000000001', 'cinema', '{"az": "Kino", "en": "Cinema"}'::jsonb, 'film', 1, TRUE, now(), now()),
('10000000-0000-0000-0000-000000000002', 'theatre', '{"az": "Teatr", "en": "Theatre"}'::jsonb, 'drama', 2, TRUE, now(), now()),
('10000000-0000-0000-0000-000000000003', 'festivals', '{"az": "Festivallar", "en": "Festivals"}'::jsonb, 'music', 3, TRUE, now(), now()),
('10000000-0000-0000-0000-000000000004', 'workshops', '{"az": "Master-klaslar", "en": "Workshops"}'::jsonb, 'palette', 4, TRUE, now(), now()),
('10000000-0000-0000-0000-000000000005', 'museums', '{"az": "Muzeylər", "en": "Museums"}'::jsonb, 'landmark', 5, TRUE, now(), now()),
('10000000-0000-0000-0000-000000000006', 'exhibitions', '{"az": "Sərgilər", "en": "Exhibitions"}'::jsonb, 'frame', 6, TRUE, now(), now()),
('10000000-0000-0000-0000-000000000007', 'book-coupons', '{"az": "Kitab kuponları", "en": "Book coupons"}'::jsonb, 'book', 7, TRUE, now(), now()),
('10000000-0000-0000-0000-000000000008', 'transport', '{"az": "Nəqliyyat endirimləri", "en": "Transport discounts"}'::jsonb, 'bus', 8, TRUE, now(), now()),
('10000000-0000-0000-0000-000000000009', 'services', '{"az": "Digər xidmətlər", "en": "Other services"}'::jsonb, 'sparkles', 9, TRUE, now(), now())
ON CONFLICT (id) DO NOTHING;
--rollback SELECT 1;

--changeset naxish:002-03
INSERT INTO membership_plans (code, name, description, features, price, billing_period, purchasable, updated_at) VALUES
('FREE', '{"az": "Free", "en": "Free"}'::jsonb,
 '{"az": "Bütün ictimai təklifləri görün və alın.", "en": "Browse and buy every public offer."}'::jsonb,
 '[]'::jsonb, NULL, NULL, FALSE, now()),
('PLUS', '{"az": "Plus", "en": "Plus"}'::jsonb,
 '{"az": "Xallar, səviyyələr, tapşırıqlar, şəxsi tövsiyələr və eksklüziv təkliflər.", "en": "Points, tiers, tasks, personal recommendations and exclusive offers."}'::jsonb,
 '["LOYALTY_POINTS", "LOYALTY_TASKS", "TIERS", "POINTS_REDEMPTION", "PERSONALIZED_RECOMMENDATIONS", "EXCLUSIVE_OFFERS"]'::jsonb, 4.99, 'MONTH', TRUE, now())
ON CONFLICT (code) DO NOTHING;
--rollback SELECT 1;

--changeset naxish:002-04
INSERT INTO loyalty_tiers (code, name, threshold_points, earn_multiplier, benefits, sort_order) VALUES
('BRONZE', '{"az": "Bürünc", "en": "Bronze"}'::jsonb, 0, 1.00,
 '{"az": ["Hər 1 ₼ üçün 1 xal"], "en": ["1 point for every 1 ₼"]}'::jsonb, 1),
('SILVER', '{"az": "Gümüş", "en": "Silver"}'::jsonb, 100, 1.10,
 '{"az": ["Xallarda 10% bonus", "Gümüş üzvlər üçün kampaniyalar"], "en": ["10% bonus points", "Silver member campaigns"]}'::jsonb, 2),
('GOLD', '{"az": "Qızıl", "en": "Gold"}'::jsonb, 500, 1.25,
 '{"az": ["Xallarda 25% bonus", "Eksklüziv Plus təkliflərinə ilk giriş"], "en": ["25% bonus points", "First access to exclusive Plus offers"]}'::jsonb, 3)
ON CONFLICT (code) DO NOTHING;
--rollback SELECT 1;
