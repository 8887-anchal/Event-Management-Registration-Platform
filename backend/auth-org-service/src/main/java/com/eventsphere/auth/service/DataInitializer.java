package com.eventsphere.auth.service;

import com.eventsphere.auth.entity.Organization;
import com.eventsphere.auth.repository.OrganizationRepository;
import com.eventsphere.common.security.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds default Platform Administrator and Demo Organization accounts for immediate evaluation.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final OrganizationRepository organizationRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin-email:admin@eventsphere.io}")
    private String adminEmail;

    @Value("${app.seed.admin-password:Admin@123456}")
    private String adminPassword;

    @Value("${app.seed.demo-org-email:demo@techspark.org}")
    private String demoOrgEmail;

    @Value("${app.seed.demo-org-password:DemoOrg@123456}")
    private String demoOrgPassword;

    public DataInitializer(OrganizationRepository organizationRepository, PasswordEncoder passwordEncoder) {
        this.organizationRepository = organizationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (organizationRepository.findByEmailIgnoreCase(adminEmail).isEmpty()) {
            Organization admin = new Organization();
            admin.setName("EventSphere Platform Admin");
            admin.setSlug("platform-admin");
            admin.setEmail(adminEmail.toLowerCase());
            admin.setPhone("+1-800-555-0100");
            admin.setPasswordHash(passwordEncoder.encode(adminPassword));
            admin.setDescription("Platform administrator account for EventSphere governance and moderation.");
            admin.setRole(Role.PLATFORM_ADMIN);
            admin.setActive(true);
            organizationRepository.save(admin);
            log.info("Seeded platform admin account: {}", adminEmail);
        }

        if (organizationRepository.findByEmailIgnoreCase(demoOrgEmail).isEmpty()) {
            Organization demo = new Organization();
            demo.setName("TechSpark Innovation Collective");
            demo.setSlug("techspark-innovation-collective");
            demo.setEmail(demoOrgEmail.toLowerCase());
            demo.setPhone("+91-9876543210");
            demo.setPasswordHash(passwordEncoder.encode(demoOrgPassword));
            demo.setDescription("A student & developer community organizing hackathons, summits, and hands-on workshops.");
            demo.setRole(Role.ORG_ADMIN);
            demo.setActive(true);
            organizationRepository.save(demo);
            log.info("Seeded demo organization account: {}", demoOrgEmail);
        }
    }
}
