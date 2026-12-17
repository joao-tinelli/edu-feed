package br.edu.utfpr.edufeed.reading.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import br.edu.utfpr.edufeed.assessment.domain.Question;
import br.edu.utfpr.edufeed.assessment.repository.AssessmentRepository;
import br.edu.utfpr.edufeed.assessment.repository.QuestionRepository;
import br.edu.utfpr.edufeed.common.config.LayoutSpec;
import br.edu.utfpr.edufeed.feedback.repository.QuestionFeedbackRepository;
import br.edu.utfpr.edufeed.reading.domain.Mark;
import br.edu.utfpr.edufeed.reading.domain.Reading;
import br.edu.utfpr.edufeed.reading.domain.ReadingAnswer;
import br.edu.utfpr.edufeed.review.domain.ReviewFlag;
import br.edu.utfpr.edufeed.review.domain.ReviewFlagType;
import br.edu.utfpr.edufeed.review.repository.ReviewFlagRepository;
import br.edu.utfpr.edufeed.review.service.ReadingFlagEvaluator;
import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;
import br.edu.utfpr.edufeed.sheet.domain.SheetAnswer;
import br.edu.utfpr.edufeed.sheet.repository.AnswerSheetRepository;
import br.edu.utfpr.edufeed.sheet.repository.SheetAnswerRepository;
import br.edu.utfpr.edufeed.sheet.service.SheetPostReadingHook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consolida o resultado de uma leitura do VLM na folha de respostas:
 * grava as 10 {@link SheetAnswer} vigentes (fonte {@code VLM}), calcula a nota 0–10 e
 * gera/reconcilia os {@link ReviewFlag} da folha e de duplicidade de RA na avaliação (Spec 14).
 */
@Service
@Order(10)
public class SheetReadingConsolidationService implements SheetPostReadingHook {

    private final AssessmentRepository assessmentRepository;
    private final QuestionRepository questionRepository;
    private final AnswerSheetRepository sheetRepository;
    private final SheetAnswerRepository sheetAnswerRepository;
    private final ReviewFlagRepository reviewFlagRepository;
    private final QuestionFeedbackRepository questionFeedbackRepository;
    private final ScoreCalculator scoreCalculator;
    private final LayoutSpec layoutSpec;
    private final Clock clock;
    private final BigDecimal confidenceThreshold;

    public SheetReadingConsolidationService(
            AssessmentRepository assessmentRepository,
            QuestionRepository questionRepository,
            AnswerSheetRepository sheetRepository,
            SheetAnswerRepository sheetAnswerRepository,
            ReviewFlagRepository reviewFlagRepository,
            QuestionFeedbackRepository questionFeedbackRepository,
            ScoreCalculator scoreCalculator,
            LayoutSpec layoutSpec,
            Clock clock,
            @Value("${edufeed.review.confidence-threshold:0.70}") BigDecimal confidenceThreshold) {
        this.assessmentRepository = assessmentRepository;
        this.questionRepository = questionRepository;
        this.sheetRepository = sheetRepository;
        this.sheetAnswerRepository = sheetAnswerRepository;
        this.reviewFlagRepository = reviewFlagRepository;
        this.questionFeedbackRepository = questionFeedbackRepository;
        this.scoreCalculator = scoreCalculator;
        this.layoutSpec = layoutSpec;
        this.clock = clock;
        this.confidenceThreshold = confidenceThreshold;
    }

    @Override
    @Transactional
    public void afterReading(AnswerSheet sheet, Reading reading) {
        Long assessmentId = sheet.getAssessment().getId();
        assessmentRepository.findByIdForUpdate(assessmentId);

        if (!reading.isJsonValid()) {
            sheet.setStudent(null);
        }

        Instant now = clock.instant();
        List<SheetAnswer> sheetAnswers = upsertVlmSheetAnswers(sheet, reading, now);

        List<Question> questions = questionRepository.findAllByAssessmentIdOrderByNumberAsc(assessmentId);
        int score = scoreCalculator.calculateScore(questions, sheetAnswers);
        sheet.setScore(score);
        sheetRepository.flush();

        reviewFlagRepository.deleteAllByAnswerSheetId(sheet.getId());
        reviewFlagRepository.flush();

        List<AnswerSheet> assessmentSheets = sheetRepository.findAllByAssessmentIdWithStudentOrderByLatest(assessmentId);
        Set<Long> duplicateSheetIds = findDuplicateStudentSheetIds(assessmentSheets);

        boolean studentAssociated = sheet.getStudent() != null;
        boolean duplicateInAssessment = duplicateSheetIds.contains(sheet.getId());

        List<ReadingFlagEvaluator.FlagSpec> specs = ReadingFlagEvaluator.evaluate(
                reading,
                studentAssociated,
                duplicateInAssessment,
                confidenceThreshold);

        for (ReadingFlagEvaluator.FlagSpec spec : specs) {
            reviewFlagRepository.save(new ReviewFlag(sheet, spec.type(), spec.questionNumber(), now));
        }
        reviewFlagRepository.flush();

        syncAssessmentDuplicateFlags(assessmentId, assessmentSheets, duplicateSheetIds, now);
    }

