CREATE TABLE suppliers (
    id UUID PRIMARY KEY,
    name VARCHAR(160) NOT NULL
);

CREATE TABLE warehouses (
    id UUID PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    location VARCHAR(300) NOT NULL
);

CREATE TABLE products (
    id UUID PRIMARY KEY,
    sku VARCHAR(80) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    category VARCHAR(120) NOT NULL,
    unit VARCHAR(32) NOT NULL CHECK (
        unit IN ('UNIT', 'BOX', 'PACKAGE', 'KILOGRAM', 'GRAM', 'LITER', 'MILLILITER', 'METER', 'CENTIMETER')
    ),
    minimum_stock NUMERIC(19, 6) NOT NULL CHECK (minimum_stock >= 0),
    active BOOLEAN NOT NULL
);

CREATE TABLE stock_balances (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES products (id),
    warehouse_id UUID NOT NULL REFERENCES warehouses (id),
    quantity NUMERIC(19, 6) NOT NULL CHECK (quantity >= 0),
    average_unit_cost NUMERIC(19, 2) NOT NULL CHECK (average_unit_cost >= 0),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_stock_balance_product_warehouse UNIQUE (product_id, warehouse_id)
);

CREATE TABLE stock_movements (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES products (id),
    source_warehouse_id UUID NOT NULL REFERENCES warehouses (id),
    destination_warehouse_id UUID REFERENCES warehouses (id),
    type VARCHAR(24) NOT NULL CHECK (type IN ('ENTRY', 'EXIT', 'ADJUSTMENT', 'TRANSFER')),
    quantity NUMERIC(19, 6) NOT NULL CHECK (quantity > 0),
    occurred_at TIMESTAMPTZ NOT NULL,
    responsible VARCHAR(160) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    unit_cost NUMERIC(19, 2) CHECK (unit_cost >= 0),
    adjustment_direction VARCHAR(16) CHECK (adjustment_direction IN ('INCREASE', 'DECREASE')),
    CONSTRAINT ck_stock_movement_shape CHECK (
        (type = 'ENTRY'
            AND destination_warehouse_id IS NULL
            AND unit_cost IS NOT NULL
            AND adjustment_direction IS NULL)
        OR (type = 'EXIT'
            AND destination_warehouse_id IS NULL
            AND unit_cost IS NULL
            AND adjustment_direction IS NULL)
        OR (type = 'ADJUSTMENT'
            AND destination_warehouse_id IS NULL
            AND adjustment_direction IS NOT NULL
            AND ((adjustment_direction = 'INCREASE' AND unit_cost IS NOT NULL)
                OR (adjustment_direction = 'DECREASE' AND unit_cost IS NULL)))
        OR (type = 'TRANSFER'
            AND destination_warehouse_id IS NOT NULL
            AND destination_warehouse_id <> source_warehouse_id
            AND unit_cost IS NOT NULL
            AND adjustment_direction IS NULL)
    )
);

CREATE INDEX ix_stock_movements_product_occurred
    ON stock_movements (product_id, occurred_at DESC);
CREATE INDEX ix_stock_movements_source_warehouse_occurred
    ON stock_movements (source_warehouse_id, occurred_at DESC);
CREATE INDEX ix_stock_movements_destination_warehouse_occurred
    ON stock_movements (destination_warehouse_id, occurred_at DESC);
CREATE INDEX ix_stock_movements_type_occurred
    ON stock_movements (type, occurred_at DESC);
