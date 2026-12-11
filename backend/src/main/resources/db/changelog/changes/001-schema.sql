--liquibase formatted sql

--changeset naxish:001-01
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT count(*) FROM pg_available_extensions WHERE name = 'pg_trgm'
CREATE EXTENSION IF NOT EXISTS pg_trgm;
--rollback DROP EXTENSION IF EXISTS pg_trgm;

--changeset naxish:001-02
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT count(*) FROM information_schema.tables WHERE table_schema = current_schema() AND table_name = 'users'
CREATE TABLE stored_files (
    id UUID PRIMARY KEY,
    owner_user_id UUID NOT NULL,
    purpose VARCHAR(30) NOT NULL CHECK (purpose IN ('AVATAR')),
    content_type VARCHAR(100) NOT NULL,
    size_bytes BIGINT NOT NULL CHECK (size_bytes >= 0),
    sha256 VARCHAR(64) NOT NULL,
    storage_provider VARCHAR(20) NOT NULL CHECK (storage_provider IN ('DATABASE', 'LOCAL')),
    storage_key VARCHAR(255),
    data BYTEA,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_stored_files_owner ON stored_files (owner_user_id);

CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    email_canonical VARCHAR(254) NOT NULL,
    username VARCHAR(30),
    first_name VARCHAR(50),
    last_name VARCHAR(50),
    phone VARCHAR(16),
    status VARCHAR(30) NOT NULL CHECK (status IN ('PROFILE_INCOMPLETE', 'ACTIVE', 'SUSPENDED')),
    avatar_file_id UUID REFERENCES stored_files (id) ON DELETE SET NULL,
    referral_code VARCHAR(12) NOT NULL,
    registration_ip_hash VARCHAR(64),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    email_verified_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT uq_users_referral_code UNIQUE (referral_code)
);
CREATE INDEX idx_users_email_canonical ON users (email_canonical);

CREATE TABLE user_sessions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    last_seen_at TIMESTAMP WITH TIME ZONE NOT NULL,
    idle_expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    absolute_expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at TIMESTAMP WITH TIME ZONE,
    revoke_reason VARCHAR(40),
    user_agent VARCHAR(200),
    ip_hash VARCHAR(64),
    CONSTRAINT uq_user_sessions_token_hash UNIQUE (token_hash)
);
CREATE INDEX idx_user_sessions_user ON user_sessions (user_id);
CREATE INDEX idx_user_sessions_absolute_expiry ON user_sessions (absolute_expires_at);

