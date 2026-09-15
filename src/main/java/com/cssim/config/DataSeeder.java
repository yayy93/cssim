package com.cssim.config;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.cssim.config.LabContent.SeedLab;
import com.cssim.model.Lab;
import com.cssim.model.Role;
import com.cssim.model.Scenario;
import com.cssim.model.User;
import com.cssim.repository.LabRepository;
import com.cssim.repository.ScenarioRepository;
import com.cssim.repository.UserRepository;

/**
 * Loads the starter labs and demo accounts the first time the application runs against an
 * empty database. It never overwrites existing data, so an administrator's edits survive
 * a restart.
 */
@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;

    private final LabRepository labRepository;

    private final ScenarioRepository scenarioRepository;

    private final PasswordEncoder passwordEncoder;

    private final SeedProperties properties;

    public DataSeeder(UserRepository userRepository, LabRepository labRepository,
            ScenarioRepository scenarioRepository, PasswordEncoder passwordEncoder, SeedProperties properties) {
        this.userRepository = userRepository;
        this.labRepository = labRepository;
        this.scenarioRepository = scenarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        if (!properties.isEnabled()) {
            return;
        }
        seedUsers();
        seedLabs();
    }

    private void seedUsers() {
        createIfAbsent(properties.getAdminUsername(), properties.getAdminEmail(),
                properties.getAdminPassword(), Role.ADMIN);
        createIfAbsent(properties.getStudentUsername(), properties.getStudentEmail(),
                properties.getStudentPassword(), Role.USER);
    }

    private void createIfAbsent(String username, String email, String rawPassword, Role role) {
        if (userRepository.existsByUsername(username)) {
            return;
        }
        userRepository.save(new User(username, email, passwordEncoder.encode(rawPassword), role));
        log.info("Seeded {} account '{}' (password from cssim.seed.* properties - change it before real use)",
                role, username);
    }

    private void seedLabs() {
        if (labRepository.count() > 0) {
            log.info("Labs already present ({}), skipping lab seed", labRepository.count());
            return;
        }

        int scenarioCount = 0;
        for (SeedLab seed : LabContent.all()) {
            Lab lab = labRepository.save(seed.lab());

            List<Scenario> scenarios = new ArrayList<>();
            for (Scenario scenario : seed.scenarios()) {
                scenario.setLabId(lab.getId());
                scenarios.add(scenario);
            }
            scenarioRepository.saveAll(scenarios);
            scenarioCount += scenarios.size();
        }

        log.info("Seeded {} labs containing {} scenarios", LabContent.all().size(), scenarioCount);
    }
}
