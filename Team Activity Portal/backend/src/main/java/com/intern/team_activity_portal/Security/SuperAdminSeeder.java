package com.intern.team_activity_portal.Security;

import com.intern.team_activity_portal.Entity.User;
import com.intern.team_activity_portal.Enum.Role;
import com.intern.team_activity_portal.Repositories.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Slf4j
@Component
@Order(2)
public class SuperAdminSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public SuperAdminSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        boolean superAdminExists = userRepository.findAll().stream()
                .anyMatch(user -> user.getRole() == Role.SUPER_ADMIN);

        if (!superAdminExists) {
            User superAdmin = new User();
            superAdmin.setName("Super Admin");
            superAdmin.setEmail("superadmin@fawry.com");
            superAdmin.setPassword(passwordEncoder.encode("SuperAdmin@123"));
            superAdmin.setRole(Role.SUPER_ADMIN);
            superAdmin.setState(true);
            superAdmin.setJoinedDate(LocalDate.now());

            userRepository.save(superAdmin);
            log.info("Default SUPER_ADMIN created successfully: superadmin@fawry.com");
        }
    }
}
