-- Step 3: quiz domain redesign (subjects, questions, options, attempts).
CREATE TABLE subjects (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    code VARCHAR(255)
);

ALTER TABLE quizzes ADD COLUMN subject_id BIGINT;
ALTER TABLE quizzes ADD COLUMN created_by_id BIGINT;
ALTER TABLE quizzes ADD COLUMN time_limit_minutes INT;
ALTER TABLE quizzes ADD COLUMN open_at TIMESTAMP;
ALTER TABLE quizzes ADD COLUMN close_at TIMESTAMP;
ALTER TABLE quizzes ADD COLUMN max_attempts INT;
ALTER TABLE quizzes ADD COLUMN shuffle_questions BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE quizzes ADD COLUMN shuffle_options BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE quizzes ADD COLUMN negative_marking DOUBLE NOT NULL DEFAULT 0;
ALTER TABLE quizzes ADD COLUMN published BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE quizzes ADD COLUMN show_explanations BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE quizzes ADD CONSTRAINT fk_quizzes_subject FOREIGN KEY (subject_id) REFERENCES subjects (id);
ALTER TABLE quizzes ADD CONSTRAINT fk_quizzes_created_by FOREIGN KEY (created_by_id) REFERENCES users (id);

CREATE TABLE questions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    quiz_id BIGINT NOT NULL,
    text VARCHAR(2000) NOT NULL,
    type VARCHAR(255) NOT NULL,
    marks DOUBLE NOT NULL DEFAULT 1,
    difficulty VARCHAR(255),
    bloom_level VARCHAR(255),
    course_outcome VARCHAR(255),
    explanation VARCHAR(2000),
    CONSTRAINT fk_questions_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes (id)
);

CREATE TABLE quiz_options (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    question_id BIGINT NOT NULL,
    text VARCHAR(1000) NOT NULL,
    correct BOOLEAN NOT NULL DEFAULT FALSE,
    order_index INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_quiz_options_question FOREIGN KEY (question_id) REFERENCES questions (id)
);

CREATE TABLE quiz_attempts (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    quiz_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    started_at TIMESTAMP,
    submitted_at TIMESTAMP,
    status VARCHAR(255) NOT NULL,
    score DOUBLE NOT NULL DEFAULT 0,
    max_score DOUBLE NOT NULL DEFAULT 0,
    migrated_from_result_id BIGINT,
    CONSTRAINT fk_quiz_attempts_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes (id),
    CONSTRAINT fk_quiz_attempts_student FOREIGN KEY (student_id) REFERENCES users (id)
);

CREATE TABLE attempt_answers (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    attempt_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    marks_awarded DOUBLE NOT NULL DEFAULT 0,
    CONSTRAINT fk_attempt_answers_attempt FOREIGN KEY (attempt_id) REFERENCES quiz_attempts (id),
    CONSTRAINT fk_attempt_answers_question FOREIGN KEY (question_id) REFERENCES questions (id)
);

CREATE TABLE attempt_answer_selections (
    attempt_answer_id BIGINT NOT NULL,
    option_id BIGINT,
    CONSTRAINT fk_attempt_answer_selections_answer FOREIGN KEY (attempt_answer_id) REFERENCES attempt_answers (id)
);
