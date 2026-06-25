CREATE TABLE prescriptions (
    id              BIGSERIAL    PRIMARY KEY,
    patient_id      BIGINT       NOT NULL,
    doctor_name     VARCHAR(100) NOT NULL,
    doctor_license  VARCHAR(50),
    issue_date      DATE         NOT NULL,
    expiry_date     DATE,
    status          VARCHAR(30)  NOT NULL DEFAULT 'PENDING',
    notes           TEXT,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE prescription_items (
    id                  BIGSERIAL   PRIMARY KEY,
    prescription_id     BIGINT      NOT NULL REFERENCES prescriptions(id) ON DELETE CASCADE,
    medicine_id         BIGINT      NOT NULL,
    quantity_prescribed INTEGER     NOT NULL,
    quantity_dispensed  INTEGER     NOT NULL DEFAULT 0,
    dosage_instructions TEXT,
    duration_days       INTEGER
);

CREATE INDEX idx_prescriptions_patient_id ON prescriptions(patient_id);
CREATE INDEX idx_prescriptions_status     ON prescriptions(status);
CREATE INDEX idx_prescriptions_expiry     ON prescriptions(expiry_date);
CREATE INDEX idx_presc_items_prescription ON prescription_items(prescription_id);
CREATE INDEX idx_presc_items_medicine     ON prescription_items(medicine_id);
