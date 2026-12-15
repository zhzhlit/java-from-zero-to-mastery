CREATE TABLE release_course (
    id BIGINT PRIMARY KEY,
    title VARCHAR(120) NOT NULL,
    legacy_track VARCHAR(24) DEFAULT 'GENERAL' NOT NULL
);
