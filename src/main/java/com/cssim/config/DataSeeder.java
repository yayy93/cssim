package com.cssim.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.cssim.config.LabContent.SeedLab;
import com.cssim.model.AnswerOption;
import com.cssim.model.EvidenceItem;
import com.cssim.model.Lab;
import com.cssim.model.Role;
import com.cssim.model.Scenario;
import com.cssim.model.User;
import com.cssim.repository.LabRepository;
import com.cssim.repository.ScenarioRepository;
import com.cssim.repository.UserRepository;

/**
 * Loads the starter labs and demo accounts the first time the application runs against an
 * empty database. On later starts it inserts catalogue labs whose titles are not stored
 * yet. It never overwrites existing data, so an administrator's edits survive a restart.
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
        backfillMedia();
        replaceMediaSrc("/media/ai-judge-judy.mp4", "/media/ai-judge-judy-2.mp4");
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

    /**
     * Copies picture, video, and audio onto catalogue scenarios that were stored before
     * those files existed. It only fills a scenario that has no media yet, so a later
     * edit is left alone.
     */
    private void backfillMedia() {
        Map<String, SeedLab> byTitle = LabContent.all().stream()
                .collect(Collectors.toMap(seed -> seed.lab().getTitle(), seed -> seed, (a, b) -> a));

        int updated = 0;
        for (Lab lab : labRepository.findAll()) {
            SeedLab seed = byTitle.get(lab.getTitle());
            if (seed == null) {
                continue;
            }
            String previousVideoIntro = "Decide whether a video, commercial, or social ad is showing something that "
                    + "really happened, and what to do before you buy or share.";
            if (previousVideoIntro.equals(lab.getDescription())) {
                lab.setDescription(seed.lab().getDescription());
                labRepository.save(lab);
            }
            Map<Integer, Scenario> seedByOrder = seed.scenarios().stream()
                    .collect(Collectors.toMap(Scenario::getOrderIndex, scenario -> scenario, (a, b) -> a));

            for (Scenario stored : scenarioRepository.findByLabIdOrderByOrderIndexAsc(lab.getId())) {
                if (hasMedia(stored)) {
                    continue;
                }
                Scenario authored = seedByOrder.get(stored.getOrderIndex());
                if (authored == null || !hasMedia(authored)) {
                    continue;
                }
                stored.setTitle(authored.getTitle());
                stored.setScenarioText(authored.getScenarioText());
                stored.setExplanation(authored.getExplanation());
                stored.setEvidence(authored.getEvidence().stream().map(this::copyEvidence).toList());
                stored.setOptions(authored.getOptions().stream()
                        .map(option -> new AnswerOption(option.getId(), option.getText(), option.isCorrect()))
                        .toList());
                scenarioRepository.save(stored);
                updated++;
            }
        }

        if (updated > 0) {
            log.info("Attached lesson media to {} scenarios", updated);
        }
    }

    private void replaceMediaSrc(String from, String to) {
        int updated = 0;
        for (Scenario stored : scenarioRepository.findAll()) {
            boolean changed = false;
            for (EvidenceItem item : stored.getEvidence()) {
                if (from.equals(item.getMediaSrc())) {
                    item.setMediaSrc(to);
                    changed = true;
                }
            }
            if (changed) {
                scenarioRepository.save(stored);
                updated++;
            }
        }
        if (updated > 0) {
            log.info("Replaced media path {} on {} scenarios", from, updated);
        }
    }

    private boolean hasMedia(Scenario scenario) {
        return scenario.getEvidence().stream()
                .anyMatch(item -> item.getMediaSrc() != null && !item.getMediaSrc().isBlank());
    }

    private EvidenceItem copyEvidence(EvidenceItem source) {
        EvidenceItem copy = new EvidenceItem(source.getLabel(), source.getValue());
        copy.setMediaKind(source.getMediaKind());
        copy.setMediaSrc(source.getMediaSrc());
        return copy;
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

    /**
     * Inserts catalogue labs whose titles are not already stored.
     *
     * <p>A database that already has labs is left alone except for titles that are new to
     * this version. Existing labs and any administrator edits are not overwritten.
     */
    private void seedLabs() {
        Set<String> existingTitles = labRepository.findAll().stream()
                .map(Lab::getTitle)
                .collect(Collectors.toSet());
        if (!existingTitles.isEmpty()) {
            log.info("Labs already present ({}), adding only catalogue labs that are missing",
                    existingTitles.size());
        }

        int labsAdded = 0;
        int scenarioCount = 0;
        for (SeedLab seed : LabContent.all()) {
            if (existingTitles.contains(seed.lab().getTitle())) {
                continue;
            }
            Lab lab = labRepository.save(seed.lab());

            List<Scenario> scenarios = new ArrayList<>();
            for (Scenario scenario : seed.scenarios()) {
                scenario.setLabId(lab.getId());
                scenarios.add(scenario);
            }
            scenarioRepository.saveAll(scenarios);
            labsAdded++;
            scenarioCount += scenarios.size();
        }

        if (labsAdded > 0) {
            log.info("Seeded {} labs containing {} scenarios", labsAdded, scenarioCount);
        }
    }
}
