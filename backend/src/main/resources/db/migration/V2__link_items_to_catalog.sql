-- Items can now point at a product found through the catalog search. Items without a source stay "manual".
ALTER TABLE items
    ADD COLUMN source          VARCHAR(50),
    ADD COLUMN product_id      VARCHAR(200),
    ADD COLUMN store_name      VARCHAR(100),
    ADD COLUMN image_url       VARCHAR(2000),
    ADD COLUMN last_checked_at TIMESTAMPTZ,
    ADD CONSTRAINT chk_catalog_link CHECK ((source IS NULL) = (product_id IS NULL));

-- The price checker scans linked items.
CREATE INDEX idx_items_source ON items (source) WHERE source IS NOT NULL;
