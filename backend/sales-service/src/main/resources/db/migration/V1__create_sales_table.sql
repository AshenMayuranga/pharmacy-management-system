CREATE TABLE sales (
    id               BIGSERIAL     PRIMARY KEY,
    invoice_number   VARCHAR(30)   NOT NULL UNIQUE,
    patient_id       BIGINT,
    prescription_id  BIGINT,
    cashier_id       BIGINT        NOT NULL,
    subtotal         NUMERIC(10,2) NOT NULL,
    discount_percent NUMERIC(5,2)  NOT NULL DEFAULT 0,
    discount_amount  NUMERIC(10,2) NOT NULL DEFAULT 0,
    total_amount     NUMERIC(10,2) NOT NULL,
    payment_method   VARCHAR(20)   NOT NULL,
    status           VARCHAR(20)   NOT NULL DEFAULT 'COMPLETED',
    notes            TEXT,
    created_at       TIMESTAMP     NOT NULL DEFAULT NOW()
);

CREATE TABLE sale_items (
    id          BIGSERIAL     PRIMARY KEY,
    sale_id     BIGINT        NOT NULL REFERENCES sales(id) ON DELETE CASCADE,
    medicine_id BIGINT        NOT NULL,
    quantity    INTEGER       NOT NULL,
    unit_price  NUMERIC(10,2) NOT NULL,
    line_total  NUMERIC(10,2) NOT NULL
);

CREATE INDEX idx_sales_created_at    ON sales(created_at);
CREATE INDEX idx_sales_patient_id    ON sales(patient_id);
CREATE INDEX idx_sales_cashier_id    ON sales(cashier_id);
CREATE INDEX idx_sales_status        ON sales(status);
CREATE INDEX idx_sale_items_sale_id  ON sale_items(sale_id);
CREATE INDEX idx_sale_items_medicine ON sale_items(medicine_id);
