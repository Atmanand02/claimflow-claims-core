
CREATE TABLE claim_stage_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id UUID NOT NULL,
    claim_id UUID NOT NULL,
    branch_id UUID NOT NULL,
    actor_user_id UUID,
    from_stage VARCHAR(30),
    to_stage VARCHAR(30) NOT NULL,
    action VARCHAR(50) NOT NULL,
    reason TEXT,
    changed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_claim_history_company
        FOREIGN KEY (company_id)
        REFERENCES company(id),

    CONSTRAINT fk_claim_history_claim
        FOREIGN KEY (company_id, claim_id)
        REFERENCES claim(company_id, id),

    CONSTRAINT fk_claim_history_branch
        FOREIGN KEY (company_id, branch_id)
        REFERENCES branch(company_id, id),

    CONSTRAINT fk_claim_history_actor
        FOREIGN KEY (company_id, actor_user_id)
        REFERENCES app_user(company_id, id)
);