CREATE TABLE otp_challenges (
    id UUID PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    purpose VARCHAR(20) NOT NULL CHECK (purpose IN ('SIGN_IN', 'EMAIL_CHANGE')),
    user_id UUID REFERENCES users (id) ON DELETE CASCADE,
    code_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    attempt_count INTEGER NOT NULL DEFAULT 0,
    max_attempts INTEGER NOT NULL,
    consumed_at TIMESTAMP WITH TIME ZONE,
    locked_at TIMESTAMP WITH TIME ZONE,
    superseded_at TIMESTAMP WITH TIME ZONE,
    request_ip_hash VARCHAR(64),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_otp_challenges_email ON otp_challenges (email, purpose, created_at DESC);

CREATE TABLE user_preferences (
    user_id UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    locale VARCHAR(2) NOT NULL DEFAULT 'az' CHECK (locale IN ('az', 'en')),
    theme VARCHAR(10) NOT NULL DEFAULT 'SYSTEM' CHECK (theme IN ('LIGHT', 'DARK', 'SYSTEM')),
    personalization_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    personalization_decided_at TIMESTAMP WITH TIME ZONE,
    preferred_category_ids JSONB NOT NULL DEFAULT '[]'::jsonb,
    budget_min NUMERIC(12, 2),
    budget_max NUMERIC(12, 2),
    city VARCHAR(60),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY,
    actor_user_id UUID,
    actor_type VARCHAR(10) NOT NULL CHECK (actor_type IN ('USER', 'SYSTEM')),
    action VARCHAR(80) NOT NULL,
    target_type VARCHAR(40),
    target_id VARCHAR(64),
    details JSONB NOT NULL DEFAULT '{}'::jsonb,
    request_id VARCHAR(64),
    ip_hash VARCHAR(64),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_audit_logs_target ON audit_logs (target_type, target_id);
CREATE INDEX idx_audit_logs_actor ON audit_logs (actor_user_id, created_at);
CREATE INDEX idx_audit_logs_created ON audit_logs (created_at);

CREATE TABLE business_settings (
    key VARCHAR(40) PRIMARY KEY CHECK (key IN ('pricing', 'loyalty', 'membership', 'recommendation')),
    value JSONB NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE categories (
    id UUID PRIMARY KEY,
    slug VARCHAR(60) NOT NULL,
    name JSONB NOT NULL CHECK (nullif(name ->> 'az', '') IS NOT NULL AND nullif(name ->> 'en', '') IS NOT NULL),
    icon_key VARCHAR(40) NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_categories_slug UNIQUE (slug)
);

CREATE TABLE partners (
    id UUID PRIMARY KEY,
    slug VARCHAR(80) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description JSONB NOT NULL CHECK (nullif(description ->> 'az', '') IS NOT NULL AND nullif(description ->> 'en', '') IS NOT NULL),
    city VARCHAR(60) NOT NULL,
    address VARCHAR(200),
    website_url VARCHAR(300),
    logo_path VARCHAR(300),
    demo BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(10) NOT NULL CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_partners_slug UNIQUE (slug)
);

CREATE TABLE partner_products (
    id UUID PRIMARY KEY,
    partner_id UUID NOT NULL REFERENCES partners (id),
    category_id UUID NOT NULL REFERENCES categories (id),
    product_type VARCHAR(30) NOT NULL CHECK (product_type IN ('EVENT_TICKET', 'ADMISSION', 'COUPON', 'TRANSPORT_PASS', 'DIGITAL_SUBSCRIPTION', 'SERVICE')),
    title JSONB NOT NULL CHECK (nullif(title ->> 'az', '') IS NOT NULL AND nullif(title ->> 'en', '') IS NOT NULL),
    description JSONB NOT NULL CHECK (nullif(description ->> 'az', '') IS NOT NULL AND nullif(description ->> 'en', '') IS NOT NULL),
    terms JSONB NOT NULL CHECK (nullif(terms ->> 'az', '') IS NOT NULL AND nullif(terms ->> 'en', '') IS NOT NULL),
    redemption_instructions JSONB NOT NULL CHECK (nullif(redemption_instructions ->> 'az', '') IS NOT NULL AND nullif(redemption_instructions ->> 'en', '') IS NOT NULL),
    eligibility_note JSONB CHECK (eligibility_note IS NULL OR (nullif(eligibility_note ->> 'az', '') IS NOT NULL AND nullif(eligibility_note ->> 'en', '') IS NOT NULL)),
    retail_price NUMERIC(12, 2) NOT NULL CHECK (retail_price > 0),
    currency VARCHAR(3) NOT NULL DEFAULT 'AZN' CHECK (currency = 'AZN'),
    cost_model VARCHAR(20) NOT NULL CHECK (cost_model IN ('WHOLESALE', 'COMMISSION')),
    unit_net_cost NUMERIC(12, 2),
    commission_percent NUMERIC(5, 2),
    valid_from TIMESTAMP WITH TIME ZONE NOT NULL,
    valid_until TIMESTAMP WITH TIME ZONE NOT NULL,
    event_starts_at TIMESTAMP WITH TIME ZONE,
    event_ends_at TIMESTAMP WITH TIME ZONE,
    venue_name VARCHAR(120),
    venue_address VARCHAR(200),
    city VARCHAR(60) NOT NULL,
    redemption_method VARCHAR(30) NOT NULL CHECK (redemption_method IN ('VOUCHER_CODE', 'SHOW_CODE_AT_VENUE', 'PARTNER_WEBSITE_CODE')),
    refundable BOOLEAN NOT NULL DEFAULT TRUE,
    refund_deadline_hours INTEGER NOT NULL DEFAULT 24 CHECK (refund_deadline_hours >= 0),
    restock_on_refund BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(10) NOT NULL CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_products_cost_model CHECK (
        (cost_model = 'WHOLESALE' AND unit_net_cost IS NOT NULL AND unit_net_cost >= 0)
        OR (cost_model = 'COMMISSION' AND commission_percent IS NOT NULL AND commission_percent BETWEEN 0 AND 100)),
    CONSTRAINT ck_products_validity CHECK (valid_until > valid_from)
);
CREATE INDEX idx_products_partner ON partner_products (partner_id);
CREATE INDEX idx_products_category ON partner_products (category_id);
CREATE INDEX idx_products_valid_until ON partner_products (valid_until);
CREATE INDEX idx_products_event_starts ON partner_products (event_starts_at);

CREATE TABLE product_inventory (
    product_id UUID PRIMARY KEY REFERENCES partner_products (id) ON DELETE CASCADE,
    total_quantity INTEGER NOT NULL CHECK (total_quantity >= 0),
    reserved_quantity INTEGER NOT NULL DEFAULT 0,
    sold_quantity INTEGER NOT NULL DEFAULT 0,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_inventory_consistency CHECK (reserved_quantity >= 0 AND sold_quantity >= 0 AND reserved_quantity + sold_quantity <= total_quantity)
);

CREATE TABLE inventory_movements (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES partner_products (id),
    movement_type VARCHAR(20) NOT NULL CHECK (movement_type IN ('RESERVE', 'RELEASE', 'SELL', 'RESTOCK')),
    quantity INTEGER NOT NULL,
    order_id UUID,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_inventory_movements_product ON inventory_movements (product_id, created_at);

CREATE TABLE offers (
    id UUID PRIMARY KEY,
    slug VARCHAR(100) NOT NULL,
    offer_type VARCHAR(10) NOT NULL CHECK (offer_type IN ('SINGLE', 'BUNDLE')),
    primary_category_id UUID NOT NULL REFERENCES categories (id),
    title JSONB NOT NULL CHECK (nullif(title ->> 'az', '') IS NOT NULL AND nullif(title ->> 'en', '') IS NOT NULL),
    subtitle JSONB NOT NULL CHECK (nullif(subtitle ->> 'az', '') IS NOT NULL AND nullif(subtitle ->> 'en', '') IS NOT NULL),
    description JSONB NOT NULL CHECK (nullif(description ->> 'az', '') IS NOT NULL AND nullif(description ->> 'en', '') IS NOT NULL),
    image_path VARCHAR(300),
    selling_price NUMERIC(12, 2) NOT NULL CHECK (selling_price > 0),
    currency VARCHAR(3) NOT NULL DEFAULT 'AZN' CHECK (currency = 'AZN'),
    visibility VARCHAR(10) NOT NULL CHECK (visibility IN ('PUBLIC', 'PLUS_ONLY')),
    status VARCHAR(10) NOT NULL CHECK (status IN ('DRAFT', 'PUBLISHED', 'PAUSED', 'ARCHIVED')),
    sale_starts_at TIMESTAMP WITH TIME ZONE NOT NULL,
    sale_ends_at TIMESTAMP WITH TIME ZONE NOT NULL,
    max_per_order INTEGER NOT NULL DEFAULT 10 CHECK (max_per_order BETWEEN 1 AND 10),
    business_priority INTEGER NOT NULL DEFAULT 0 CHECK (business_priority BETWEEN 0 AND 100),
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    tags JSONB NOT NULL DEFAULT '[]'::jsonb,
    search_key VARCHAR(1000) NOT NULL DEFAULT '',
    published_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_offers_slug UNIQUE (slug),
    CONSTRAINT ck_offers_sale_window CHECK (sale_ends_at > sale_starts_at)
);
CREATE INDEX idx_offers_status_sale_end ON offers (status, sale_ends_at);
CREATE INDEX idx_offers_category ON offers (primary_category_id);
CREATE INDEX idx_offers_featured ON offers (featured) WHERE featured;

CREATE TABLE offer_components (
    id UUID PRIMARY KEY,
    offer_id UUID NOT NULL REFERENCES offers (id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES partner_products (id),
    quantity INTEGER NOT NULL CHECK (quantity BETWEEN 1 AND 10),
    negotiated_unit_cost NUMERIC(12, 2) CHECK (negotiated_unit_cost IS NULL OR negotiated_unit_cost >= 0),
    sort_order INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT uq_offer_components UNIQUE (offer_id, product_id)
);
CREATE INDEX idx_offer_components_product ON offer_components (product_id);

CREATE TABLE campaigns (
    id UUID PRIMARY KEY,
    slug VARCHAR(80) NOT NULL,
    name JSONB NOT NULL CHECK (nullif(name ->> 'az', '') IS NOT NULL AND nullif(name ->> 'en', '') IS NOT NULL),
    banner_text JSONB NOT NULL CHECK (nullif(banner_text ->> 'az', '') IS NOT NULL AND nullif(banner_text ->> 'en', '') IS NOT NULL),
    audience VARCHAR(10) NOT NULL CHECK (audience IN ('ALL', 'PLUS')),
    starts_at TIMESTAMP WITH TIME ZONE NOT NULL,
    ends_at TIMESTAMP WITH TIME ZONE NOT NULL,
    bonus_points_per_unit INTEGER NOT NULL DEFAULT 0 CHECK (bonus_points_per_unit >= 0),
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(10) NOT NULL CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_campaigns_slug UNIQUE (slug),
    CONSTRAINT ck_campaigns_window CHECK (ends_at > starts_at)
);

CREATE TABLE campaign_offers (
    campaign_id UUID NOT NULL REFERENCES campaigns (id) ON DELETE CASCADE,
    offer_id UUID NOT NULL REFERENCES offers (id) ON DELETE CASCADE,
    PRIMARY KEY (campaign_id, offer_id)
);
CREATE INDEX idx_campaign_offers_offer ON campaign_offers (offer_id);

CREATE TABLE carts (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_carts_user UNIQUE (user_id)
);

CREATE TABLE cart_items (
    id UUID PRIMARY KEY,
    cart_id UUID NOT NULL REFERENCES carts (id) ON DELETE CASCADE,
    offer_id UUID NOT NULL REFERENCES offers (id),
    quantity INTEGER NOT NULL CHECK (quantity BETWEEN 1 AND 10),
    unit_price_at_add NUMERIC(12, 2) NOT NULL,
    recommendation_request_id VARCHAR(64),
    added_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_cart_items UNIQUE (cart_id, offer_id)
);

CREATE SEQUENCE order_number_seq START WITH 1000 INCREMENT BY 1;

CREATE TABLE orders (
    id UUID PRIMARY KEY,
    order_number VARCHAR(20) NOT NULL,
    user_id UUID NOT NULL REFERENCES users (id),
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING_PAYMENT', 'FULFILLED', 'COMPLETED', 'CANCELLED', 'EXPIRED', 'PARTIALLY_REFUNDED', 'REFUNDED')),
    currency VARCHAR(3) NOT NULL DEFAULT 'AZN' CHECK (currency = 'AZN'),
    subtotal_amount NUMERIC(12, 2) NOT NULL CHECK (subtotal_amount >= 0),
    points_redeemed BIGINT NOT NULL DEFAULT 0 CHECK (points_redeemed >= 0),
    points_discount_amount NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (points_discount_amount >= 0),
    total_amount NUMERIC(12, 2) NOT NULL CHECK (total_amount >= 0),
    checkout_idempotency_key VARCHAR(80) NOT NULL,
    checkout_fingerprint VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    fulfilled_at TIMESTAMP WITH TIME ZONE,
    completed_at TIMESTAMP WITH TIME ZONE,
    cancelled_at TIMESTAMP WITH TIME ZONE,
    cancel_reason VARCHAR(40),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_orders_number UNIQUE (order_number),
    CONSTRAINT uq_orders_idempotency UNIQUE (user_id, checkout_idempotency_key)
);
CREATE INDEX idx_orders_user_created ON orders (user_id, created_at DESC);
CREATE INDEX idx_orders_status_expires ON orders (status, expires_at);

CREATE TABLE order_items (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    offer_id UUID NOT NULL REFERENCES offers (id),
    offer_type VARCHAR(10) NOT NULL CHECK (offer_type IN ('SINGLE', 'BUNDLE')),
    category_id UUID NOT NULL REFERENCES categories (id),
    title_snapshot JSONB NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity BETWEEN 1 AND 10),
    unit_price NUMERIC(12, 2) NOT NULL,
    line_subtotal NUMERIC(12, 2) NOT NULL,
    points_discount_allocated NUMERIC(12, 2) NOT NULL DEFAULT 0,
    cash_paid NUMERIC(12, 2) NOT NULL,
    partner_cost_total NUMERIC(12, 2) NOT NULL,
    payment_fee_allocated NUMERIC(12, 2) NOT NULL DEFAULT 0,
    expected_loyalty_cost NUMERIC(12, 2) NOT NULL DEFAULT 0,
    contribution_margin NUMERIC(12, 2) NOT NULL DEFAULT 0,
    points_earned BIGINT NOT NULL DEFAULT 0,
    refunded_quantity INTEGER NOT NULL DEFAULT 0 CHECK (refunded_quantity >= 0),
    recommendation_request_id VARCHAR(64),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_order_items_order ON order_items (order_id);
CREATE INDEX idx_order_items_offer ON order_items (offer_id);

CREATE TABLE order_item_components (
    id UUID PRIMARY KEY,
    order_item_id UUID NOT NULL REFERENCES order_items (id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES partner_products (id),
    partner_id UUID NOT NULL REFERENCES partners (id),
    quantity INTEGER NOT NULL CHECK (quantity >= 1),
    allocated_price NUMERIC(12, 2) NOT NULL,
    partner_cost NUMERIC(12, 2) NOT NULL
);
CREATE INDEX idx_order_item_components_item ON order_item_components (order_item_id);
CREATE INDEX idx_order_item_components_partner ON order_item_components (partner_id);

CREATE TABLE payments (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    provider VARCHAR(20) NOT NULL,
    provider_reference VARCHAR(80) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING', 'CAPTURED', 'FAILED', 'PARTIALLY_REFUNDED', 'REFUNDED')),
    amount NUMERIC(12, 2) NOT NULL CHECK (amount >= 0),
    currency VARCHAR(3) NOT NULL DEFAULT 'AZN' CHECK (currency = 'AZN'),
    refunded_amount NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (refunded_amount >= 0),
    captured_at TIMESTAMP WITH TIME ZONE,
    failed_at TIMESTAMP WITH TIME ZONE,
    failure_reason VARCHAR(80),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_payments_order UNIQUE (order_id),
    CONSTRAINT ck_payments_refund CHECK (refunded_amount <= amount),
    CONSTRAINT payments_provider_check CHECK (provider IN ('SANDBOX', 'STRIPE'))
);

CREATE TABLE refunds (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    payment_id UUID NOT NULL REFERENCES payments (id),
    amount NUMERIC(12, 2) NOT NULL CHECK (amount >= 0),
    reason VARCHAR(200) NOT NULL,
    actor_user_id UUID NOT NULL,
    status VARCHAR(10) NOT NULL CHECK (status IN ('SUCCEEDED', 'FAILED')),
    provider_reference VARCHAR(80),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_refunds_order ON refunds (order_id);

CREATE TABLE redemptions (
    id UUID PRIMARY KEY,
    order_item_id UUID NOT NULL REFERENCES order_items (id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES partner_products (id),
    code VARCHAR(12) NOT NULL,
    status VARCHAR(10) NOT NULL CHECK (status IN ('ISSUED', 'REDEEMED', 'EXPIRED', 'VOIDED')),
    valid_from TIMESTAMP WITH TIME ZONE NOT NULL,
    valid_until TIMESTAMP WITH TIME ZONE NOT NULL,
    redeemed_at TIMESTAMP WITH TIME ZONE,
    voided_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_redemptions_code UNIQUE (code)
);
CREATE INDEX idx_redemptions_item ON redemptions (order_item_id);
CREATE INDEX idx_redemptions_status_valid ON redemptions (status, valid_until);

CREATE TABLE favorites (
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    offer_id UUID NOT NULL REFERENCES offers (id) ON DELETE CASCADE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (user_id, offer_id)
);

CREATE TABLE membership_plans (
    code VARCHAR(10) PRIMARY KEY CHECK (code IN ('FREE', 'PLUS')),
    name JSONB NOT NULL CHECK (nullif(name ->> 'az', '') IS NOT NULL AND nullif(name ->> 'en', '') IS NOT NULL),
    description JSONB NOT NULL CHECK (nullif(description ->> 'az', '') IS NOT NULL AND nullif(description ->> 'en', '') IS NOT NULL),
    features JSONB NOT NULL DEFAULT '[]'::jsonb,
    price NUMERIC(12, 2),
    billing_period VARCHAR(10),
    purchasable BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE memberships (
    user_id UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    plan_code VARCHAR(10) NOT NULL REFERENCES membership_plans (code),
    source VARCHAR(20) NOT NULL CHECK (source IN ('DEFAULT', 'EARNED', 'GIFT', 'SUBSCRIPTION')),
    starts_at TIMESTAMP WITH TIME ZONE NOT NULL,
    ends_at TIMESTAMP WITH TIME ZONE,
    granted_by UUID,
    reason VARCHAR(200),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_memberships_plan_end ON memberships (plan_code, ends_at);

CREATE TABLE membership_purchases (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    plan_code VARCHAR(10) NOT NULL REFERENCES membership_plans (code),
    amount NUMERIC(12, 2) NOT NULL CHECK (amount >= 0),
    currency VARCHAR(3) NOT NULL,
    period_starts_at TIMESTAMP WITH TIME ZONE NOT NULL,
    period_ends_at TIMESTAMP WITH TIME ZONE NOT NULL,
    payment_provider VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    provider_reference VARCHAR(80)
);
CREATE INDEX idx_membership_purchases_user ON membership_purchases (user_id, created_at);
CREATE UNIQUE INDEX uq_membership_purchases_provider_reference ON membership_purchases (provider_reference);

CREATE TABLE loyalty_tiers (
    code VARCHAR(10) PRIMARY KEY,
    name JSONB NOT NULL CHECK (nullif(name ->> 'az', '') IS NOT NULL AND nullif(name ->> 'en', '') IS NOT NULL),
    threshold_points BIGINT NOT NULL CHECK (threshold_points >= 0),
    earn_multiplier NUMERIC(4, 2) NOT NULL CHECK (earn_multiplier >= 1),
    benefits JSONB NOT NULL CHECK (nullif(benefits ->> 'az', '') IS NOT NULL AND nullif(benefits ->> 'en', '') IS NOT NULL),
    sort_order INTEGER NOT NULL,
    CONSTRAINT uq_loyalty_tiers_threshold UNIQUE (threshold_points)
);

CREATE TABLE loyalty_accounts (
    user_id UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    available_points BIGINT NOT NULL DEFAULT 0,
    lifetime_earned_points BIGINT NOT NULL DEFAULT 0,
    lifetime_redeemed_points BIGINT NOT NULL DEFAULT 0,
    tier_qualifying_points BIGINT NOT NULL DEFAULT 0,
    tier_code VARCHAR(10) NOT NULL REFERENCES loyalty_tiers (code),
    flagged_for_review BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE loyalty_ledger_entries (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    entry_type VARCHAR(20) NOT NULL CHECK (entry_type IN ('EARN_PURCHASE', 'EARN_TASK', 'REDEEM', 'REVERSAL', 'ADJUSTMENT')),
    points BIGINT NOT NULL CHECK (points <> 0),
    idempotency_key VARCHAR(160) NOT NULL,
    source_type VARCHAR(20) NOT NULL CHECK (source_type IN ('ORDER_ITEM', 'ORDER', 'TASK', 'SYSTEM')),
    source_id UUID,
    reverses_entry_id UUID REFERENCES loyalty_ledger_entries (id),
    description_key VARCHAR(80) NOT NULL,
    description_params JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_ledger_idempotency UNIQUE (idempotency_key),
    CONSTRAINT ck_ledger_sign CHECK (
        (entry_type IN ('EARN_PURCHASE', 'EARN_TASK') AND points > 0)
        OR (entry_type = 'REDEEM' AND points < 0)
        OR entry_type IN ('REVERSAL', 'ADJUSTMENT'))
);
CREATE INDEX idx_ledger_user_created ON loyalty_ledger_entries (user_id, created_at DESC);

CREATE TABLE loyalty_tasks (
    id UUID PRIMARY KEY,
    code VARCHAR(60) NOT NULL,
    task_type VARCHAR(30) NOT NULL CHECK (task_type IN ('DISTINCT_PARTNERS', 'BUNDLE_PURCHASE', 'EVENT_ATTENDANCE', 'NEW_CATEGORY', 'REFERRAL')),
    title JSONB NOT NULL CHECK (nullif(title ->> 'az', '') IS NOT NULL AND nullif(title ->> 'en', '') IS NOT NULL),
    description JSONB NOT NULL CHECK (nullif(description ->> 'az', '') IS NOT NULL AND nullif(description ->> 'en', '') IS NOT NULL),
    terms JSONB NOT NULL CHECK (nullif(terms ->> 'az', '') IS NOT NULL AND nullif(terms ->> 'en', '') IS NOT NULL),
    target_value INTEGER NOT NULL CHECK (target_value >= 1),
    reward_points BIGINT NOT NULL CHECK (reward_points > 0),
    period_type VARCHAR(20) NOT NULL CHECK (period_type IN ('ONE_TIME', 'CALENDAR_MONTH')),
    starts_at TIMESTAMP WITH TIME ZONE NOT NULL,
    ends_at TIMESTAMP WITH TIME ZONE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    min_order_amount NUMERIC(12, 2) NOT NULL DEFAULT 5.00,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_loyalty_tasks_code UNIQUE (code)
);

CREATE TABLE task_progress (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    task_id UUID NOT NULL REFERENCES loyalty_tasks (id) ON DELETE CASCADE,
    period_key VARCHAR(10) NOT NULL,
    progress_value INTEGER NOT NULL DEFAULT 0,
    target_value INTEGER NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('IN_PROGRESS', 'COMPLETED')),
    completed_at TIMESTAMP WITH TIME ZONE,
    awarded BOOLEAN NOT NULL DEFAULT FALSE,
    award_seq INTEGER NOT NULL DEFAULT 0,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_task_progress UNIQUE (user_id, task_id, period_key)
);

CREATE TABLE referrals (
    id UUID PRIMARY KEY,
    referrer_user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    referee_user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    code_used VARCHAR(12) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING', 'QUALIFIED', 'REJECTED', 'REVERSED')),
    qualifying_order_id UUID,
    qualified_at TIMESTAMP WITH TIME ZONE,
    note VARCHAR(200),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_referrals_referee UNIQUE (referee_user_id),
    CONSTRAINT ck_referrals_not_self CHECK (referrer_user_id <> referee_user_id)
);
CREATE INDEX idx_referrals_referrer ON referrals (referrer_user_id, status);

CREATE TABLE interaction_events (
    id UUID PRIMARY KEY,
    user_id UUID REFERENCES users (id) ON DELETE CASCADE,
    event_type VARCHAR(30) NOT NULL CHECK (event_type IN ('DETAIL_VIEW', 'SEARCH', 'CATEGORY_VIEW', 'CART_ADD', 'FAVORITE_ADD', 'FAVORITE_REMOVE', 'PURCHASE', 'RECOMMENDATION_CLICK')),
    offer_id UUID REFERENCES offers (id) ON DELETE CASCADE,
    category_id UUID REFERENCES categories (id) ON DELETE CASCADE,
    query_text VARCHAR(100),
    recommendation_request_id VARCHAR(64),
    placement VARCHAR(20),
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_interactions_user_time ON interaction_events (user_id, occurred_at DESC);
CREATE INDEX idx_interactions_offer_type ON interaction_events (offer_id, event_type, occurred_at);
CREATE INDEX idx_interactions_request ON interaction_events (recommendation_request_id);

CREATE TABLE user_interest_profiles (
    user_id UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    category_affinity JSONB NOT NULL DEFAULT '{}'::jsonb,
    partner_affinity JSONB NOT NULL DEFAULT '{}'::jsonb,
    purchased_category_ids JSONB NOT NULL DEFAULT '[]'::jsonb,
    price_band_low NUMERIC(12, 2),
    price_band_high NUMERIC(12, 2),
    price_sensitivity NUMERIC(5, 2) NOT NULL DEFAULT 0,
    signals_count INTEGER NOT NULL DEFAULT 0,
    computed_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE recommendation_impressions (
    id UUID PRIMARY KEY,
    request_id VARCHAR(64) NOT NULL,
    user_id UUID REFERENCES users (id) ON DELETE CASCADE,
    placement VARCHAR(20) NOT NULL,
    algorithm_version VARCHAR(20) NOT NULL,
    variant VARCHAR(30) NOT NULL,
    offer_id UUID NOT NULL REFERENCES offers (id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    score NUMERIC(6, 2) NOT NULL,
    components JSONB NOT NULL DEFAULT '{}'::jsonb,
    reason_code VARCHAR(40),
    served_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_impressions_user_offer ON recommendation_impressions (user_id, offer_id, served_at);
CREATE INDEX idx_impressions_request ON recommendation_impressions (request_id);
--rollback SELECT 1;

--changeset naxish:001-03
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:1 SELECT count(*) FROM pg_extension WHERE extname = 'pg_trgm'
--precondition-sql-check expectedResult:0 SELECT count(*) FROM pg_indexes WHERE schemaname = current_schema() AND indexname = 'idx_offers_search_key_trgm'
CREATE INDEX idx_offers_search_key_trgm ON offers USING gin (search_key gin_trgm_ops);
--rollback DROP INDEX IF EXISTS idx_offers_search_key_trgm;
