INSERT INTO course (course_code, title, level)
SELECT 'LOAD-' || LPAD(CAST(X AS VARCHAR), 5, '0'), 'Catalog ' || X, 'BASICS'
FROM SYSTEM_RANGE(1, 5000);
