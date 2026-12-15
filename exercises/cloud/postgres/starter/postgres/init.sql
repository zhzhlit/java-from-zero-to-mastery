\getenv app_password LEARNING_DB_PASSWORD
CREATE ROLE course_reader LOGIN PASSWORD :'app_password';
GRANT CONNECT ON DATABASE learning TO course_reader;
GRANT USAGE ON SCHEMA public TO course_reader;
