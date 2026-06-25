CREATE TABLE suppliers (
    id              BIGSERIAL    PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    contact_person  VARCHAR(100),
    email           VARCHAR(100) UNIQUE,
    phone           VARCHAR(20)  NOT NULL UNIQUE,
    address         TEXT,
    license_number  VARCHAR(100),
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE purchase_orders (
    id                       BIGSERIAL     PRIMARY KEY,
    order_number             VARCHAR(30)   NOT NULL UNIQUE,
    supplier_id              BIGINT        NOT NULL REFERENCES suppliers(id),
    status                   VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    total_amount             NUMERIC(12,2) NOT NULL,
    expected_delivery_date   DATE,
    received_date            DATE,
    notes                    TEXT,
    created_at               TIMESTAMP     NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMP     NOT NULL DEFAULT NOW()
);

CREATE TABLE purchase_order_items (
    id                BIGSERIAL     PRIMARY KEY,
    purchase_order_id BIGINT        NOT NULL REFERENCES purchase_orders(id) ON DELETE CASCADE,
    medicine_id       BIGINT        NOT NULL,
    quantity_ordered  INTEGER       NOT NULL,
    quantity_received INTEGER,
    unit_cost         NUMERIC(10,2) NOT NULL,
    line_total        NUMERIC(12,2) NOT NULL
);

CREATE INDEX idx_suppliers_active          ON suppliers(active);
CREATE INDEX idx_po_supplier_id            ON purchase_orders(supplier_id);
CREATE INDEX idx_po_status                 ON purchase_orders(status);
CREATE INDEX idx_po_created_at             ON purchase_orders(created_at);
CREATE INDEX idx_poi_purchase_order_id     ON purchase_order_items(purchase_order_id);
CREATE INDEX idx_poi_medicine_id           ON purchase_order_items(medicine_id);
