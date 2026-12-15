-- Legacy single-question columns and the old results table are superseded
-- by questions/quiz_options/quiz_attempts (data copied in V4).
ALTER TABLE quizzes DROP COLUMN question;
ALTER TABLE quizzes DROP COLUMN option_a;
ALTER TABLE quizzes DROP COLUMN option_b;
ALTER TABLE quizzes DROP COLUMN option_c;
ALTER TABLE quizzes DROP COLUMN option_d;
ALTER TABLE quizzes DROP COLUMN correct_option;
DROP TABLE quiz_results;
