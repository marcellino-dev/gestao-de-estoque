ALTER TABLE suppliers
    ADD COLUMN cnpj VARCHAR(14);

CREATE UNIQUE INDEX uq_suppliers_cnpj
    ON suppliers (cnpj)
    WHERE cnpj IS NOT NULL;

ALTER TABLE warehouses
    ADD COLUMN code VARCHAR(64);

UPDATE warehouses
SET code = 'LEGACY-' || REPLACE(id::text, '-', '')
WHERE code IS NULL;

ALTER TABLE warehouses
    ALTER COLUMN code SET NOT NULL;

CREATE UNIQUE INDEX uq_warehouses_code
    ON warehouses (code);

ALTER TABLE stock_movements
    DROP CONSTRAINT ck_stock_movement_shape;

ALTER TABLE stock_movements
    ADD CONSTRAINT ck_stock_movement_shape CHECK (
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
            AND adjustment_direction IS NOT NULL)
        OR (type = 'TRANSFER'
            AND destination_warehouse_id IS NOT NULL
            AND destination_warehouse_id <> source_warehouse_id
            AND unit_cost IS NOT NULL
            AND adjustment_direction IS NULL)
    );
