CREATE TABLE app_users (
    username VARCHAR(80) PRIMARY KEY,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(16) NOT NULL CHECK (role IN ('ADMIN', 'OPERADOR')),
    enabled BOOLEAN NOT NULL DEFAULT TRUE
);
