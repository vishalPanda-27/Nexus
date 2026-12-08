CREATE TABLE notifications (
 id VARCHAR(36) NOT NULL PRIMARY KEY, recipient_id VARCHAR(36) NOT NULL,
 category VARCHAR(16) NOT NULL, kind VARCHAR(40) NOT NULL, critical BOOLEAN NOT NULL,
 title VARCHAR(160) NOT NULL, body VARCHAR(1000) NOT NULL, link VARCHAR(300) NULL,
 dedupe_key VARCHAR(190) NULL, read_at TIMESTAMP(6) NULL, created_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT fk_notification_recipient FOREIGN KEY(recipient_id) REFERENCES users(id) ON DELETE CASCADE,
 CONSTRAINT chk_notification_category CHECK(category IN ('MEETING','ATTENDANCE','SYSTEM')),
 CONSTRAINT uq_notification_dedupe UNIQUE(dedupe_key),
 INDEX ix_notification_recipient(recipient_id, created_at), INDEX ix_notification_unread(recipient_id, read_at)
) ENGINE=InnoDB;
CREATE TABLE notification_preferences (
 user_id VARCHAR(36) NOT NULL PRIMARY KEY,
 meetings BOOLEAN NOT NULL, attendance BOOLEAN NOT NULL, reminders BOOLEAN NOT NULL, system_updates BOOLEAN NOT NULL,
 updated_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT fk_preference_user FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;