    @Transactional
    public void clearConsolidationAndReconcileOnRequeue(AnswerSheet sheet) {
        Long assessmentId = sheet.getAssessment().getId();
        assessmentRepository.findByIdForUpdate(assessmentId);

        sheetAnswerRepository.deleteAllByAnswerSheetId(sheet.getId());
        questionFeedbackRepository.deleteAllByAnswerSheetId(sheet.getId());
        reviewFlagRepository.deleteAllByAnswerSheetId(sheet.getId());
        sheetRepository.flush();
        questionFeedbackRepository.flush();
        reviewFlagRepository.flush();

        reconcileAssessmentDuplicateFlags(assessmentId, clock.instant());
    }

    @Transactional
    public void reconcileAssessmentDuplicateFlags(Long assessmentId, Instant now) {
        assessmentRepository.findByIdForUpdate(assessmentId);
        List<AnswerSheet> assessmentSheets = sheetRepository.findAllByAssessmentIdWithStudentOrderByLatest(assessmentId);
        Set<Long> duplicateSheetIds = findDuplicateStudentSheetIds(assessmentSheets);
        syncAssessmentDuplicateFlags(assessmentId, assessmentSheets, duplicateSheetIds, now);
    }

    private List<SheetAnswer> upsertVlmSheetAnswers(AnswerSheet sheet, Reading reading, Instant now) {
        int numQuestions = layoutSpec.questionCount();
        Map<Integer, Mark> targetMarks = new HashMap<>(numQuestions);
        if (reading.isJsonValid()) {
            for (ReadingAnswer ans : reading.getAnswers()) {
                targetMarks.put(ans.getQuestionNumber(), ans.getMark());
            }
        }

        Map<Integer, SheetAnswer> existingByNumber = sheetAnswerRepository
                .findAllByAnswerSheetIdOrderByQuestionNumberAsc(sheet.getId())
                .stream()
                .collect(Collectors.toMap(SheetAnswer::getQuestionNumber, Function.identity()));

        List<SheetAnswer> result = new ArrayList<>(numQuestions);
        for (int q = 1; q <= numQuestions; q++) {
            Mark mark = reading.isJsonValid()
                    ? targetMarks.getOrDefault(q, Mark.ILLEGIBLE)
                    : Mark.ILLEGIBLE;
            SheetAnswer existing = existingByNumber.get(q);
            if (existing != null) {
                existing.replaceFromVlm(mark, now);
                result.add(existing);
            } else {
                result.add(sheetAnswerRepository.save(SheetAnswer.fromVlm(sheet, q, mark, now)));
            }
        }
        sheetAnswerRepository.flush();
        return result;
    }

    private static Set<Long> findDuplicateStudentSheetIds(List<AnswerSheet> assessmentSheets) {
        Map<Long, List<Long>> sheetIdsByStudent = new HashMap<>();
        for (AnswerSheet s : assessmentSheets) {
            if (s.getStudent() != null && s.getStudent().getId() != null) {
                sheetIdsByStudent
                        .computeIfAbsent(s.getStudent().getId(), k -> new ArrayList<>())
                        .add(s.getId());
            }
        }
        Set<Long> duplicateSheetIds = new HashSet<>();
        for (List<Long> ids : sheetIdsByStudent.values()) {
            if (ids.size() > 1) {
                duplicateSheetIds.addAll(ids);
            }
        }
        return duplicateSheetIds;
    }

    private void syncAssessmentDuplicateFlags(
            Long assessmentId,
            List<AnswerSheet> assessmentSheets,
            Set<Long> duplicateSheetIds,
            Instant now) {
        List<ReviewFlag> existingDupFlags = reviewFlagRepository.findSheetLevelFlagsByAssessmentIdAndType(
                assessmentId,
                ReviewFlagType.RA_DUPLICATE);
        Map<Long, ReviewFlag> existingBySheetId = existingDupFlags.stream()
                .collect(Collectors.toMap(f -> f.getAnswerSheet().getId(), Function.identity()));

        for (ReviewFlag existing : existingDupFlags) {
            if (!duplicateSheetIds.contains(existing.getAnswerSheet().getId())) {
                reviewFlagRepository.delete(existing);
            } else if (existing.isResolved()) {
                existing.setResolved(false);
            }
        }

        for (AnswerSheet candidate : assessmentSheets) {
            if (duplicateSheetIds.contains(candidate.getId())
                    && !existingBySheetId.containsKey(candidate.getId())) {
                reviewFlagRepository.save(new ReviewFlag(candidate, ReviewFlagType.RA_DUPLICATE, null, now));
            }
        }
        reviewFlagRepository.flush();
    }
}
