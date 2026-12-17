CREATE TABLE IF NOT EXISTS course (
    course_code VARCHAR(32) PRIMARY KEY,
    title VARCHAR(120) NOT NULL,
    level VARCHAR(24) NOT NULL
);

CREATE TABLE IF NOT EXISTS lesson (
    course_code VARCHAR(32) NOT NULL,
    lesson_id VARCHAR(48) NOT NULL,
    title VARCHAR(120) NOT NULL,
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes > 0),
    display_order INTEGER NOT NULL CHECK (display_order > 0),
    PRIMARY KEY (course_code, lesson_id),
    UNIQUE (course_code, display_order),
    FOREIGN KEY (course_code) REFERENCES course (course_code)
);

CREATE TABLE IF NOT EXISTS completed_lesson (
    course_code VARCHAR(32) NOT NULL,
    lesson_id VARCHAR(48) NOT NULL,
    PRIMARY KEY (course_code, lesson_id),
    FOREIGN KEY (course_code, lesson_id) REFERENCES lesson (course_code, lesson_id)
);

CREATE TABLE IF NOT EXISTS learner_completion (
    learner VARCHAR(64) NOT NULL,
    course_code VARCHAR(32) NOT NULL,
    lesson_id VARCHAR(48) NOT NULL,
    PRIMARY KEY (learner, course_code, lesson_id),
    FOREIGN KEY (course_code, lesson_id) REFERENCES lesson (course_code, lesson_id)
);

CREATE TABLE IF NOT EXISTS progress_stats (
    learner VARCHAR(64) NOT NULL,
    course_code VARCHAR(32) NOT NULL REFERENCES course(course_code),
    revision UUID DEFAULT RANDOM_UUID() NOT NULL,
    state VARCHAR(8) DEFAULT 'PENDING' NOT NULL,
    attempts INT DEFAULT 0 NOT NULL,
    completed_count INT,
    completed_minutes BIGINT,
    PRIMARY KEY (learner, course_code)
);

CREATE UNIQUE INDEX IF NOT EXISTS progress_stats_revision ON progress_stats(revision);

ALTER TABLE progress_stats ADD COLUMN IF NOT EXISTS notified_at TIMESTAMP WITH TIME ZONE;

-- Seed missing jobs for progress recorded before statistics were introduced.
INSERT INTO progress_stats (learner, course_code)
SELECT old.learner, old.course_code FROM (
    SELECT '' AS learner, course_code FROM completed_lesson
    UNION
    SELECT learner, course_code FROM learner_completion
) old WHERE NOT EXISTS (
    SELECT 1 FROM progress_stats s WHERE s.learner = old.learner AND s.course_code = old.course_code
);
