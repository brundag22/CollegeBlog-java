package com.college.blog;

import org.flywaydb.core.Flyway;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class FlywayMigrationTest {

    @Test
    void legacyRowsAreCopiedByV4BeforeLegacyColumnsAreDropped() throws Exception {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:flyway_test;MODE=MySQL;DB_CLOSE_DELAY=-1");
        ds.setUser("sa");

        // 1) Migrate only to the legacy (V1) schema, as an old database would look.
        Flyway.configure().dataSource(ds).target("1").load().migrate();

        try (Connection c = ds.getConnection(); Statement st = c.createStatement()) {
            st.execute("INSERT INTO users (username, password, role) VALUES ('teacher', 'pass123', 'TEACHER')");
            st.execute("INSERT INTO users (username, password, role) VALUES ('student', 'pass123', 'STUDENT')");
            st.execute("INSERT INTO quizzes (title, question, option_a, option_b, option_c, option_d, correct_option) "
                    + "VALUES ('Demo', 'Capital of France?', 'Paris', 'Rome', 'Berlin', 'Madrid', 'A')");
            st.execute("INSERT INTO quiz_results (quiz_id, student_id, score) VALUES (1, 2, 100)");
            st.execute("INSERT INTO quizzes (title, question, option_a, option_b, correct_option) "
                    + "VALUES ('Second', '2+2?', '4', '3', 'B')");
            st.execute("INSERT INTO quiz_results (quiz_id, student_id, score) VALUES (2, 2, 0)");
        }

        // 2) Migrate to latest: V4 copies data, V5 drops legacy columns/table.
        Flyway.configure().dataSource(ds).load().migrate();

        try (Connection c = ds.getConnection(); Statement st = c.createStatement()) {
            assertEquals(2, count(st, "SELECT COUNT(*) FROM questions"));
            assertEquals(6, count(st, "SELECT COUNT(*) FROM quiz_options")); // 4 + 2 options
            assertEquals(1, count(st, "SELECT COUNT(*) FROM quiz_options o JOIN questions q ON o.question_id=q.id "
                    + "WHERE o.correct AND q.quiz_id=1"));
            assertEquals(1, count(st, "SELECT COUNT(*) FROM quiz_attempts WHERE migrated_from_result_id IS NOT NULL AND score = 1"));
            assertEquals(1, count(st, "SELECT COUNT(*) FROM quiz_attempts WHERE migrated_from_result_id IS NOT NULL AND score = 0"));
            assertEquals(2, count(st, "SELECT COUNT(*) FROM attempt_answers"));
            assertEquals(2, count(st, "SELECT COUNT(*) FROM quizzes WHERE published = TRUE"));
            assertFalse(hasColumn(st, "quizzes", "QUESTION"));
            assertEquals(0, count(st, "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_NAME='QUIZ_RESULTS'"));
        }
    }

    private int count(Statement st, String sql) throws Exception {
        try (ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private boolean hasColumn(Statement st, String table, String column) throws Exception {
        try (ResultSet rs = st.executeQuery(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_NAME='" + table + "' AND COLUMN_NAME='" + column + "'")) {
            rs.next();
            return rs.getInt(1) > 0;
        }
    }
}
