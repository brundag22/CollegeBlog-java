-- Step 3 (continued): copy every legacy single-question quiz row into a
-- Question + Options, and every legacy 0/100 QuizResult into a submitted
-- Attempt. Runs before V5 drops the legacy columns, so nothing is lost.
-- Idempotent guards (NOT EXISTS) make a re-run harmless.

INSERT INTO questions (quiz_id, text, type, marks, difficulty)
SELECT id, question, 'SINGLE_CORRECT', 1, 'MEDIUM'
FROM quizzes
WHERE question IS NOT NULL AND TRIM(question) <> ''
  AND NOT EXISTS (SELECT 1 FROM questions q WHERE q.quiz_id = quizzes.id);

INSERT INTO quiz_options (question_id, text, correct, order_index)
SELECT q.id, quizzes.option_a, (UPPER(TRIM(quizzes.correct_option)) = 'A'), 0
FROM questions q JOIN quizzes ON quizzes.id = q.quiz_id
WHERE quizzes.option_a IS NOT NULL AND TRIM(quizzes.option_a) <> ''
  AND NOT EXISTS (SELECT 1 FROM quiz_options o WHERE o.question_id = q.id);

INSERT INTO quiz_options (question_id, text, correct, order_index)
SELECT q.id, quizzes.option_b, (UPPER(TRIM(quizzes.correct_option)) = 'B'), 1
FROM questions q JOIN quizzes ON quizzes.id = q.quiz_id
WHERE quizzes.option_b IS NOT NULL AND TRIM(quizzes.option_b) <> ''
  AND q.id NOT IN (SELECT question_id FROM quiz_options WHERE order_index = 1);

INSERT INTO quiz_options (question_id, text, correct, order_index)
SELECT q.id, quizzes.option_c, (UPPER(TRIM(quizzes.correct_option)) = 'C'), 2
FROM questions q JOIN quizzes ON quizzes.id = q.quiz_id
WHERE quizzes.option_c IS NOT NULL AND TRIM(quizzes.option_c) <> ''
  AND q.id NOT IN (SELECT question_id FROM quiz_options WHERE order_index = 2);

INSERT INTO quiz_options (question_id, text, correct, order_index)
SELECT q.id, quizzes.option_d, (UPPER(TRIM(quizzes.correct_option)) = 'D'), 3
FROM questions q JOIN quizzes ON quizzes.id = q.quiz_id
WHERE quizzes.option_d IS NOT NULL AND TRIM(quizzes.option_d) <> ''
  AND q.id NOT IN (SELECT question_id FROM quiz_options WHERE order_index = 3);

UPDATE quizzes SET published = TRUE
WHERE question IS NOT NULL AND TRIM(question) <> '';

INSERT INTO quiz_attempts (quiz_id, student_id, started_at, submitted_at, status, score, max_score, migrated_from_result_id)
SELECT r.quiz_id, r.student_id, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'SUBMITTED',
       CASE WHEN r.score >= 100 THEN q.marks ELSE 0 END, q.marks, r.id
FROM quiz_results r
JOIN questions q ON q.quiz_id = r.quiz_id
WHERE NOT EXISTS (SELECT 1 FROM quiz_attempts a WHERE a.migrated_from_result_id = r.id);

INSERT INTO attempt_answers (attempt_id, question_id, marks_awarded)
SELECT a.id, q.id, a.score
FROM quiz_attempts a
JOIN questions q ON q.quiz_id = a.quiz_id
WHERE a.migrated_from_result_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM attempt_answers aa WHERE aa.attempt_id = a.id);
