-- Step 6: assignment submissions, unique stored note filenames, attendance subject.
CREATE TABLE assignment_submissions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    assignment_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    stored_file_name VARCHAR(255),
    original_file_name VARCHAR(255),
    submitted_at TIMESTAMP,
    marks INT,
    feedback VARCHAR(255),
    CONSTRAINT uk_assignment_submissions UNIQUE (assignment_id, student_id),
    CONSTRAINT fk_assignment_submissions_assignment FOREIGN KEY (assignment_id) REFERENCES assignments (id),
    CONSTRAINT fk_assignment_submissions_student FOREIGN KEY (student_id) REFERENCES users (id)
);

ALTER TABLE notes ADD COLUMN stored_file_name VARCHAR(255);
ALTER TABLE attendance ADD COLUMN subject VARCHAR(255);
