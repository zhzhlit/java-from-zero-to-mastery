MERGE INTO course (course_code, title, level) KEY (course_code) VALUES
    ('JAVA-BASICS', 'Java 基础回顾', 'BASICS'),
    ('JAVA-CORE', 'Java 核心综合复盘', 'CORE');

MERGE INTO lesson (course_code, lesson_id, title, duration_minutes, display_order) KEY (course_code, lesson_id) VALUES
    ('JAVA-BASICS', 'basics-variables', '变量、类型与控制流', 45, 1),
    ('JAVA-BASICS', 'basics-methods', '方法、数组与字符串', 60, 2),
    ('JAVA-CORE', 'core-oop', '面向对象建模', 60, 1),
    ('JAVA-CORE', 'core-collections', '集合、泛型与 Stream', 75, 2),
    ('JAVA-CORE', 'core-io-time', '异常、文件与时间 API', 60, 3);
