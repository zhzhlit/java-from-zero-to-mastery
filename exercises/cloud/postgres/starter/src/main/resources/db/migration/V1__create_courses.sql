CREATE TABLE course (id BIGINT PRIMARY KEY, title VARCHAR(200) NOT NULL);
INSERT INTO course (id, title) VALUES (1, 'Compose basics'), (2, 'PostgreSQL storage');
GRANT SELECT ON course TO course_reader;
