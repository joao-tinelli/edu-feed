package br.edu.utfpr.edufeed.assessment.service;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import br.edu.utfpr.edufeed.assessment.domain.Assessment;
import br.edu.utfpr.edufeed.assessment.domain.AssessmentStatus;
import br.edu.utfpr.edufeed.assessment.domain.Option;
import br.edu.utfpr.edufeed.assessment.domain.Question;
import br.edu.utfpr.edufeed.assessment.repository.AssessmentRepository;
import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.auth.domain.Role;
import br.edu.utfpr.edufeed.auth.repository.AppUserRepository;
import br.edu.utfpr.edufeed.classroom.domain.Classroom;
import br.edu.utfpr.edufeed.classroom.repository.ClassroomRepository;
import br.edu.utfpr.edufeed.common.config.LayoutSpec;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carrega a turma de demonstração e a avaliação de {@code fixtures/avaliacao_ficticia_v1.json}
 * já marcada como {@code READY} com 50 justificativas aprovadas (CA-12.5).
 */
@Service
public class AssessmentSeedService {

    public static final String SEED_CLASSROOM_NAME = "Algoritmos e Estruturas de Dados";
    public static final String SEED_CLASSROOM_TERM = "2027/1";
    private static final String FICTIONAL_FIXTURE_PATH = "fixtures/avaliacao_ficticia_v1.json";

    private static final Logger log = LoggerFactory.getLogger(AssessmentSeedService.class);

    private final AppUserRepository userRepository;
    private final ClassroomRepository classroomRepository;
    private final AssessmentRepository assessmentRepository;
    private final LayoutSpec layoutSpec;
    private final AssessmentCompletenessValidator completenessValidator;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final String seedTeacherEmail;
    private final String seedTeacherPassword;

    public AssessmentSeedService(
            AppUserRepository userRepository,
            ClassroomRepository classroomRepository,
            AssessmentRepository assessmentRepository,
            LayoutSpec layoutSpec,
            AssessmentCompletenessValidator completenessValidator,
            PasswordEncoder passwordEncoder,
            ObjectMapper objectMapper,
            Clock clock,
            @Value("${edufeed.seed.teacher-email:professor.seed@edufeed.local}") String seedTeacherEmail,
            @Value("${edufeed.seed.teacher-password:}") String seedTeacherPassword) {
        this.userRepository = userRepository;
        this.classroomRepository = classroomRepository;
        this.assessmentRepository = assessmentRepository;
        this.layoutSpec = layoutSpec;
        this.completenessValidator = completenessValidator;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.seedTeacherEmail = seedTeacherEmail.trim().toLowerCase(Locale.ROOT);
        this.seedTeacherPassword = seedTeacherPassword == null ? "" : seedTeacherPassword.trim();
    }

    @Transactional
    public Assessment seedDefaultClassroomAndAssessment() {
        AppUser teacher = userRepository.findByEmail(seedTeacherEmail)
                .orElseGet(() -> {
                    String rawPwd = seedTeacherPassword.isEmpty()
                            ? UUID.randomUUID().toString()
                            : seedTeacherPassword;
                    AppUser created = new AppUser(
                            seedTeacherEmail,
                            passwordEncoder.encode(rawPwd),
                            "Prof. Demonstração (Seed)",
                            Role.TEACHER,
                            clock.instant());
                    return userRepository.save(created);
                });

        Classroom classroom = classroomRepository.findAllByTeacherIdOrderByCreatedAtDescIdDesc(teacher.getId())
                .stream()
                .filter(c -> c.getName().equalsIgnoreCase(SEED_CLASSROOM_NAME)
                        && c.getTerm().equalsIgnoreCase(SEED_CLASSROOM_TERM))
                .findFirst()
                .orElseGet(() -> classroomRepository.save(
                        new Classroom(teacher, SEED_CLASSROOM_NAME, SEED_CLASSROOM_TERM, clock.instant())));

        return seedFictionalAssessmentInClassroom(classroom);
    }

    @Transactional
    public Assessment seedFictionalAssessmentInClassroom(Classroom classroom) {
        JsonNode root = readFictionalFixture();
        String title = root.get("titulo").asText();

        List<Assessment> existing = assessmentRepository.findAllByClassroomIdOrderByCreatedAtDescIdDesc(classroom.getId());
        for (Assessment item : existing) {
            if (item.getTitle().equalsIgnoreCase(title)) {
                return item;
            }
        }

        Assessment assessment = new Assessment(
                classroom,
                title,
                null,
                layoutSpec.layoutVersion(),
                clock.instant());

        for (JsonNode qNode : root.get("questoes")) {
            int number = qNode.get("numero").asInt();
            Question question = new Question(assessment, number);
            question.setStatement(qNode.get("enunciado").asText());
            question.setCorrectOption(qNode.get("correta").asText());

            JsonNode altsNode = qNode.get("alternativas");
            for (String letter : layoutSpec.options()) {
                JsonNode alt = altsNode.get(letter);
                Option option = new Option(question, letter);
                option.applySeedApproved(
                        alt.get("texto").asText(),
                        alt.get("justificativa").asText());
                question.addOption(option);
            }
            assessment.addQuestion(question);
        }

        List<String> missing = completenessValidator.findMissingItems(assessment.getQuestions());
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Fixture de avaliação fictícia está incompleta: " + missing);
        }

        assessment.setStatus(AssessmentStatus.READY);
        Assessment saved = assessmentRepository.saveAndFlush(assessment);
        log.info("Avaliação fictícia de seed criada e marcada como READY (assessmentId={})", saved.getId());
        return saved;
    }

    private JsonNode readFictionalFixture() {
        ClassPathResource resource = new ClassPathResource(FICTIONAL_FIXTURE_PATH);
        try (InputStream in = resource.getInputStream()) {
            return objectMapper.readTree(in);
        } catch (IOException ex) {
            throw new IllegalStateException("Não foi possível ler " + FICTIONAL_FIXTURE_PATH, ex);
        }
    }
}
