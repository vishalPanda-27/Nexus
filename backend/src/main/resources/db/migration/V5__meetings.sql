CREATE TABLE meetings (
 id VARCHAR(36) NOT NULL PRIMARY KEY, organizer_id VARCHAR(36) NOT NULL,
 title VARCHAR(160) NOT NULL, agenda VARCHAR(4000) NOT NULL,
 starts_at TIMESTAMP(6) NOT NULL, ends_at TIMESTAMP(6) NOT NULL,
 meeting_type VARCHAR(16) NOT NULL, location VARCHAR(500) NOT NULL,
 status VARCHAR(16) NOT NULL, zone_id VARCHAR(64) NOT NULL,
 created_at TIMESTAMP(6) NOT NULL, updated_at TIMESTAMP(6) NOT NULL, cancelled_at TIMESTAMP(6) NULL,
 CONSTRAINT fk_meeting_organizer FOREIGN KEY(organizer_id) REFERENCES users(id),
 CONSTRAINT chk_meeting_times CHECK(ends_at > starts_at),
 CONSTRAINT chk_meeting_type CHECK(meeting_type IN ('IN_PERSON','VIRTUAL','HYBRID')),
 CONSTRAINT chk_meeting_status CHECK(status IN ('SCHEDULED','CANCELLED')),
 INDEX ix_meeting_organizer_time(organizer_id, starts_at), INDEX ix_meeting_time(status, starts_at, ends_at)
) ENGINE=InnoDB;
CREATE TABLE meeting_participants (
 id VARCHAR(36) NOT NULL PRIMARY KEY, meeting_id VARCHAR(36) NOT NULL, user_id VARCHAR(36) NOT NULL,
 response VARCHAR(16) NOT NULL, responded_at TIMESTAMP(6) NULL,
 CONSTRAINT fk_participant_meeting FOREIGN KEY(meeting_id) REFERENCES meetings(id) ON DELETE CASCADE,
 CONSTRAINT fk_participant_user FOREIGN KEY(user_id) REFERENCES users(id),
 CONSTRAINT uq_participant UNIQUE(meeting_id, user_id),
 CONSTRAINT chk_participant_response CHECK(response IN ('PENDING','ACCEPTED','DECLINED','TENTATIVE')),
 INDEX ix_participant_user(user_id, response)
) ENGINE=InnoDB;
CREATE TABLE meeting_history (
 id VARCHAR(36) NOT NULL PRIMARY KEY, meeting_id VARCHAR(36) NOT NULL, actor_id VARCHAR(36) NOT NULL,
 action VARCHAR(24) NOT NULL, detail VARCHAR(1000) NOT NULL, created_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT fk_history_meeting FOREIGN KEY(meeting_id) REFERENCES meetings(id) ON DELETE CASCADE,
 CONSTRAINT fk_history_actor FOREIGN KEY(actor_id) REFERENCES users(id),
 INDEX ix_history_meeting(meeting_id, created_at)
) ENGINE=InnoDB;
