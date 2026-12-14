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
