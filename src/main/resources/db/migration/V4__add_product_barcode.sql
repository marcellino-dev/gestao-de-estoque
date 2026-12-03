ALTER TABLE products
    ADD COLUMN codigo_barras VARCHAR(14);

CREATE UNIQUE INDEX uq_products_codigo_barras
    ON products (codigo_barras)
    WHERE codigo_barras IS NOT NULL;
