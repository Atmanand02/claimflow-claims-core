
CREATE TABLE app_user (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id UUID NOT NULL,
    branch_id UUID NOT NULL,
    role_id UUID NOT NULL,
    username VARCHAR(100) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(255),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_app_user_company_id_id
        UNIQUE (company_id, id),

    CONSTRAINT uq_app_user_company_username
        UNIQUE (company_id, username),

    CONSTRAINT fk_app_user_company
        FOREIGN KEY (company_id)
        REFERENCES company(id),

    CONSTRAINT fk_app_user_branch
        FOREIGN KEY (company_id, branch_id)
        REFERENCES branch(company_id, id),

    CONSTRAINT fk_app_user_role
        FOREIGN KEY (company_id, role_id)
        REFERENCES role(company_id, id)
);
