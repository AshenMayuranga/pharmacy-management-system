CREATE TABLE medicines (
    id                    BIGSERIAL      PRIMARY KEY,
    name                  VARCHAR(200)   NOT NULL UNIQUE,
    generic_name          VARCHAR(200)   NOT NULL,
    brand                 VARCHAR(100),
    category              VARCHAR(100)   NOT NULL,
    dosage_form           VARCHAR(50)    NOT NULL,
    strength              VARCHAR(50),
    description           VARCHAR(1000),
    manufacturer          VARCHAR(100),
    unit_price            NUMERIC(10,2)  NOT NULL,
    requires_prescription BOOLEAN        NOT NULL DEFAULT FALSE,
    active                BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at            TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_medicines_category      ON medicines(category);
CREATE INDEX idx_medicines_generic_name  ON medicines(generic_name);
CREATE INDEX idx_medicines_active        ON medicines(active);

-- Sample medicines
INSERT INTO medicines (name, generic_name, brand, category, dosage_form, strength, unit_price, requires_prescription)
VALUES
    ('Paracetamol 500mg', 'Paracetamol',   'Panadol',  'Analgesic',    'Tablet',  '500mg',   0.05, false),
    ('Amoxicillin 500mg', 'Amoxicillin',   'Amoxil',   'Antibiotic',   'Capsule', '500mg',   0.30, true),
    ('Ibuprofen 400mg',   'Ibuprofen',     'Brufen',   'Analgesic',    'Tablet',  '400mg',   0.10, false),
    ('Metformin 500mg',   'Metformin',     'Glucophage','Antidiabetic', 'Tablet',  '500mg',   0.15, true),
    ('Atorvastatin 20mg', 'Atorvastatin',  'Lipitor',  'Cardiovascular','Tablet', '20mg',    0.50, true);
