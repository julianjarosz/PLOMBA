-- Users ask for a different role; an admin approves or rejects the request.
CREATE TABLE role_change_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    requested_role TEXT NOT NULL CHECK (requested_role IN ('CITIZEN', 'MANAGER', 'ADMIN')),
    reason TEXT CHECK (char_length(reason) <= 1000),
    status TEXT NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    decided_by UUID REFERENCES users(id) ON DELETE SET NULL,
    decided_at TIMESTAMPTZ,
    CONSTRAINT role_change_requests_decision CHECK (
        (status = 'PENDING' AND decided_at IS NULL) OR
        (status <> 'PENDING' AND decided_at IS NOT NULL)
    )
);

CREATE INDEX idx_role_change_requests_user ON role_change_requests (user_id, created_at DESC);
CREATE INDEX idx_role_change_requests_status ON role_change_requests (status, created_at);

  -- At most one pending request per user.
CREATE UNIQUE INDEX uq_role_change_requests_one_pending ON role_change_requests (user_id)
    WHERE status = 'PENDING';
