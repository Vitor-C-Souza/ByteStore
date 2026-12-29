ALTER TABLE products
    ADD COLUMN stock_quantity INTEGER NOT NULL DEFAULT 0;

ALTER TABLE products
    ADD CONSTRAINT ck_products_stock_quantity_non_negative
    CHECK (stock_quantity >= 0);