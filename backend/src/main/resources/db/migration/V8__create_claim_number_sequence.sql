CREATE TABLE claim_number_sequence (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    company_id UUID NOT NULL,
    branch_id UUID NOT NULL,
    financial_year VARCHAR(7) NOT NULL,

    last_seq BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT uq_claim_number_sequence_scope
        UNIQUE (company_id, branch_id, financial_year),

    CONSTRAINT fk_claim_number_sequence_company
        FOREIGN KEY (company_id)
        REFERENCES company(id),

    CONSTRAINT fk_claim_number_sequence_branch
        FOREIGN KEY (company_id, branch_id)
        REFERENCES branch(company_id, id),

    CONSTRAINT chk_claim_number_sequence_range
        CHECK (last_seq BETWEEN 0 AND 999999)
);