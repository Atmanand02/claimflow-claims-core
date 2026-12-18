
CREATE TABLE branch (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id UUID NOT NULL,
    branch_code VARCHAR(50) NOT NULL,
    branch_name VARCHAR(150) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_branch_company_id_id
        UNIQUE (company_id, id),

    CONSTRAINT uq_branch_company_code
        UNIQUE (company_id, branch_code),

    CONSTRAINT fk_branch_company
        FOREIGN KEY (company_id)
        REFERENCES company(id)
);
