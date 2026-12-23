-- V2: Stores/branches (B2B model: active/suspended), store memberships, opening hours and media assets

CREATE TABLE stores (
    id                       VARCHAR(64)      PRIMARY KEY,
    name                     VARCHAR(120)     NOT NULL,
    slug                     VARCHAR(150)     NOT NULL UNIQUE,
    description              TEXT,
    public_policy            TEXT,
    logo_url                 TEXT,
    banner_url               TEXT,
    phone                    VARCHAR(20)      NOT NULL,
    address_line             VARCHAR(300)     NOT NULL,
    latitude                 DOUBLE PRECISION NOT NULL CHECK (latitude BETWEEN -90 AND 90),
    longitude                DOUBLE PRECISION NOT NULL CHECK (longitude BETWEEN -180 AND 180),
    max_delivery_radius_km   NUMERIC(5, 2)    NOT NULL CHECK (max_delivery_radius_km >= 0.5 AND max_delivery_radius_km <= 50),
    base_delivery_fee_minor  BIGINT           NOT NULL CHECK (base_delivery_fee_minor >= 0),
    per_km_fee_minor         BIGINT           NOT NULL CHECK (per_km_fee_minor >= 0),
    min_order_amount_minor   BIGINT           NOT NULL CHECK (min_order_amount_minor >= 0),
    currency                 CHAR(3)          NOT NULL DEFAULT 'VND' CHECK (currency ~ '^[A-Z]{3}$'),
    delivery_mode            VARCHAR(20)      NOT NULL DEFAULT 'SELF_DELIVERY'
                             CHECK (delivery_mode IN ('SELF_DELIVERY', 'THIRD_PARTY')),
    timezone                 VARCHAR(64)      NOT NULL DEFAULT 'Asia/Ho_Chi_Minh',
    temporarily_closed       BOOLEAN          NOT NULL DEFAULT FALSE,
    status                   VARCHAR(20)      NOT NULL DEFAULT 'active'
                             CHECK (status IN ('active', 'suspended')),
    status_reason            VARCHAR(500),
    created_at               TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ      NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_stores_status_lat_lng ON stores (status, latitude, longitude);

CREATE TABLE store_members (
    store_id     VARCHAR(64) NOT NULL REFERENCES stores (id) ON DELETE CASCADE,
    user_id      VARCHAR(64) NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    member_role  VARCHAR(20) NOT NULL CHECK (member_role IN ('OWNER', 'MANAGER', 'STAFF')),
    status       VARCHAR(20) NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'inactive')),
    joined_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (store_id, user_id)
);

CREATE INDEX idx_store_members_user_active ON store_members (user_id) WHERE status = 'active';

CREATE TABLE store_opening_hours (
    id           VARCHAR(64) PRIMARY KEY,
    store_id     VARCHAR(64) NOT NULL REFERENCES stores (id) ON DELETE CASCADE,
    day_of_week  SMALLINT    NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    open_time    TIME,
    close_time   TIME,
    is_closed    BOOLEAN     NOT NULL DEFAULT FALSE,
    CHECK (is_closed = TRUE OR (open_time IS NOT NULL AND close_time IS NOT NULL AND open_time < close_time))
);

CREATE INDEX idx_store_opening_hours_store_day ON store_opening_hours (store_id, day_of_week);

CREATE TABLE media_assets (
    id             VARCHAR(64)  PRIMARY KEY,
    owner_user_id  VARCHAR(64)  NOT NULL REFERENCES users (id),
    store_id       VARCHAR(64)  REFERENCES stores (id) ON DELETE SET NULL,
    purpose        VARCHAR(32)  NOT NULL
                   CHECK (purpose IN ('avatar', 'store_logo', 'store_banner', 'product_image')),
    object_key     VARCHAR(500) NOT NULL UNIQUE,
    public_url     TEXT         NOT NULL,
    content_type   VARCHAR(64)  NOT NULL,
    size_bytes     BIGINT       NOT NULL CHECK (size_bytes > 0),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_media_assets_owner ON media_assets (owner_user_id);
CREATE INDEX idx_media_assets_store ON media_assets (store_id) WHERE store_id IS NOT NULL;
