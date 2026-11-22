package com.example.bi.security;

import com.appjars.usermanager.model.AuthorityDto;
import com.appjars.usermanager.model.UserDto;
import com.appjars.usermanager.service.AccessRuleService;
import com.appjars.usermanager.service.UserService;
import com.vaadin.flow.spring.security.AuthenticationContext;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * The signed-in user as the views need it: name, display name and whether User Manager's access
 * rules let them open a route. User Manager stores no personal names, so the demo users' full
 * names live in {@link #FULL_NAMES}; any other user is shown by username.
 */
@Component
public class CurrentUser {

    private static final Logger log = LoggerFactory.getLogger(CurrentUser.class);

    /** Full names of the demo users created by {@code DemoUsersSeeder}. */
    public static final Map<String, String> FULL_NAMES = Map.of(
            "admin", "Admin",
            "ana", "Ana Torres",
            "leo", "Leo Fischer");

    private final AuthenticationContext authenticationContext;
    private final UserService userService;
    private final AccessRuleService accessRuleService;

    public CurrentUser(AuthenticationContext authenticationContext, UserService userService,
            AccessRuleService accessRuleService) {
        this.authenticationContext = authenticationContext;
        this.userService = userService;
        this.accessRuleService = accessRuleService;
    }

    public String username() {
        return authenticationContext.getPrincipalName().orElse("");
    }

    public String fullName() {
        String username = username();
        return FULL_NAMES.getOrDefault(username, username);
    }

    public String firstName() {
        String full = fullName();
        int space = full.indexOf(' ');
        return space > 0 ? full.substring(0, space) : full;
    }

    public Set<AuthorityDto> authorities() {
        return userService.findByUsername(username()).map(UserDto::getAllAuthorities).orElse(Set.of());
    }

    /** Whether User Manager's access rules let the current user open the route (no leading slash). */
    public boolean canAccess(String route) {
        return canAccess(route, authorities());
    }

    public boolean canAccess(String route, Set<AuthorityDto> authorities) {
        try {
            return accessRuleService.checkAccess(route, authorities);
        } catch (RuntimeException e) {
            log.warn("Could not evaluate access to {}: {}", route, e.getMessage());
            return false;
        }
    }
}
