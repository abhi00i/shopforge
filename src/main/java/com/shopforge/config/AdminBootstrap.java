package com.shopforge.config;

import com.shopforge.user.Role;
import com.shopforge.user.User;
import com.shopforge.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the first ADMIN from environment variables (never hard-coded). */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    @Value("${app.admin.email}") private String email;
    @Value("${app.admin.password}") private String password;

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank()) return;
        String normalized = email.trim().toLowerCase();
        if (users.existsByEmail(normalized)) return;
        User u = new User();
        u.setEmail(normalized);
        u.setPasswordHash(encoder.encode(password));
        u.setFullName("Administrator");
        u.setRole(Role.ADMIN);
        users.save(u);
        log.info("Bootstrap admin created: {}", normalized);
    }
}
