CREATE TABLE department (
    id UUID PRIMARY KEY,
    name VARCHAR(30),
    code VARCHAR(30) UNIQUE NOT NULL,
    manager_id UUID
);

CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) UNIQUE NOT NULL,
    department_id UUID NOT NULL REFERENCES department(id),
    role VARCHAR(30) NOT NULL,
    password_hash VARCHAR(255)
);

ALTER TABLE department
ADD CONSTRAINT fk_department_manager
FOREIGN KEY (manager_id)
REFERENCES users(id)