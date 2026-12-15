package com.college.blog.config;

import com.college.blog.entity.User;
import com.college.blog.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Hash-on-first-login migration: a legacy plaintext password that matches is
 * immediately re-hashed with BCrypt and saved, so old accounts keep working
 * exactly once without a forced reset for every user.
 */
@Component
public class LegacyAwareAuthenticationProvider implements AuthenticationProvider {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public LegacyAwareAuthenticationProvider(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String login = authentication.getName();
        String rawPassword = authentication.getCredentials() == null ? "" : authentication.getCredentials().toString();

        User user = userRepository.findByUsername(login);
        if (user == null) {
            user = userRepository.findByEmail(login).orElse(null);
        }
        if (user == null || user.getPassword() == null) {
            throw new BadCredentialsException("Invalid username or password");
        }
        if (!user.isEnabled()) {
            throw new DisabledException("Account is disabled");
        }

        String stored = user.getPassword();
        boolean matches = isBcrypt(stored)
                ? passwordEncoder.matches(rawPassword, stored)
                : stored.equals(rawPassword);
        if (!matches) {
            throw new BadCredentialsException("Invalid username or password");
        }
        if (!isBcrypt(stored)) {
            user.setPassword(passwordEncoder.encode(rawPassword));
            userRepository.save(user);
            stored = user.getPassword();
        }

        UserDetails principal = org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(stored)
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())))
                .build();
        return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }

    static boolean isBcrypt(String stored) {
        return stored.startsWith("$2a$") || stored.startsWith("$2b$") || stored.startsWith("$2y$");
    }
}
