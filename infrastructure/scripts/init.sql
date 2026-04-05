-- Kadapa Property Platform — Database Init
-- PostgreSQL 16

-- Enable PostGIS if available (optional but recommended)
-- CREATE EXTENSION IF NOT EXISTS postgis;

-- ─── Users ───────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS users (
    id              VARCHAR(36) PRIMARY KEY,
    mobile          VARCHAR(15) UNIQUE NOT NULL,
    name            VARCHAR(100),
    email           VARCHAR(100),
    profile_photo_url TEXT,
    role            VARCHAR(20) NOT NULL DEFAULT 'BUYER',
    kyc_status      VARCHAR(20) DEFAULT 'PENDING',
    aadhaar_masked  VARCHAR(20),
    aadhaar_verified BOOLEAN DEFAULT FALSE,
    preferred_language VARCHAR(10) DEFAULT 'ENGLISH',
    active          BOOLEAN DEFAULT TRUE,
    fcm_token       TEXT,
    created_at      TIMESTAMP DEFAULT NOW(),
    updated_at      TIMESTAMP DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_users_mobile ON users(mobile);
CREATE INDEX IF NOT EXISTS idx_users_role ON users(role);

-- ─── Properties ──────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS properties (
    id                   VARCHAR(36) PRIMARY KEY,
    title                VARCHAR(255) NOT NULL,
    description          TEXT,
    type                 VARCHAR(20) NOT NULL,
    price                DECIMAL(15,2) NOT NULL,
    area_sqyd            DECIMAL(10,2),
    price_per_sqyd       DECIMAL(10,2),
    latitude             DOUBLE PRECISION NOT NULL,
    longitude            DOUBLE PRECISION NOT NULL,
    address              TEXT,
    landmark             VARCHAR(200),
    area                 VARCHAR(100),
    mandal               VARCHAR(100),
    district             VARCHAR(100) DEFAULT 'YSR Kadapa',
    pincode              VARCHAR(10),
    agent_id             VARCHAR(36) NOT NULL,
    seller_id            VARCHAR(36),
    status               VARCHAR(30) DEFAULT 'PENDING_REVIEW',
    verified             BOOLEAN DEFAULT FALSE,
    featured             BOOLEAN DEFAULT FALSE,
    featured_until       TIMESTAMP,
    rera_number          VARCHAR(50),
    dharani_patta_number VARCHAR(50),
    amenities            TEXT,
    media_urls           TEXT,
    thumbnail_url        TEXT,
    bedrooms             INT DEFAULT 0,
    bathrooms            INT DEFAULT 0,
    is_furnished         BOOLEAN DEFAULT FALSE,
    facing_direction     VARCHAR(20),
    views_count          INT DEFAULT 0,
    enquiries_count      INT DEFAULT 0,
    wishlist_count       INT DEFAULT 0,
    created_at           TIMESTAMP DEFAULT NOW(),
    updated_at           TIMESTAMP DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_properties_status ON properties(status);
CREATE INDEX IF NOT EXISTS idx_properties_mandal ON properties(mandal);
CREATE INDEX IF NOT EXISTS idx_properties_type ON properties(type);
CREATE INDEX IF NOT EXISTS idx_properties_price ON properties(price);
CREATE INDEX IF NOT EXISTS idx_properties_agent ON properties(agent_id);
CREATE INDEX IF NOT EXISTS idx_properties_latlong ON properties(latitude, longitude);
CREATE INDEX IF NOT EXISTS idx_properties_featured ON properties(featured, created_at DESC);

-- ─── Enquiries ───────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS enquiry (
    id            VARCHAR(36) PRIMARY KEY,
    property_id   VARCHAR(36) NOT NULL,
    buyer_id      VARCHAR(36) NOT NULL,
    agent_id      VARCHAR(36) NOT NULL,
    status        VARCHAR(30) DEFAULT 'NEW',
    message       TEXT,
    buyer_name    VARCHAR(100),
    buyer_mobile  VARCHAR(15),
    created_at    TIMESTAMP DEFAULT NOW(),
    updated_at    TIMESTAMP DEFAULT NOW(),
    UNIQUE(property_id, buyer_id)  -- prevent duplicate enquiries
);

CREATE INDEX IF NOT EXISTS idx_enquiry_agent ON enquiry(agent_id);
CREATE INDEX IF NOT EXISTS idx_enquiry_buyer ON enquiry(buyer_id);
CREATE INDEX IF NOT EXISTS idx_enquiry_property ON enquiry(property_id);
CREATE INDEX IF NOT EXISTS idx_enquiry_status ON enquiry(status);

-- ─── Site Visits ─────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS site_visit (
    id            VARCHAR(36) PRIMARY KEY,
    enquiry_id    VARCHAR(36) NOT NULL,
    property_id   VARCHAR(36) NOT NULL,
    buyer_id      VARCHAR(36) NOT NULL,
    agent_id      VARCHAR(36) NOT NULL,
    scheduled_at  TIMESTAMP NOT NULL,
    status        VARCHAR(20) DEFAULT 'SCHEDULED',
    notes         TEXT,
    created_at    TIMESTAMP DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_visit_agent ON site_visit(agent_id, scheduled_at);

-- ─── Wishlists ────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS wishlist (
    id          VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::varchar,
    user_id     VARCHAR(36) NOT NULL,
    property_id VARCHAR(36) NOT NULL,
    created_at  TIMESTAMP DEFAULT NOW(),
    UNIQUE(user_id, property_id)
);

CREATE INDEX IF NOT EXISTS idx_wishlist_user ON wishlist(user_id);

-- ─── Saved Search Alerts ─────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS saved_search (
    id           VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::varchar,
    buyer_id     VARCHAR(36) NOT NULL,
    name         VARCHAR(100),
    filters      JSONB NOT NULL,
    notify_sms   BOOLEAN DEFAULT TRUE,
    notify_push  BOOLEAN DEFAULT TRUE,
    active       BOOLEAN DEFAULT TRUE,
    created_at   TIMESTAMP DEFAULT NOW()
);

-- ─── Price History ────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS price_history (
    id          VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::varchar,
    property_id VARCHAR(36) NOT NULL,
    old_price   DECIMAL(15,2),
    new_price   DECIMAL(15,2) NOT NULL,
    changed_by  VARCHAR(36),
    reason      VARCHAR(200),
    changed_at  TIMESTAMP DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_price_history_property ON price_history(property_id, changed_at);

-- ─── Notification Log ─────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS notification_log (
    id             VARCHAR(36) PRIMARY KEY,
    user_id        VARCHAR(36),
    mobile         VARCHAR(15),
    type           VARCHAR(20),
    title          VARCHAR(200),
    message        TEXT,
    reference_id   VARCHAR(36),
    reference_type VARCHAR(30),
    status         VARCHAR(20) DEFAULT 'PENDING',
    error_message  TEXT,
    retry_count    INT DEFAULT 0,
    sent_at        TIMESTAMP DEFAULT NOW()
);

-- ─── Reviews ─────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS review (
    id           VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::varchar,
    reviewer_id  VARCHAR(36) NOT NULL,
    target_type  VARCHAR(20) NOT NULL,
    target_id    VARCHAR(36) NOT NULL,
    rating       INT NOT NULL CHECK (rating >= 1 AND rating <= 5),
    comment      TEXT,
    created_at   TIMESTAMP DEFAULT NOW(),
    UNIQUE(reviewer_id, target_type, target_id)
);

-- ─── Payments ────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS payment (
    id              VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::varchar,
    user_id         VARCHAR(36) NOT NULL,
    property_id     VARCHAR(36),
    type            VARCHAR(30) NOT NULL,
    amount          DECIMAL(10,2) NOT NULL,
    razorpay_order  VARCHAR(100),
    razorpay_payment VARCHAR(100),
    status          VARCHAR(20) DEFAULT 'PENDING',
    valid_until     TIMESTAMP,
    created_at      TIMESTAMP DEFAULT NOW()
);

-- ─── Audit Log (immutable) ───────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS audit_log (
    id          BIGSERIAL PRIMARY KEY,
    entity_type VARCHAR(50) NOT NULL,
    entity_id   VARCHAR(36) NOT NULL,
    action      VARCHAR(50) NOT NULL,
    actor_id    VARCHAR(36),
    old_value   JSONB,
    new_value   JSONB,
    ip_address  VARCHAR(50),
    ts          TIMESTAMP DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_audit_entity ON audit_log(entity_type, entity_id);
CREATE INDEX IF NOT EXISTS idx_audit_ts ON audit_log(ts DESC);

-- ─── Area Price Index ────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS area_price_index (
    id            SERIAL PRIMARY KEY,
    mandal        VARCHAR(100) NOT NULL,
    area          VARCHAR(100),
    property_type VARCHAR(20),
    avg_price_sqyd DECIMAL(10,2),
    sample_count  INT,
    computed_at   TIMESTAMP DEFAULT NOW(),
    UNIQUE(mandal, area, property_type)
);

-- Insert seed data for Kadapa mandals
INSERT INTO area_price_index (mandal, area, property_type, avg_price_sqyd, sample_count)
VALUES
  ('Kadapa', 'Gandhinagar', 'PLOT', 3500.00, 1),
  ('Kadapa', 'Srinivasa Nagar', 'PLOT', 4200.00, 1),
  ('Kadapa', 'Rajupalem', 'PLOT', 2800.00, 1),
  ('Proddutur', 'Main Road', 'PLOT', 2200.00, 1),
  ('Jammalamadugu', 'Bus Stand Area', 'PLOT', 1800.00, 1)
ON CONFLICT DO NOTHING;

-- Ensure bootstrap schema stays aligned with the JPA entities used by the services
ALTER TABLE IF EXISTS enquiry ADD COLUMN IF NOT EXISTS property_title VARCHAR(255);
ALTER TABLE IF EXISTS enquiry ADD COLUMN IF NOT EXISTS property_address TEXT;
ALTER TABLE IF EXISTS enquiry ADD COLUMN IF NOT EXISTS source_page VARCHAR(50);
ALTER TABLE IF EXISTS enquiry ADD COLUMN IF NOT EXISTS intent_type VARCHAR(50);
ALTER TABLE IF EXISTS enquiry ADD COLUMN IF NOT EXISTS agent_notes TEXT;
ALTER TABLE IF EXISTS enquiry ADD COLUMN IF NOT EXISTS follow_up_count INT DEFAULT 0;
ALTER TABLE IF EXISTS enquiry ADD COLUMN IF NOT EXISTS last_follow_up_at TIMESTAMP;
ALTER TABLE IF EXISTS enquiry ADD COLUMN IF NOT EXISTS closed_at TIMESTAMP;
ALTER TABLE IF EXISTS enquiry ADD COLUMN IF NOT EXISTS close_reason VARCHAR(255);

ALTER TABLE IF EXISTS site_visit ADD COLUMN IF NOT EXISTS buyer_name VARCHAR(100);
ALTER TABLE IF EXISTS site_visit ADD COLUMN IF NOT EXISTS buyer_mobile VARCHAR(15);
ALTER TABLE IF EXISTS site_visit ADD COLUMN IF NOT EXISTS property_title VARCHAR(255);
ALTER TABLE IF EXISTS site_visit ADD COLUMN IF NOT EXISTS property_address TEXT;
ALTER TABLE IF EXISTS site_visit ADD COLUMN IF NOT EXISTS agent_name VARCHAR(100);
ALTER TABLE IF EXISTS site_visit ADD COLUMN IF NOT EXISTS agent_mobile VARCHAR(15);
ALTER TABLE IF EXISTS site_visit ADD COLUMN IF NOT EXISTS duration_minutes INT DEFAULT 30;
ALTER TABLE IF EXISTS site_visit ADD COLUMN IF NOT EXISTS agent_notes TEXT;
ALTER TABLE IF EXISTS site_visit ADD COLUMN IF NOT EXISTS buyer_feedback TEXT;
ALTER TABLE IF EXISTS site_visit ADD COLUMN IF NOT EXISTS buyer_rating INT;
ALTER TABLE IF EXISTS site_visit ADD COLUMN IF NOT EXISTS cancellation_reason TEXT;
ALTER TABLE IF EXISTS site_visit ADD COLUMN IF NOT EXISTS reminder_sent1h BOOLEAN DEFAULT FALSE;
ALTER TABLE IF EXISTS site_visit ADD COLUMN IF NOT EXISTS reminder_sent24h BOOLEAN DEFAULT FALSE;
ALTER TABLE IF EXISTS site_visit ADD COLUMN IF NOT EXISTS completed_at TIMESTAMP;

ALTER TABLE IF EXISTS wishlist ADD COLUMN IF NOT EXISTS property_title VARCHAR(255);
ALTER TABLE IF EXISTS wishlist ADD COLUMN IF NOT EXISTS thumbnail_url TEXT;
ALTER TABLE IF EXISTS wishlist ADD COLUMN IF NOT EXISTS mandal VARCHAR(100);
ALTER TABLE IF EXISTS wishlist ADD COLUMN IF NOT EXISTS price_at_save DECIMAL(15,2);
ALTER TABLE IF EXISTS wishlist ADD COLUMN IF NOT EXISTS saved_at TIMESTAMP DEFAULT NOW();

ALTER TABLE IF EXISTS saved_search ADD COLUMN IF NOT EXISTS buyer_mobile VARCHAR(15);
ALTER TABLE IF EXISTS saved_search ADD COLUMN IF NOT EXISTS buyer_fcm_token TEXT;
ALTER TABLE IF EXISTS saved_search ADD COLUMN IF NOT EXISTS filters_json TEXT;
ALTER TABLE IF EXISTS saved_search ADD COLUMN IF NOT EXISTS alerts_sent_count INT DEFAULT 0;
ALTER TABLE IF EXISTS saved_search ADD COLUMN IF NOT EXISTS last_alert_at TIMESTAMP;
