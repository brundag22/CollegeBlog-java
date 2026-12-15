-- Original pre-upgrade schema (created by Hibernate ddl-auto in the legacy app).
-- Existing databases are baselined at this version (spring.flyway.baseline-on-migrate=true),
-- fresh databases create the legacy tables here and then evolve through V2..V6.

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(255) NOT NULL
);

CREATE TABLE assignments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    description VARCHAR(255),
    due_date DATE,
    teacher_id BIGINT NOT NULL,
    CONSTRAINT fk_assignments_teacher FOREIGN KEY (teacher_id) REFERENCES users (id)
);

CREATE TABLE attendance (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    date DATE,
    status VARCHAR(255),
    CONSTRAINT fk_attendance_student FOREIGN KEY (student_id) REFERENCES users (id)
);

CREATE TABLE notes (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    file_name VARCHAR(255),
    teacher_id BIGINT NOT NULL,
    upload_date TIMESTAMP,
    CONSTRAINT fk_notes_teacher FOREIGN KEY (teacher_id) REFERENCES users (id)
);

CREATE TABLE quizzes (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255),
    question VARCHAR(255),
    option_a VARCHAR(255),
    option_b VARCHAR(255),
    option_c VARCHAR(255),
    option_d VARCHAR(255),
    correct_option VARCHAR(255)
);

CREATE TABLE quiz_results (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    quiz_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    score INT NOT NULL,
    CONSTRAINT fk_quiz_results_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes (id),
    CONSTRAINT fk_quiz_results_student FOREIGN KEY (student_id) REFERENCES users (id)
);
