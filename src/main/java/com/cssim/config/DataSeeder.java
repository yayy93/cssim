package com.cssim.config;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
        backfillTopicsAndDifficulty();
    }

    /**
     * Fills in metadata added after a database was first seeded.
     *
     * <p>{@link #seedLabs()} deliberately does nothing once labs exist, so that an
     * administrator's edits survive a restart. That rule is right, but it means fields
     * introduced later never reach an existing installation, and an un-tagged catalogue
     * silently degrades the features built on those fields: adaptive questioning falls back
     * to treating everything as beginner, and every topic collapses into its category.
     *
     * <p>This fills only what is still empty, matching on title, so it cannot overwrite a
     * value somebody has deliberately set. It is safe to run on every start, and does
     * nothing at all on a database that is already complete.
     */
    private void backfillTopicsAndDifficulty() {
        Map<String, SeedLab> byTitle = LabContent.all().stream()
                .collect(Collectors.toMap(seed -> seed.lab().getTitle(), seed -> seed, (a, b) -> a));

        int labsTagged = 0;
        int scenariosTagged = 0;

        for (Lab lab : labRepository.findAll()) {
            SeedLab seed = byTitle.get(lab.getTitle());
            if (seed == null) {
                continue;
            }

            if (lab.getTopic() == null || lab.getTopic().isBlank()) {
                lab.setTopic(seed.lab().getTopic());
                labRepository.save(lab);
                labsTagged++;
            }

            Map<Integer, Scenario> seedByOrder = seed.scenarios().stream()
                    .collect(Collectors.toMap(Scenario::getOrderIndex, scenario -> scenario, (a, b) -> a));

            for (Scenario stored : scenarioRepository.findByLabIdOrderByOrderIndexAsc(lab.getId())) {
                if (stored.getDifficulty() != null) {
                    continue;
                }
                Scenario authored = seedByOrder.get(stored.getOrderIndex());
                if (authored == null) {
                    continue;
                }
                stored.setDifficulty(authored.getDifficulty());
                scenarioRepository.save(stored);
                scenariosTagged++;
            }
        }

        if (labsTagged > 0 || scenariosTagged > 0) {
            log.info("Backfilled topic on {} labs and difficulty on {} scenarios", labsTagged, scenariosTagged);
        }
    }

    private void seedUsers() {
        String adminPassword = properties.getAdminPassword();
        if ((adminPassword == null || adminPassword.isBlank())
                && !userRepository.existsByUsername(properties.getAdminUsername())) {
            // A guessable default admin password is a gift to anyone who finds a hosted copy.
            adminPassword = randomPassword();
            log.warn("No CSSIM_ADMIN_PASSWORD set. Admin '{}' was created with this one-time password: {} "
                    + "(set CSSIM_ADMIN_PASSWORD to choose your own)", properties.getAdminUsername(), adminPassword);
        }
        createIfAbsent(properties.getAdminUsername(), properties.getAdminEmail(), adminPassword, Role.ADMIN);
        createIfAbsent(properties.getStudentUsername(), properties.getStudentEmail(),
                properties.getStudentPassword(), Role.USER);
    }

    private static String randomPassword() {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
        SecureRandom random = new SecureRandom();
        StringBuilder password = new StringBuilder();
        for (int i = 0; i < 20; i++) {
            password.append(alphabet.charAt(random.nextInt(alphabet.length())));
        }
        return password.toString();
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
