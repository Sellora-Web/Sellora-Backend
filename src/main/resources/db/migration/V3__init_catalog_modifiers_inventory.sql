-- V3: Catalog categories, products, modifiers (Size/Topping/Sugar/Ice) and inventory logs

CREATE TABLE categories (
    id           VARCHAR(64)  PRIMARY KEY,
    store_id     VARCHAR(64)  NOT NULL REFERENCES stores (id) ON DELETE CASCADE,
    name         VARCHAR(100) NOT NULL,
    description  VARCHAR(500),
    sort_order   INTEGER      NOT NULL DEFAULT 0 CHECK (sort_order >= 0),
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_categories_store_sort ON categories (store_id, sort_order);

CREATE TABLE products (
    id                     VARCHAR(64)  PRIMARY KEY,
    store_id               VARCHAR(64)  NOT NULL REFERENCES stores (id) ON DELETE CASCADE,
    category_id            VARCHAR(64)  NOT NULL REFERENCES categories (id),
    name                   VARCHAR(150) NOT NULL,
    published_description  TEXT,
    image_url              TEXT,
    price_minor            BIGINT       NOT NULL CHECK (price_minor >= 0),
    currency               CHAR(3)      NOT NULL DEFAULT 'VND' CHECK (currency ~ '^[A-Z]{3}$'),
    stock_quantity         INTEGER      NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0),
    reserved_quantity      INTEGER      NOT NULL DEFAULT 0 CHECK (reserved_quantity >= 0),
    low_stock_threshold    INTEGER      NOT NULL DEFAULT 5 CHECK (low_stock_threshold >= 0),
    allow_note             BOOLEAN      NOT NULL DEFAULT TRUE,
    availability           VARCHAR(20)  NOT NULL DEFAULT 'available'
                           CHECK (availability IN ('available', 'out_of_stock', 'hidden', 'archived')),
    sort_order             INTEGER      NOT NULL DEFAULT 0 CHECK (sort_order >= 0),
    created_at             TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CHECK (reserved_quantity <= stock_quantity)
);

CREATE INDEX idx_products_store_cat_avail ON products (store_id, category_id, availability);

CREATE TABLE modifier_groups (
    id              VARCHAR(64) NOT NULL PRIMARY KEY,
    store_id        VARCHAR(64) NOT NULL REFERENCES stores (id) ON DELETE CASCADE,
    name            VARCHAR(80) NOT NULL,
    selection_type  VARCHAR(20) NOT NULL CHECK (selection_type IN ('SINGLE', 'MULTIPLE')),
    min_select      INTEGER     NOT NULL DEFAULT 0 CHECK (min_select >= 0),
    max_select      INTEGER     NOT NULL DEFAULT 1 CHECK (max_select >= 1),
    required        BOOLEAN     NOT NULL DEFAULT FALSE,
    sort_order      INTEGER     NOT NULL DEFAULT 0 CHECK (sort_order >= 0),
    CHECK (max_select >= min_select)
);

CREATE INDEX idx_modifier_groups_store ON modifier_groups (store_id);

CREATE TABLE product_modifier_groups (
    product_id         VARCHAR(64) NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    modifier_group_id  VARCHAR(64) NOT NULL REFERENCES modifier_groups (id) ON DELETE CASCADE,
    sort_order         INTEGER     NOT NULL DEFAULT 0 CHECK (sort_order >= 0),
    PRIMARY KEY (product_id, modifier_group_id)
);

CREATE TABLE modifier_options (
    id                 VARCHAR(64) NOT NULL PRIMARY KEY,
    modifier_group_id  VARCHAR(64) NOT NULL REFERENCES modifier_groups (id) ON DELETE CASCADE,
    name               VARCHAR(80) NOT NULL,
    price_delta_minor  BIGINT      NOT NULL DEFAULT 0 CHECK (price_delta_minor >= 0),
    available          BOOLEAN     NOT NULL DEFAULT TRUE,
    is_default         BOOLEAN     NOT NULL DEFAULT FALSE,
    sort_order         INTEGER     NOT NULL DEFAULT 0 CHECK (sort_order >= 0)
);

CREATE INDEX idx_modifier_options_group ON modifier_options (modifier_group_id, sort_order);

CREATE TABLE inventory_logs (
    id              VARCHAR(64)  PRIMARY KEY,
    product_id      VARCHAR(64)  NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    actor_user_id   VARCHAR(64)  REFERENCES users (id) ON DELETE SET NULL,
    delta_quantity  INTEGER      NOT NULL,
    balance_after   INTEGER      NOT NULL CHECK (balance_after >= 0),
    reason          VARCHAR(32)  NOT NULL
                    CHECK (reason IN ('manual_adjust', 'order_reserve', 'order_release', 'order_commit')),
    reference_id    VARCHAR(64),
    note            VARCHAR(255),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_inventory_logs_product_time ON inventory_logs (product_id, created_at DESC);
CREATE INDEX idx_inventory_logs_reference ON inventory_logs (reference_id) WHERE reference_id IS NOT NULL;
