CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE reports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    author_id UUID REFERENCES users(id) ON DELETE SET NULL,
    description TEXT NOT NULL CHECK (btrim(description) <> ''),
    -- WGS84: longitude first, latitude second. ST_DWithin uses metres.
    location geography(Point, 4326) NOT NULL CHECK (NOT ST_IsEmpty(location::geometry)),
    district TEXT,
    status TEXT NOT NULL DEFAULT 'PUBLISHED'
        CHECK (status IN ('PUBLISHED', 'OPEN_FOR_PROPOSALS', 'REJECTED',
                          'AWAITING_REALIZATION', 'AWAITING_VERIFICATION', 'COMPLETED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_reports_location ON reports USING gist (location);
CREATE INDEX idx_reports_author ON reports (author_id, created_at DESC);
CREATE INDEX idx_reports_status ON reports (status, created_at DESC);

CREATE TABLE report_photos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    report_id UUID NOT NULL REFERENCES reports(id) ON DELETE CASCADE,
    object_key TEXT NOT NULL UNIQUE CHECK (btrim(object_key) <> ''),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_report_photos_report ON report_photos (report_id);

CREATE TABLE proposals (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    report_id UUID NOT NULL REFERENCES reports(id),
    author_id UUID REFERENCES users(id) ON DELETE SET NULL,
    title TEXT NOT NULL CHECK (btrim(title) <> ''),
    description TEXT NOT NULL CHECK (btrim(description) <> ''),
    status TEXT NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'WITHDRAWN',
                          'AWAITING_VERIFICATION', 'COMPLETED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_proposals_report ON proposals (report_id);
CREATE INDEX idx_proposals_author ON proposals (author_id, created_at DESC);
CREATE UNIQUE INDEX uq_proposals_selected_per_report ON proposals (report_id)
    WHERE status IN ('ACCEPTED', 'AWAITING_VERIFICATION', 'COMPLETED');

CREATE TABLE proposal_photos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    proposal_id UUID NOT NULL REFERENCES proposals(id) ON DELETE CASCADE,
    photo_type TEXT NOT NULL CHECK (photo_type IN ('VISUALIZATION', 'COMPLETION')),
    object_key TEXT NOT NULL UNIQUE CHECK (btrim(object_key) <> ''),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_proposal_photos_proposal ON proposal_photos (proposal_id, photo_type);

CREATE FUNCTION check_report_transition() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.status = OLD.status THEN
        RETURN NEW;
    END IF;
    IF NOT (CASE OLD.status
        WHEN 'PUBLISHED' THEN NEW.status IN ('OPEN_FOR_PROPOSALS', 'REJECTED')
        WHEN 'OPEN_FOR_PROPOSALS' THEN NEW.status IN ('AWAITING_REALIZATION', 'REJECTED')
        WHEN 'AWAITING_REALIZATION' THEN NEW.status IN ('AWAITING_VERIFICATION', 'OPEN_FOR_PROPOSALS')
        WHEN 'AWAITING_VERIFICATION' THEN NEW.status IN ('COMPLETED', 'AWAITING_REALIZATION')
        ELSE false
    END) THEN
        RAISE EXCEPTION 'Invalid report transition: % -> %', OLD.status, NEW.status
            USING ERRCODE = '23514';
    END IF;
    NEW.updated_at := now();
    RETURN NEW;
END;
$$;

CREATE TRIGGER reports_check_status BEFORE UPDATE OF status ON reports
    FOR EACH ROW EXECUTE FUNCTION check_report_transition();

CREATE FUNCTION check_proposal_transition() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.status = OLD.status THEN
        RETURN NEW;
    END IF;
    IF NOT (CASE OLD.status
        WHEN 'PENDING' THEN NEW.status IN ('ACCEPTED', 'REJECTED', 'WITHDRAWN')
        WHEN 'ACCEPTED' THEN NEW.status IN ('AWAITING_VERIFICATION', 'WITHDRAWN')
        WHEN 'AWAITING_VERIFICATION' THEN NEW.status IN ('COMPLETED', 'ACCEPTED')
        ELSE false
    END) THEN
        RAISE EXCEPTION 'Invalid proposal transition: % -> %', OLD.status, NEW.status
            USING ERRCODE = '23514';
    END IF;
    NEW.updated_at := now();
    RETURN NEW;
END;
$$;

CREATE TRIGGER proposals_check_status BEFORE UPDATE OF status ON proposals
    FOR EACH ROW EXECUTE FUNCTION check_proposal_transition();

CREATE TABLE decisions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    decided_by UUID REFERENCES users(id) ON DELETE SET NULL,
    report_id UUID REFERENCES reports(id),
    proposal_id UUID REFERENCES proposals(id),
    outcome TEXT NOT NULL CHECK (outcome IN ('APPROVED', 'REJECTED')),
    reason TEXT,
    CONSTRAINT decisions_rejection_reason CHECK (
        outcome <> 'REJECTED' OR (reason IS NOT NULL AND reason ~ '[^[:space:]]')
    ),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT decisions_one_target CHECK (num_nonnulls(report_id, proposal_id) = 1)
);

CREATE INDEX idx_decisions_report ON decisions (report_id, created_at DESC) WHERE report_id IS NOT NULL;
CREATE INDEX idx_decisions_proposal ON decisions (proposal_id, created_at DESC) WHERE proposal_id IS NOT NULL;
CREATE INDEX idx_decisions_user ON decisions (decided_by);

-- Keep the target identifier even after the audited entity is deleted.
CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id UUID REFERENCES users(id) ON DELETE SET NULL,
    action TEXT NOT NULL CHECK (btrim(action) <> ''),
    entity_type TEXT NOT NULL CHECK (btrim(entity_type) <> ''),
    entity_id UUID NOT NULL,
    details JSONB NOT NULL DEFAULT '{}',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_logs_entity ON audit_logs (entity_type, entity_id, created_at DESC);
CREATE INDEX idx_audit_logs_actor ON audit_logs (actor_id, created_at DESC);
