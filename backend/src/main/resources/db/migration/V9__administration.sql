-- Additive only: preserve existing invitation tokens and their original deadlines.
ALTER TABLE manager_invitations
    ADD COLUMN created_at TIMESTAMP(6) NULL,
    ADD COLUMN revoked_at TIMESTAMP(6) NULL,
    ADD INDEX ix_invitation_created (created_at, id),
    ADD INDEX ix_invitation_email (email);
-- Historical issue dates were not captured. Migration time is a documented fallback.
UPDATE manager_invitations SET created_at = CURRENT_TIMESTAMP(6) WHERE created_at IS NULL;
ALTER TABLE manager_invitations MODIFY COLUMN created_at TIMESTAMP(6) NOT NULL;

CREATE TABLE administration_audit (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    actor_id VARCHAR(36) NOT NULL,
    invitation_id VARCHAR(36) NOT NULL,
    action VARCHAR(32) NOT NULL,
    occurred_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_admin_audit_actor FOREIGN KEY (actor_id) REFERENCES users(id),
    CONSTRAINT fk_admin_audit_invitation FOREIGN KEY (invitation_id) REFERENCES manager_invitations(id),
    CONSTRAINT chk_admin_audit_action CHECK (action IN ('INVITATION_CREATED', 'INVITATION_REVOKED')),
    INDEX ix_admin_audit_time (occurred_at)
) ENGINE=InnoDB;