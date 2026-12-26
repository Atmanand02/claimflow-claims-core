
CREATE TABLE claim (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id UUID NOT NULL,
    branch_id UUID NOT NULL,
    claim_number VARCHAR(50) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'REGISTERED',
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_claim_company_id_id
        UNIQUE (company_id, id),

    CONSTRAINT uq_claim_company_number
        UNIQUE (company_id, claim_number),

    CONSTRAINT fk_claim_company
        FOREIGN KEY (company_id)
        REFERENCES company(id),

    CONSTRAINT fk_claim_branch
        FOREIGN KEY (company_id, branch_id)
        REFERENCES branch(company_id, id),

    CONSTRAINT chk_claim_status
        CHECK (status IN (
            'REGISTERED',
            'SURVEY_ASSIGNED',
            'INSPECTED',
            'ASSESSED',
            'APPROVED',
            'REJECTED',
            'REPAIRED',
            'SETTLED',
            'CLOSED'
        ))
);
