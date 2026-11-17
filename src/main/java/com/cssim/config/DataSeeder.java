package com.cssim.config;

import java.security.SecureRandom;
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
 * yet. Existing labs are left alone, so an administrator's edits survive a restart, except
 * for a few narrow migrations: the picture lesson's scenarios are replaced with the merged
 * catalogue list and the retired "Which Picture Was Generated?" lab is removed, the phone
 * lesson gains catalogue scenarios whose titles are not stored yet, and the video lesson's
 * Judge Judy question records that its file is not confirmed footage of her.
 */
@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private static final String PICTURE_LAB_TITLE = "Spotting AI-Generated Pictures";

    private static final String RETIRED_PICTURE_LAB_TITLE = "Which Picture Was Generated?";

    private static final String PHONE_LAB_TITLE = "AI Voice and Phone Scams";

    /** Description stored before the two text-bot questions were added to the phone lesson. */
    private static final String PREVIOUS_PHONE_DESCRIPTION =
            "Decide what to do when a call sounds like someone you trust. A convincing voice is not proof "
                    + "of who is calling, and a bot does not need to sound clumsy to be a scam.";

    /** Description stored before the single-picture and side-by-side questions were one lesson. */
    private static final String PREVIOUS_PICTURE_DESCRIPTION =
            "Look at the details of a picture and decide whether it is a real photograph or something a "
                    + "model invented. A missing glitch does not prove a picture is real.";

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
        mergePictureLesson();
        backfillTopicsAndDifficulty();
        backfillMedia();
        replaceMediaSrc("/media/ai-judge-judy.mp4", "/media/ai-judge-judy-2.mp4");
        clarifyJudgeJudyFootage();
        appendPhoneScenarios();
    }

    /**
     * Replaces the picture lesson with the merged catalogue questions, and deletes the
     * retired side-by-side lab if it is still stored.
     *
     * <p>{@link #seedLabs()} inserts a lab only when its title is missing, and
     * {@link #backfillMedia()} only fills a scenario that has no media yet. Neither can
     * turn the stored five-question picture lab into the ten-question list, or remove
     * "Which Picture Was Generated?". This does only those two things, matched by exact
     * title. Every other lab is left untouched. Once the picture lab already holds the
     * merged questions, later starts do not rewrite it, so an edit made after the merge
     * survives.
     */
    private void mergePictureLesson() {
        LabContent.all().stream()
                .filter(seed -> PICTURE_LAB_TITLE.equals(seed.lab().getTitle()))
                .findFirst()
                .ifPresent(this::replacePictureScenariosIfNeeded);

        List<Lab> retired = labRepository.findAll().stream()
                .filter(lab -> RETIRED_PICTURE_LAB_TITLE.equals(lab.getTitle()))
                .toList();
        if (retired.isEmpty()) {
            log.info("Lab \"{}\" is already absent", RETIRED_PICTURE_LAB_TITLE);
            return;
        }
        for (Lab lab : retired) {
            scenarioRepository.deleteByLabId(lab.getId());
            labRepository.delete(lab);
            log.info("Removed lab \"{}\"", lab.getTitle());
        }
    }

    private void replacePictureScenariosIfNeeded(SeedLab seed) {
        List<Lab> storedLabs = labRepository.findAll().stream()
                .filter(lab -> PICTURE_LAB_TITLE.equals(lab.getTitle()))
                .toList();
        if (storedLabs.isEmpty()) {
            log.info("Lab \"{}\" is not stored yet", PICTURE_LAB_TITLE);
            return;
        }

        for (Lab lab : storedLabs) {
            List<Scenario> stored = scenarioRepository.findByLabIdOrderByOrderIndexAsc(lab.getId());
            if (sameQuestionList(stored, seed.scenarios())) {
                if (PREVIOUS_PICTURE_DESCRIPTION.equals(lab.getDescription())) {
                    lab.setDescription(seed.lab().getDescription());
                    labRepository.save(lab);
                    log.info("Updated description on picture lab \"{}\"", PICTURE_LAB_TITLE);
                }
                log.info("Picture lab \"{}\" already has the merged {}-question list",
                        PICTURE_LAB_TITLE, seed.scenarios().size());
                continue;
            }

            if (!seed.lab().getDescription().equals(lab.getDescription())) {
                lab.setDescription(seed.lab().getDescription());
                labRepository.save(lab);
            }
            scenarioRepository.deleteByLabId(lab.getId());
            List<Scenario> replacements = new ArrayList<>();
            for (Scenario authored : seed.scenarios()) {
                replacements.add(copyScenario(authored, lab.getId()));
            }
            scenarioRepository.saveAll(replacements);
            log.info("Updated picture lab \"{}\": replaced {} scenarios with the merged {}-question list",
                    PICTURE_LAB_TITLE, stored.size(), replacements.size());
        }
    }

    private boolean sameQuestionList(List<Scenario> stored, List<Scenario> authored) {
        if (stored.size() != authored.size()) {
            return false;
        }
        for (int i = 0; i < stored.size(); i++) {
            Scenario left = stored.get(i);
            Scenario right = authored.get(i);
            if (left.getOrderIndex() != right.getOrderIndex() || !left.getTitle().equals(right.getTitle())) {
                return false;
            }
            if (!mediaSrcs(left).equals(mediaSrcs(right))) {
                return false;
            }
        }
        return true;
    }

    private List<String> mediaSrcs(Scenario scenario) {
        if (scenario.getEvidence() == null) {
            return List.of();
        }
        return scenario.getEvidence().stream()
                .map(item -> item.getMediaSrc() == null ? "" : item.getMediaSrc())
                .toList();
    }

    private Scenario copyScenario(Scenario source, String labId) {
        Scenario copy = new Scenario();
        copy.setLabId(labId);
        copy.setOrderIndex(source.getOrderIndex());
        copy.setDifficulty(source.getDifficulty());
        copy.setType(source.getType());
        copy.setTitle(source.getTitle());
        copy.setScenarioText(source.getScenarioText());
        copy.setExplanation(source.getExplanation());
        copy.setPoints(source.getPoints());
        List<EvidenceItem> evidence = source.getEvidence() == null ? List.of() : source.getEvidence();
        copy.setEvidence(evidence.stream().map(this::copyEvidence).toList());
        List<AnswerOption> options = source.getOptions() == null ? List.of() : source.getOptions();
        copy.setOptions(options.stream()
                .map(option -> new AnswerOption(option.getId(), option.getText(), option.isCorrect()))
                .toList());
        return copy;
    }

    /**
     * Appends phone-lesson scenarios that are in the catalogue but not stored yet.
     *
     * <p>{@link #seedLabs()} inserts a lab only when its title is missing, so it cannot add
     * questions to "AI Voice and Phone Scams" once that lab exists. This matches that lab by
     * exact title and adds a catalogue scenario only when its title is absent. Stored phone
     * scenarios are not deleted or rewritten, including ones that already have media. The
     * description is replaced only while it is still the wording from before the text bots.
     */
    private void appendPhoneScenarios() {
        LabContent.all().stream()
                .filter(seed -> PHONE_LAB_TITLE.equals(seed.lab().getTitle()))
                .findFirst()
                .ifPresent(this::appendMissingPhoneScenarios);
    }

    private void appendMissingPhoneScenarios(SeedLab seed) {
        List<Lab> storedLabs = labRepository.findAll().stream()
                .filter(lab -> PHONE_LAB_TITLE.equals(lab.getTitle()))
                .toList();
        if (storedLabs.isEmpty()) {
            log.info("Lab \"{}\" is not stored yet", PHONE_LAB_TITLE);
            return;
        }

        for (Lab lab : storedLabs) {
            if (PREVIOUS_PHONE_DESCRIPTION.equals(lab.getDescription())) {
                lab.setDescription(seed.lab().getDescription());
                labRepository.save(lab);
                log.info("Updated description on phone lab \"{}\"", PHONE_LAB_TITLE);
            }

            Set<String> storedTitles = scenarioRepository.findByLabIdOrderByOrderIndexAsc(lab.getId()).stream()
                    .map(Scenario::getTitle)
                    .collect(Collectors.toSet());
            List<Scenario> additions = new ArrayList<>();
            for (Scenario authored : seed.scenarios()) {
                if (storedTitles.contains(authored.getTitle())) {
                    continue;
                }
                additions.add(copyScenario(authored, lab.getId()));
            }
            if (additions.isEmpty()) {
                log.info("Phone lab \"{}\" already has the catalogue scenario titles", PHONE_LAB_TITLE);
                continue;
            }
            scenarioRepository.saveAll(additions);
            log.info("Appended {} scenarios to phone lab \"{}\": {}",
                    additions.size(), PHONE_LAB_TITLE,
                    additions.stream().map(Scenario::getTitle).toList());
        }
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

    /**
     * Records that the video lesson's settlement clip is not confirmed Judge Judy footage.
     *
     * <p>Runs while that question still has the older wording, or while it points at a public
     * upload that is not her. Once the disclaimer is stored, later starts leave the question
     * alone, including any edit made after that.
     */
    private void clarifyJudgeJudyFootage() {
        LabContent.all().stream()
                .filter(seed -> "Spotting AI Videos and Ads".equals(seed.lab().getTitle()))
                .findFirst()
                .ifPresent(seed -> {
                    Scenario authored = seed.scenarios().stream()
                            .filter(scenario -> scenario.getOrderIndex() == 4)
                            .findFirst()
                            .orElse(null);
                    if (authored == null) {
                        return;
                    }
                    for (Lab lab : labRepository.findAll()) {
                        if (!"Spotting AI Videos and Ads".equals(lab.getTitle())) {
                            continue;
                        }
                        for (Scenario stored : scenarioRepository.findByLabIdOrderByOrderIndexAsc(lab.getId())) {
                            if (!needsJudgeJudyClarification(stored)) {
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
                            log.info("Noted that the settlement clip is not confirmed Judge Judy footage");
                        }
                    }
                });
    }

    private boolean needsJudgeJudyClarification(Scenario stored) {
        if (stored.getOrderIndex() != 4) {
            return false;
        }
        String explanation = stored.getExplanation() == null ? "" : stored.getExplanation();
        if (explanation.contains("not confirmed Judge Judy footage")) {
            return false;
        }
        boolean knownClip = stored.getEvidence().stream().anyMatch(item -> {
            String src = item.getMediaSrc();
            return "/media/ai-judge-judy-2.mp4".equals(src)
                    || "/media/ai-judge-judy.mp4".equals(src)
                    || "Wo_MzGbyN8M".equals(src);
        });
        String title = stored.getTitle() == null ? "" : stored.getTitle();
        boolean knownTitle = title.contains("Judge Judy");
        return knownClip || knownTitle;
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
