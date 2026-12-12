--liquibase formatted sql

--changeset naxish:011-01
CREATE TABLE league_rivals (
    user_id UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    monthly_target INTEGER NOT NULL CHECK (monthly_target > 0),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
--rollback DROP TABLE league_rivals;

--changeset naxish:011-02 context:demo
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT count(*) FROM league_rivals
INSERT INTO users (id, email, email_canonical, username, first_name, last_name, phone, status, avatar_file_id, referral_code, registration_ip_hash, created_at, updated_at, version, email_verified_at) VALUES
('45000000-0000-0000-0000-000000000001', 'rival01@naxish.test', 'rival01@naxish.test', NULL, 'Rauf', 'Hacıyev', NULL, 'ACTIVE', NULL, 'RIVAL001', NULL, now() - interval '210 days', now(), 0, now() - interval '210 days'),
('45000000-0000-0000-0000-000000000002', 'rival02@naxish.test', 'rival02@naxish.test', NULL, 'Səidə', 'Əlizadə', NULL, 'ACTIVE', NULL, 'RIVAL002', NULL, now() - interval '190 days', now(), 0, now() - interval '190 days'),
('45000000-0000-0000-0000-000000000003', 'rival03@naxish.test', 'rival03@naxish.test', NULL, 'Kənan', 'Novruzov', NULL, 'ACTIVE', NULL, 'RIVAL003', NULL, now() - interval '175 days', now(), 0, now() - interval '175 days'),
('45000000-0000-0000-0000-000000000004', 'rival04@naxish.test', 'rival04@naxish.test', NULL, 'Nərmin', 'Cəfərova', NULL, 'ACTIVE', NULL, 'RIVAL004', NULL, now() - interval '160 days', now(), 0, now() - interval '160 days'),
('45000000-0000-0000-0000-000000000005', 'rival05@naxish.test', 'rival05@naxish.test', NULL, 'Fərid', 'Qasımov', NULL, 'ACTIVE', NULL, 'RIVAL005', NULL, now() - interval '150 days', now(), 0, now() - interval '150 days'),
('45000000-0000-0000-0000-000000000006', 'rival06@naxish.test', 'rival06@naxish.test', NULL, 'Ülviyyə', 'Mirzəyeva', NULL, 'ACTIVE', NULL, 'RIVAL006', NULL, now() - interval '140 days', now(), 0, now() - interval '140 days'),
('45000000-0000-0000-0000-000000000007', 'rival07@naxish.test', 'rival07@naxish.test', NULL, 'Emil', 'Sadıqov', NULL, 'ACTIVE', NULL, 'RIVAL007', NULL, now() - interval '130 days', now(), 0, now() - interval '130 days'),
('45000000-0000-0000-0000-000000000008', 'rival08@naxish.test', 'rival08@naxish.test', NULL, 'Aytən', 'Bağırova', NULL, 'ACTIVE', NULL, 'RIVAL008', NULL, now() - interval '120 days', now(), 0, now() - interval '120 days'),
('45000000-0000-0000-0000-000000000009', 'rival09@naxish.test', 'rival09@naxish.test', NULL, 'Vüqar', 'Əhmədov', NULL, 'ACTIVE', NULL, 'RIVAL009', NULL, now() - interval '110 days', now(), 0, now() - interval '110 days'),
('45000000-0000-0000-0000-000000000010', 'rival10@naxish.test', 'rival10@naxish.test', NULL, 'Könül', 'Paşayeva', NULL, 'ACTIVE', NULL, 'RIVAL010', NULL, now() - interval '100 days', now(), 0, now() - interval '100 days'),
('45000000-0000-0000-0000-000000000011', 'rival11@naxish.test', 'rival11@naxish.test', NULL, 'Samir', 'Rüstəmov', NULL, 'ACTIVE', NULL, 'RIVAL011', NULL, now() - interval '95 days', now(), 0, now() - interval '95 days'),
('45000000-0000-0000-0000-000000000012', 'rival12@naxish.test', 'rival12@naxish.test', NULL, 'Toğrul', 'Əsədov', NULL, 'ACTIVE', NULL, 'RIVAL012', NULL, now() - interval '90 days', now(), 0, now() - interval '90 days'),
('45000000-0000-0000-0000-000000000013', 'rival13@naxish.test', 'rival13@naxish.test', NULL, 'Mehriban', 'Talıbova', NULL, 'ACTIVE', NULL, 'RIVAL013', NULL, now() - interval '85 days', now(), 0, now() - interval '85 days'),
('45000000-0000-0000-0000-000000000014', 'rival14@naxish.test', 'rival14@naxish.test', NULL, 'Zaur', 'İbrahimov', NULL, 'ACTIVE', NULL, 'RIVAL014', NULL, now() - interval '80 days', now(), 0, now() - interval '80 days'),
('45000000-0000-0000-0000-000000000015', 'rival15@naxish.test', 'rival15@naxish.test', NULL, 'Gülnar', 'Zeynalova', NULL, 'ACTIVE', NULL, 'RIVAL015', NULL, now() - interval '75 days', now(), 0, now() - interval '75 days'),
('45000000-0000-0000-0000-000000000016', 'rival16@naxish.test', 'rival16@naxish.test', NULL, 'Tofiq', 'Məlikov', NULL, 'ACTIVE', NULL, 'RIVAL016', NULL, now() - interval '70 days', now(), 0, now() - interval '70 days'),
('45000000-0000-0000-0000-000000000017', 'rival17@naxish.test', 'rival17@naxish.test', NULL, 'Arzu', 'Həsənli', NULL, 'ACTIVE', NULL, 'RIVAL017', NULL, now() - interval '65 days', now(), 0, now() - interval '65 days'),
('45000000-0000-0000-0000-000000000018', 'rival18@naxish.test', 'rival18@naxish.test', NULL, 'Nihad', 'Vəliyev', NULL, 'ACTIVE', NULL, 'RIVAL018', NULL, now() - interval '60 days', now(), 0, now() - interval '60 days'),
('45000000-0000-0000-0000-000000000019', 'rival19@naxish.test', 'rival19@naxish.test', NULL, 'Sevinc', 'Orucova', NULL, 'ACTIVE', NULL, 'RIVAL019', NULL, now() - interval '55 days', now(), 0, now() - interval '55 days'),
('45000000-0000-0000-0000-000000000020', 'rival20@naxish.test', 'rival20@naxish.test', NULL, 'Cavid', 'Kazımov', NULL, 'ACTIVE', NULL, 'RIVAL020', NULL, now() - interval '50 days', now(), 0, now() - interval '50 days'),
('45000000-0000-0000-0000-000000000021', 'rival21@naxish.test', 'rival21@naxish.test', NULL, 'İlahə', 'Səmədova', NULL, 'ACTIVE', NULL, 'RIVAL021', NULL, now() - interval '45 days', now(), 0, now() - interval '45 days'),
('45000000-0000-0000-0000-000000000022', 'rival22@naxish.test', 'rival22@naxish.test', NULL, 'Ramil', 'Hümbətov', NULL, 'ACTIVE', NULL, 'RIVAL022', NULL, now() - interval '40 days', now(), 0, now() - interval '40 days'),
('45000000-0000-0000-0000-000000000023', 'rival23@naxish.test', 'rival23@naxish.test', NULL, 'Xədicə', 'Abdullayeva', NULL, 'ACTIVE', NULL, 'RIVAL023', NULL, now() - interval '35 days', now(), 0, now() - interval '35 days')
ON CONFLICT DO NOTHING;
INSERT INTO memberships (user_id, plan_code, source, starts_at, ends_at, granted_by, reason, updated_at, version)
SELECT u.id, 'PLUS', 'EARNED', now() - interval '60 days', now() + make_interval(days => v.days), NULL, 'QUALIFYING_SPEND', now(), 0
FROM (VALUES
('45000000-0000-0000-0000-000000000001', 210),
('45000000-0000-0000-0000-000000000002', 190),
('45000000-0000-0000-0000-000000000003', 175),
('45000000-0000-0000-0000-000000000004', 160),
('45000000-0000-0000-0000-000000000005', 150),
('45000000-0000-0000-0000-000000000006', 140),
('45000000-0000-0000-0000-000000000007', 130),
('45000000-0000-0000-0000-000000000008', 120),
('45000000-0000-0000-0000-000000000009', 110),
('45000000-0000-0000-0000-000000000010', 100),
('45000000-0000-0000-0000-000000000011', 95),
('45000000-0000-0000-0000-000000000012', 90),
('45000000-0000-0000-0000-000000000013', 85),
('45000000-0000-0000-0000-000000000014', 80),
('45000000-0000-0000-0000-000000000015', 75),
('45000000-0000-0000-0000-000000000016', 70),
('45000000-0000-0000-0000-000000000017', 65),
('45000000-0000-0000-0000-000000000018', 60),
('45000000-0000-0000-0000-000000000019', 55),
('45000000-0000-0000-0000-000000000020', 50),
('45000000-0000-0000-0000-000000000021', 45),
('45000000-0000-0000-0000-000000000022', 40),
('45000000-0000-0000-0000-000000000023', 35)
) AS v(id, days) JOIN users u ON u.id = v.id::uuid
ON CONFLICT DO NOTHING;
INSERT INTO loyalty_accounts (user_id, available_points, lifetime_earned_points, lifetime_redeemed_points, tier_qualifying_points, tier_code, flagged_for_review, updated_at, version)
SELECT u.id, v.available, v.earned, v.redeemed, v.qualifying, v.tier, FALSE, now(), 0
FROM (VALUES
('45000000-0000-0000-0000-000000000001', 942, 2480, 1538, 2480, 'GOLD'),
('45000000-0000-0000-0000-000000000002', 745, 1960, 1215, 1960, 'GOLD'),
('45000000-0000-0000-0000-000000000003', 578, 1520, 942, 1520, 'GOLD'),
('45000000-0000-0000-0000-000000000004', 509, 1340, 831, 1340, 'GOLD'),
('45000000-0000-0000-0000-000000000005', 422, 1110, 688, 1110, 'GOLD'),
('45000000-0000-0000-0000-000000000006', 372, 980, 608, 980, 'GOLD'),
('45000000-0000-0000-0000-000000000007', 327, 860, 533, 860, 'GOLD'),
('45000000-0000-0000-0000-000000000008', 289, 760, 471, 760, 'GOLD'),
('45000000-0000-0000-0000-000000000009', 262, 690, 428, 690, 'GOLD'),
('45000000-0000-0000-0000-000000000010', 232, 610, 378, 610, 'GOLD'),
('45000000-0000-0000-0000-000000000011', 205, 540, 335, 540, 'GOLD'),
('45000000-0000-0000-0000-000000000012', 163, 430, 267, 430, 'SILVER'),
('45000000-0000-0000-0000-000000000013', 91, 240, 149, 240, 'SILVER'),
('45000000-0000-0000-0000-000000000014', 35, 92, 57, 92, 'BRONZE'),
('45000000-0000-0000-0000-000000000015', 32, 84, 52, 84, 'BRONZE'),
('45000000-0000-0000-0000-000000000016', 29, 77, 48, 77, 'BRONZE'),
('45000000-0000-0000-0000-000000000017', 26, 68, 42, 68, 'BRONZE'),
('45000000-0000-0000-0000-000000000018', 22, 59, 37, 59, 'BRONZE'),
('45000000-0000-0000-0000-000000000019', 19, 51, 32, 51, 'BRONZE'),
('45000000-0000-0000-0000-000000000020', 17, 44, 27, 44, 'BRONZE'),
('45000000-0000-0000-0000-000000000021', 14, 36, 22, 36, 'BRONZE'),
('45000000-0000-0000-0000-000000000022', 10, 27, 17, 27, 'BRONZE'),
('45000000-0000-0000-0000-000000000023', 7, 18, 11, 18, 'BRONZE')
) AS v(id, available, earned, redeemed, qualifying, tier) JOIN users u ON u.id = v.id::uuid
ON CONFLICT DO NOTHING;
INSERT INTO league_rivals (user_id, monthly_target)
SELECT u.id, v.target
FROM (VALUES
('45000000-0000-0000-0000-000000000001', 1400),
('45000000-0000-0000-0000-000000000002', 1150),
('45000000-0000-0000-0000-000000000003', 960),
('45000000-0000-0000-0000-000000000004', 820),
('45000000-0000-0000-0000-000000000005', 700),
('45000000-0000-0000-0000-000000000006', 600),
('45000000-0000-0000-0000-000000000007', 520),
('45000000-0000-0000-0000-000000000008', 450),
('45000000-0000-0000-0000-000000000009', 380),
('45000000-0000-0000-0000-000000000010', 310),
('45000000-0000-0000-0000-000000000011', 240),
('45000000-0000-0000-0000-000000000012', 700),
('45000000-0000-0000-0000-000000000013', 260),
('45000000-0000-0000-0000-000000000014', 520),
('45000000-0000-0000-0000-000000000015', 440),
('45000000-0000-0000-0000-000000000016', 380),
('45000000-0000-0000-0000-000000000017', 320),
('45000000-0000-0000-0000-000000000018', 270),
('45000000-0000-0000-0000-000000000019', 220),
('45000000-0000-0000-0000-000000000020', 180),
('45000000-0000-0000-0000-000000000021', 140),
('45000000-0000-0000-0000-000000000022', 110),
('45000000-0000-0000-0000-000000000023', 80),
('40000000-0000-0000-0000-000000000004', 560),
('41000000-0000-0000-0000-000000000001', 900),
('41000000-0000-0000-0000-000000000002', 780),
('41000000-0000-0000-0000-000000000003', 640),
('41000000-0000-0000-0000-000000000004', 560),
('41000000-0000-0000-0000-000000000005', 480),
('41000000-0000-0000-0000-000000000006', 420),
('41000000-0000-0000-0000-000000000007', 150),
('41000000-0000-0000-0000-000000000008', 360),
('41000000-0000-0000-0000-000000000009', 300),
('41000000-0000-0000-0000-000000000010', 240),
('41000000-0000-0000-0000-000000000011', 180)
) AS v(id, target) JOIN users u ON u.id = v.id::uuid JOIN loyalty_accounts a ON a.user_id = u.id
ON CONFLICT DO NOTHING;
--rollback DELETE FROM league_rivals; DELETE FROM users WHERE id::text LIKE '45000000-%';
