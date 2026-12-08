ALTER TABLE notifications
DROP CONSTRAINT chk_notification_category;

ALTER TABLE notifications
    ADD CONSTRAINT chk_notification_category
        CHECK (category IN ('MEETING', 'ATTENDANCE', 'SYSTEM', 'WORK'));

ALTER TABLE notification_preferences
    ADD COLUMN work BOOLEAN NOT NULL DEFAULT TRUE;