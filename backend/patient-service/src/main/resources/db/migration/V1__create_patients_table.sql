CREATE TABLE patients (
    id               BIGSERIAL     PRIMARY KEY,
    first_name       VARCHAR(50)   NOT NULL,
    last_name        VARCHAR(50)   NOT NULL,
    date_of_birth    DATE          NOT NULL,
    gender           VARCHAR(10),
    phone            VARCHAR(20)   UNIQUE,
    email            VARCHAR(100)  UNIQUE,
    address          VARCHAR(255),
    allergies        TEXT,
    medical_history  TEXT,
    created_at       TIMESTAMP     NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMP     NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_patients_last_name ON patients(last_name);
CREATE INDEX idx_patients_phone     ON patients(phone);
CREATE INDEX idx_patients_email     ON patients(email);
