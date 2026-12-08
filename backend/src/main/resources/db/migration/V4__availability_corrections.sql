CREATE TABLE employee_availability (
 id VARCHAR(36) NOT NULL PRIMARY KEY, user_id VARCHAR(36) NOT NULL,
 work_date DATE NOT NULL, start_time TIME NOT NULL, end_time TIME NOT NULL,
 status VARCHAR(24) NOT NULL, remarks VARCHAR(1000) NOT NULL, zone_id VARCHAR(64) NOT NULL,
 updated_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT fk_availability_user FOREIGN KEY(user_id) REFERENCES users(id),
 CONSTRAINT chk_availability_times CHECK(end_time > start_time),
 CONSTRAINT chk_availability_status CHECK(status IN ('AVAILABLE','UNAVAILABLE','REMOTE','LEAVE')),
 INDEX ix_availability_owner_date(user_id, work_date)
) ENGINE=InnoDB;
CREATE TABLE attendance_corrections (
 id VARCHAR(36) NOT NULL PRIMARY KEY, user_id VARCHAR(36) NOT NULL, session_id VARCHAR(36) NOT NULL,
 proposed_in TIMESTAMP(6) NOT NULL, proposed_out TIMESTAMP(6) NOT NULL,
 original_in TIMESTAMP(6) NOT NULL, original_out TIMESTAMP(6) NOT NULL,
 reason VARCHAR(1000) NOT NULL, status VARCHAR(24) NOT NULL,
 created_at TIMESTAMP(6) NOT NULL, reviewed_at TIMESTAMP(6) NULL,
 reviewer_id VARCHAR(36) NULL, decision_note VARCHAR(1000) NULL,
 pending_session VARCHAR(36) GENERATED ALWAYS AS (CASE WHEN status='PENDING' THEN session_id ELSE NULL END) STORED,
 CONSTRAINT fk_correction_user FOREIGN KEY(user_id) REFERENCES users(id),
 CONSTRAINT fk_correction_session FOREIGN KEY(session_id) REFERENCES attendance_sessions(id),
 CONSTRAINT fk_correction_reviewer FOREIGN KEY(reviewer_id) REFERENCES users(id),
 CONSTRAINT uq_correction_pending UNIQUE(pending_session),
 CONSTRAINT chk_correction_time CHECK(proposed_out > proposed_in),
 CONSTRAINT chk_correction_status CHECK(status IN ('PENDING','APPROVED','REJECTED')),
 INDEX ix_correction_owner_created(user_id,created_at), INDEX ix_correction_pending(status,created_at)
) ENGINE=InnoDB;
