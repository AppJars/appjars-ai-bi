package com.example.bi.seed;

import com.appjars.usermanager.model.AccessRuleDto;
import com.appjars.usermanager.model.AuthorityDto;
import com.appjars.usermanager.model.AuthorizationType;
import com.appjars.usermanager.model.RuleType;
import com.appjars.usermanager.service.AccessRuleService;
import com.appjars.usermanager.service.AuthorityService;
import java.util.HashSet;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Every AppJar view is {@code @PermitAll}, so out of the box any signed-in user could open the
 * admin screens. This creates User Manager access rules (only when none exist) that keep the admin
 * routes for the {@code ADMIN} role, while the home page, the questions, the report view and the
 * dashboard stay open to every signed-in user. The rules can be edited in Admin › Access rules.
 */
@Component
@Order(5)
public class AccessRulesSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AccessRulesSeeder.class);

    private final AccessRuleService accessRuleService;
    private final AuthorityService authorityService;

    public AccessRulesSeeder(AccessRuleService accessRuleService, AuthorityService authorityService) {
        this.accessRuleService = accessRuleService;
        this.authorityService = authorityService;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            if (!accessRuleService.findAll().isEmpty()) {
                log.info("Access rules already present, skipping");
                return;
            }
            AuthorityDto admin = authorityService.findByName("ADMIN").orElse(null);
            if (admin == null) {
                log.warn("No ADMIN role found; admin routes are left unrestricted");
                return;
            }
            int priority = 1;
            // Public User Manager links must stay reachable before the broad um/ rule below.
            save(priority++, "um/users/register", AuthorizationType.UNRESTRICTED, null, "Registration links are public");
            save(priority++, "um/users/password-reset", AuthorizationType.UNRESTRICTED, null, "Password reset links are public");
            save(priority++, "um/profile", AuthorizationType.ALL_LOGGED, null, "Account settings for everyone");
            save(priority++, "um/", AuthorizationType.ANY_OF, admin, "User administration is for admins");
            save(priority++, "pm/", AuthorizationType.ANY_OF, admin, "Scheduled reports are managed by admins");
            save(priority++, "data-query/admin", AuthorizationType.ANY_OF, admin, "Query and dashboard editing is for admins");
            save(priority, "data-query/report-designer", AuthorizationType.ANY_OF, admin, "Report design is for admins");
            log.info("Created {} access rules restricting the admin views to ADMIN", priority);
        } catch (RuntimeException e) {
            log.warn("Could not create the access rules", e);
        }
    }

    private void save(int priority, String prefix, AuthorizationType type, AuthorityDto role, String description) {
        AccessRuleDto rule = new AccessRuleDto();
        rule.setPriority(priority);
        rule.setType(RuleType.STARTS_WITH);
        rule.setUrlRegexPattern(prefix);
        rule.setDescription(description);
        rule.setConsiderQueryParameters(false);
        rule.setEnabled(true);
        rule.setAuthorizationType(type);
        Set<AuthorityDto> roles = new HashSet<>();
        if (role != null) {
            roles.add(role);
        }
        rule.setRoles(roles);
        rule.setSpecificViews(new HashSet<>());
        accessRuleService.save(rule);
    }
}
