
CREATE TABLE company (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    company_code VARCHAR(50) NOT NULL,

    CONSTRAINT uq_company_company_code
        UNIQUE (company_code)
);
