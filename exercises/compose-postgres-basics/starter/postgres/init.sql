\getenv app_password LEARNING_DB_PASSWORD
CREATE ROLE course_reader LOGIN PASSWORD :'app_password';
CREATE TABLE course (id BIGINT PRIMARY KEY, title VARCHAR(200) NOT NULL);
INSERT INTO course (id, title) VALUES (1, 'Compose basics'), (2, 'PostgreSQL storage');
GRANT CONNECT ON DATABASE learning TO course_reader;
GRANT USAGE ON SCHEMA public TO course_reader;
GRANT SELECT ON TABLE course TO course_reader;
