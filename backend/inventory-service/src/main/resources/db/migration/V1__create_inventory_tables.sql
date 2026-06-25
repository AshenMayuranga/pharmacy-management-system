CREATE TABLE inventory_items (
    id                BIGSERIAL    PRIMARY KEY,
    medicine_id       BIGINT       NOT NULL,
    batch_number      VARCHAR(50)  NOT NULL UNIQUE,
    quantity_in_stock INTEGER      NOT NULL DEFAULT 0,
    reorder_level     INTEGER      NOT NULL DEFAULT 10,
    expiry_date       DATE         NOT NULL,
    manufacture_date  DATE         NOT NULL,
    supplier_id       BIGINT,
    last_updated      TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE inventory_transactions (
    id                  BIGSERIAL   PRIMARY KEY,
    inventory_item_id   BIGINT      NOT NULL REFERENCES inventory_items(id),
    medicine_id         BIGINT      NOT NULL,
    type                VARCHAR(20) NOT NULL,
    quantity            INTEGER     NOT NULL,
    reason              TEXT,
    reference_id        BIGINT,
    created_at          TIMESTAMP   NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_inventory_medicine_id   ON inventory_items(medicine_id);
CREATE INDEX idx_inventory_expiry_date   ON inventory_items(expiry_date);
CREATE INDEX idx_inventory_batch_number  ON inventory_items(batch_number);
CREATE INDEX idx_transactions_medicine   ON inventory_transactions(medicine_id);
CREATE INDEX idx_transactions_item       ON inventory_transactions(inventory_item_id);
