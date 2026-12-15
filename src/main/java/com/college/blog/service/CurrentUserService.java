package com.college.blog.service;

import com.college.blog.entity.User;
import com.college.blog.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/** Loads the DB user for the authenticated principal (never stored in the session). */
@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            return null;
        }
        User user = userRepository.findByUsername(auth.getName());
        if (user == null) {
            user = userRepository.findByEmail(auth.getName()).orElse(null);
        }
        return user;
    }
}
