CREATE TABLE items (
    id             BIGSERIAL PRIMARY KEY,
    name           VARCHAR(200)  NOT NULL,
    url            VARCHAR(2000),
    min_price      NUMERIC(12, 2),
    max_price      NUMERIC(12, 2),
    current_price  NUMERIC(12, 2),
    stock_status   VARCHAR(20)   NOT NULL DEFAULT 'UNKNOWN',
    restock_watch  BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMPTZ   NOT NULL,
    updated_at     TIMESTAMPTZ   NOT NULL,
    CONSTRAINT chk_price_range CHECK (min_price IS NULL OR max_price IS NULL OR min_price <= max_price)
);

CREATE INDEX idx_items_stock_status ON items (stock_status);
CREATE INDEX idx_items_restock_watch ON items (restock_watch) WHERE restock_watch;
