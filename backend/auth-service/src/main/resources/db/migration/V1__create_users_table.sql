CREATE TABLE users (
    id          BIGSERIAL    PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL UNIQUE,
    email       VARCHAR(100) NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    first_name  VARCHAR(50)  NOT NULL,
    last_name   VARCHAR(50)  NOT NULL,
    role        VARCHAR(30)  NOT NULL,
    enabled     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Default admin user  (password: Admin@1234)
INSERT INTO users (username, email, password, first_name, last_name, role)
VALUES (
    'admin',
    'admin@pharmacy.com',
    '$2a$12$tFMzFmJdUJJ6JnVCafVMiuMD4xDEOyM3KvM63bVfZ2MCDkL0GVLXO',
    'System',
    'Admin',
    'ADMIN'
);
