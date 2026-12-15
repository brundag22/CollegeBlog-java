package com.college.blog.config;

import com.college.blog.service.LegacyQuizMigrationService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Runs the idempotent legacy-quiz copy once per startup (no-op after the first). */
@Configuration
public class LegacyQuizMigration {

    @Bean
    public CommandLineRunner migrateLegacyQuizzes(LegacyQuizMigrationService migrationService) {
        return args -> migrationService.migrate();
    }
}
