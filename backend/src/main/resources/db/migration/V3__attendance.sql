CREATE TABLE attendance_sessions (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    work_date DATE NOT NULL,
    zone_id VARCHAR(64) NOT NULL,
    target_seconds BIGINT NOT NULL,
    check_in TIMESTAMP(6) NOT NULL,
    check_out TIMESTAMP(6) NULL,
    active_user VARCHAR(36) GENERATED ALWAYS AS (CASE WHEN check_out IS NULL THEN user_id ELSE NULL END) STORED,
    CONSTRAINT fk_attendance_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT uq_attendance_day UNIQUE (user_id, work_date),
    CONSTRAINT uq_attendance_active UNIQUE (active_user),
    CONSTRAINT chk_attendance_time CHECK (check_out IS NULL OR check_out >= check_in),
    CONSTRAINT chk_attendance_target CHECK (target_seconds > 0),
    INDEX ix_attendance_history (work_date, user_id)
) ENGINE=InnoDB;

CREATE TABLE attendance_breaks (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    session_id VARCHAR(36) NOT NULL,
    start_at TIMESTAMP(6) NOT NULL,
    end_at TIMESTAMP(6) NULL,
    active_session VARCHAR(36) GENERATED ALWAYS AS (CASE WHEN end_at IS NULL THEN session_id ELSE NULL END) STORED,
    CONSTRAINT fk_break_session FOREIGN KEY (session_id) REFERENCES attendance_sessions(id),
    CONSTRAINT uq_break_active UNIQUE (active_session),
    CONSTRAINT chk_break_time CHECK (end_at IS NULL OR end_at >= start_at),
    INDEX ix_break_session (session_id, start_at)
) ENGINE=InnoDB;