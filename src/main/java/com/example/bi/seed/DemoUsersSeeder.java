package com.example.bi.seed;

import com.appjars.usermanager.model.AuthorityDto;
import com.appjars.usermanager.model.UserDto;
import com.appjars.usermanager.service.AuthorityService;
import com.appjars.usermanager.service.UserService;
import java.util.HashSet;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates the demo users {@code ana} (analyst) and {@code leo} (viewer) through User Manager's
 * services, only if they do not exist; the password equals the username. {@code admin} is created
 * by User Manager itself. Neither demo user holds {@code ADMIN}, so the access rules from
 * {@link AccessRulesSeeder} keep them out of the admin views. Free mode allows five users.
 */
@Component
@Order(40)
public class DemoUsersSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoUsersSeeder.class);

    private final UserService userService;
    private final AuthorityService authorityService;
    private final PasswordEncoder passwordEncoder;

    public DemoUsersSeeder(UserService userService, AuthorityService authorityService,
            PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.authorityService = authorityService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        createUser("ana", "ANALYST");
        createUser("leo", "VIEWER");
    }

    private void createUser(String username, String roleName) {
        try {
            if (userService.findByUsername(username).isPresent()) {
                return;
            }
            Set<AuthorityDto> roles = new HashSet<>();
            role(roleName).ifPresent(roles::add);

            UserDto user = new UserDto();
            user.setUsername(username);
            // User Manager stores the hash as given; the UI form normally encodes it.
            user.setEncodedPassword(passwordEncoder.encode(username));
            user.setEnabled(true);
            user.setUserAuthorities(roles);
            user.setGroups(new HashSet<>());
            userService.save(user);
            log.info("Created demo user '{}' with role {}", username, roleName);
        } catch (RuntimeException e) {
            log.warn("Could not create demo user '{}'", username, e);
        }
    }

    private java.util.Optional<AuthorityDto> role(String name) {
        try {
            return authorityService.findByName(name).or(() -> {
                AuthorityDto authority = new AuthorityDto();
                authority.setName(name);
                Integer id = authorityService.save(authority);
                return authorityService.findById(id);
            });
        } catch (RuntimeException e) {
            log.warn("Could not create role {}; the user is created without it", name, e);
            return java.util.Optional.empty();
        }
    }
}
