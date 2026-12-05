package com.library.members;

import com.library.members.entity.Role;
import com.library.members.repository.MemberRepository;
import com.library.members.service.AuthService;
import com.library.shared.error.BusinessRuleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Makes one admin account at startup if no admin exists. Credentials come from environment variables. */
@Component
public class AdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final MemberRepository members;
    private final AuthService authService;
    private final String email;
    private final String password;
    private final String fullName;

    public AdminSeeder(MemberRepository members,
                       AuthService authService,
                       @Value("${admin.email:}") String email,
                       @Value("${admin.password:}") String password,
                       @Value("${admin.full-name:System Admin}") String fullName) {
        this.members = members;
        this.authService = authService;
        this.email = email;
        this.password = password;
        this.fullName = fullName;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (members.existsByRole(Role.ROLE_ADMIN)) {
            return;
        }
        if (email.isBlank() || password.length() < 8) {
            log.warn("No admin exists and ADMIN_EMAIL / ADMIN_PASSWORD (min 8 chars) are not set. No admin was made.");
            return;
        }
        try {
            authService.createAdmin(fullName, email, password);
            log.info("Admin account made for {}", email);
        } catch (BusinessRuleException e) {
            log.warn("ADMIN_EMAIL {} belongs to a non-admin account. No admin was made. "
                    + "Use a different ADMIN_EMAIL.", email);
        }
    }
}
