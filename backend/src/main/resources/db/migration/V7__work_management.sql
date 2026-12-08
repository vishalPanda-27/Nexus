CREATE TABLE work_projects (
 id VARCHAR(36) NOT NULL PRIMARY KEY, manager_id VARCHAR(36) NOT NULL,
 title VARCHAR(160) NOT NULL, description VARCHAR(4000) NOT NULL, status VARCHAR(16) NOT NULL,
 created_at TIMESTAMP(6) NOT NULL, updated_at TIMESTAMP(6) NOT NULL, completed_at TIMESTAMP(6) NULL,
 CONSTRAINT fk_work_project_manager FOREIGN KEY(manager_id) REFERENCES users(id),
 CONSTRAINT chk_work_project_status CHECK(status IN ('ACTIVE','COMPLETED')),
 INDEX ix_work_project_manager(manager_id, updated_at)
) ENGINE=InnoDB;
CREATE TABLE work_stages (
 id VARCHAR(36) NOT NULL PRIMARY KEY, project_id VARCHAR(36) NOT NULL, position INT NOT NULL,
 name VARCHAR(120) NOT NULL, description VARCHAR(2000) NOT NULL, status VARCHAR(16) NOT NULL,
 unlocked_at TIMESTAMP(6) NULL, completed_at TIMESTAMP(6) NULL,
 CONSTRAINT fk_work_stage_project FOREIGN KEY(project_id) REFERENCES work_projects(id) ON DELETE CASCADE,
 CONSTRAINT uq_work_stage_position UNIQUE(project_id, position),
 CONSTRAINT chk_work_stage_status CHECK(status IN ('LOCKED','ACTIVE','COMPLETED'))
) ENGINE=InnoDB;
CREATE TABLE work_tasks (
 id VARCHAR(36) NOT NULL PRIMARY KEY, project_id VARCHAR(36) NOT NULL, stage_id VARCHAR(36) NOT NULL,
 title VARCHAR(160) NOT NULL, description VARCHAR(4000) NOT NULL, due_date DATE NULL, status VARCHAR(16) NOT NULL,
 created_at TIMESTAMP(6) NOT NULL, updated_at TIMESTAMP(6) NOT NULL, completed_at TIMESTAMP(6) NULL,
 CONSTRAINT fk_work_task_project FOREIGN KEY(project_id) REFERENCES work_projects(id) ON DELETE CASCADE,
 CONSTRAINT fk_work_task_stage FOREIGN KEY(stage_id) REFERENCES work_stages(id) ON DELETE CASCADE,
 CONSTRAINT chk_work_task_status CHECK(status IN ('TODO','IN_PROGRESS','SUBMITTED','REVISION','COMPLETED')),
 INDEX ix_work_task_stage(stage_id, status), INDEX ix_work_task_project(project_id)
) ENGINE=InnoDB;
CREATE TABLE work_task_assignees (
 task_id VARCHAR(36) NOT NULL, user_id VARCHAR(36) NOT NULL, assigned_at TIMESTAMP(6) NOT NULL,
 PRIMARY KEY(task_id, user_id),
 CONSTRAINT fk_work_assignee_task FOREIGN KEY(task_id) REFERENCES work_tasks(id) ON DELETE CASCADE,
 CONSTRAINT fk_work_assignee_user FOREIGN KEY(user_id) REFERENCES users(id),
 INDEX ix_work_assignee_user(user_id)
) ENGINE=InnoDB;
CREATE TABLE work_submissions (
 id VARCHAR(36) NOT NULL PRIMARY KEY, task_id VARCHAR(36) NOT NULL, submitter_id VARCHAR(36) NOT NULL,
 notes VARCHAR(4000) NOT NULL, link VARCHAR(500) NOT NULL, submitted_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT fk_work_submission_task FOREIGN KEY(task_id) REFERENCES work_tasks(id) ON DELETE CASCADE,
 CONSTRAINT fk_work_submission_user FOREIGN KEY(submitter_id) REFERENCES users(id),
 INDEX ix_work_submission_task(task_id, submitted_at)
) ENGINE=InnoDB;
CREATE TABLE work_reviews (
 id VARCHAR(36) NOT NULL PRIMARY KEY, task_id VARCHAR(36) NOT NULL, submission_id VARCHAR(36) NOT NULL,
 reviewer_id VARCHAR(36) NOT NULL, rating INT NOT NULL, decision VARCHAR(16) NOT NULL,
 feedback VARCHAR(2000) NOT NULL, reviewed_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT fk_work_review_task FOREIGN KEY(task_id) REFERENCES work_tasks(id) ON DELETE CASCADE,
 CONSTRAINT fk_work_review_submission FOREIGN KEY(submission_id) REFERENCES work_submissions(id) ON DELETE CASCADE,
 CONSTRAINT fk_work_review_user FOREIGN KEY(reviewer_id) REFERENCES users(id),
 CONSTRAINT uq_work_review_submission UNIQUE(submission_id),
 CONSTRAINT chk_work_review_rating CHECK(rating BETWEEN 1 AND 5),
 CONSTRAINT chk_work_review_decision CHECK(decision IN ('APPROVED','REVISION')),
 INDEX ix_work_review_task(task_id, reviewed_at)
) ENGINE=InnoDB;
