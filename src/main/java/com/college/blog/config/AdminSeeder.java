package com.college.blog.config;

import com.college.blog.entity.User;
import com.college.blog.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Creates the single admin from env vars only (ADMIN_USERNAME / ADMIN_PASSWORD / ADMIN_EMAIL). */
@Configuration
public class AdminSeeder {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    @Bean
    public CommandLineRunner seedAdmin(UserRepository userRepository, PasswordEncoder passwordEncoder,
                                       @Value("${app.admin.username:}") String username,
                                       @Value("${app.admin.password:}") String password,
                                       @Value("${app.admin.email:}") String email) {
        return args -> {
            if (username == null || username.isBlank() || password == null || password.isBlank()) {
                return; // No admin configured: nothing to seed (never create demo admins).
            }
            if (userRepository.existsByUsername(username)) {
                return;
            }
            User admin = new User();
            admin.setUsername(username);
            admin.setPassword(passwordEncoder.encode(password));
            admin.setRole("ADMIN");
            admin.setFullName("Administrator");
            admin.setEmail(email == null || email.isBlank() ? null : email);
            admin.setEnabled(true);
            userRepository.save(admin);
            log.info("Admin user created: {}", username);
        };
    }
}
