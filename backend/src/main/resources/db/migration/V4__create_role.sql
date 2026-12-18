
CREATE TABLE role (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id UUID NOT NULL,
    role_code VARCHAR(50) NOT NULL,
    role_name VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_role_company_id_id
        UNIQUE (company_id, id),

    CONSTRAINT uq_role_company_code
        UNIQUE (company_id, role_code),

    CONSTRAINT fk_role_company
        FOREIGN KEY (company_id)
        REFERENCES company(id)
);
