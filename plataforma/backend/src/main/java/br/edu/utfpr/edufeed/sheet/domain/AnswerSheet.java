package br.edu.utfpr.edufeed.sheet.domain;

import java.time.Instant;

import br.edu.utfpr.edufeed.assessment.domain.Assessment;
import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.classroom.domain.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "answer_sheet")
public class AnswerSheet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id", nullable = false)
    private Assessment assessment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private UploadBatch batch;

    @Column(name = "image_key", nullable = false, length = 64)
    private String imageKey;

    @Column(name = "image_mime", nullable = false, length = 30)
    private String imageMime;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private AnswerSheetStatus status = AnswerSheetStatus.QUEUED;

    @Column(nullable = false)
    private int attempts = 0;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt;

    @Column(name = "processing_started_at")
    private Instant processingStartedAt;

    @Column(name = "last_error", columnDefinition = "text")
    private String lastError;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id")
    private Student student;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "ra_final", length = 7, columnDefinition = "char(7)")
    private String raFinal;

    @Column
    private Integer score;

    @Column(name = "feedback_attempts", nullable = false)
    private int feedbackAttempts = 0;

    @Column(name = "feedback_next_attempt_at")
    private Instant feedbackNextAttemptAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private AppUser reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AnswerSheet() {
    }

    public AnswerSheet(
            Assessment assessment,
            UploadBatch batch,
            String imageKey,
            String imageMime,
            String originalFilename,
            Instant createdAt) {
        this.assessment = assessment;
        this.batch = batch;
        this.imageKey = imageKey;
        this.imageMime = imageMime;
        this.originalFilename = sanitizeFilename(originalFilename);
        this.status = AnswerSheetStatus.QUEUED;
        this.attempts = 0;
        this.nextAttemptAt = createdAt;
        this.createdAt = createdAt;
    }

    @PrePersist
    void ensureTimestamps() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        if (this.nextAttemptAt == null) {
            this.nextAttemptAt = this.createdAt;
        }
    }

    public void markProcessing(Instant startedAt) {
        this.status = AnswerSheetStatus.PROCESSING;
        this.processingStartedAt = startedAt;
    }

    public void deferForQuota(Instant availableAt) {
        this.status = this.attempts > 0 ? AnswerSheetStatus.UNAVAILABLE : AnswerSheetStatus.QUEUED;
        this.nextAttemptAt = availableAt;
        this.processingStartedAt = null;
    }

    public void markUnavailable(int attemptNumber, Instant nextAttemptAt, String safeMessage) {
        this.attempts = attemptNumber;
        this.status = AnswerSheetStatus.UNAVAILABLE;
        this.nextAttemptAt = nextAttemptAt;
        this.lastError = truncate(safeMessage, 500);
        this.processingStartedAt = null;
    }

    public void markFailed(int attemptNumber, String safeMessage) {
        this.attempts = attemptNumber;
        this.status = AnswerSheetStatus.FAILED;
        this.lastError = truncate(safeMessage, 500);
        this.processingStartedAt = null;
    }

    public void markAwaitingReview(int attemptNumber, Student matchedStudent) {
        this.attempts = attemptNumber;
        this.student = matchedStudent;
        this.status = AnswerSheetStatus.AWAITING_REVIEW;
        this.lastError = null;
        this.processingStartedAt = null;
    }

    public void assignReviewedStudent(Student student) {
        this.student = student;
        this.raFinal = student != null ? student.getRa() : null;
    }

    public void revertReviewedToAwaitingReview() {
        if (this.status == AnswerSheetStatus.REVIEWED) {
            this.status = AnswerSheetStatus.AWAITING_REVIEW;
            this.reviewedBy = null;
            this.reviewedAt = null;
        }
    }

    public void markReviewed(AppUser teacher, String raFinal, Instant reviewedAt) {
        this.status = AnswerSheetStatus.REVIEWED;
        this.raFinal = raFinal;
        this.reviewedBy = teacher;
        this.reviewedAt = reviewedAt;
    }

    public void publish(Instant publishedAt) {
        if (this.status != AnswerSheetStatus.REVIEWED) {
            throw new IllegalStateException("Somente folhas REVIEWED podem ser publicadas.");
        }
        this.status = AnswerSheetStatus.PUBLISHED;
        this.publishedAt = publishedAt;
    }

    public void unpublish() {
        if (this.status != AnswerSheetStatus.PUBLISHED) {
            throw new IllegalStateException("Somente folhas PUBLISHED podem ser despublicadas.");
        }
        this.status = AnswerSheetStatus.AWAITING_REVIEW;
        this.publishedAt = null;
        this.reviewedBy = null;
        this.reviewedAt = null;
    }

    public void requeue(Instant now) {
        this.status = AnswerSheetStatus.QUEUED;
        this.attempts = 0;
        this.nextAttemptAt = now;
        this.lastError = null;
        this.processingStartedAt = null;
        this.score = null;
        this.feedbackAttempts = 0;
        this.feedbackNextAttemptAt = null;
        if (this.raFinal == null) {
            this.student = null;
        }
    }

    public void scheduleFeedbackRetry(int feedbackAttemptNumber, Instant nextAttemptAt) {
        this.feedbackAttempts = feedbackAttemptNumber;
        this.feedbackNextAttemptAt = nextAttemptAt;
    }

    public void completeFeedbackGeneration(int feedbackAttemptNumber) {
        this.feedbackAttempts = feedbackAttemptNumber;
        this.feedbackNextAttemptAt = null;
    }

    public void clearFeedbackRetrySchedule() {
        this.feedbackNextAttemptAt = null;
    }

    public void recoverFromStuckProcessing(Instant now) {
        this.status = AnswerSheetStatus.QUEUED;
        this.nextAttemptAt = now;
        this.processingStartedAt = null;
    }

    private static String sanitizeFilename(String raw) {
        if (raw == null || raw.isBlank()) {
            return "folha";
        }
        String trimmed = raw.trim().replace('\\', '/');
        int slash = trimmed.lastIndexOf('/');
        String base = slash >= 0 ? trimmed.substring(slash + 1) : trimmed;
        if (base.isEmpty()) {
            return "folha";
        }
        return truncate(base, 255);
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    public Long getId() {
        return id;
    }

    public Assessment getAssessment() {
        return assessment;
    }

    public UploadBatch getBatch() {
        return batch;
    }

    public String getImageKey() {
        return imageKey;
    }

    public String getImageMime() {
        return imageMime;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public AnswerSheetStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    public Instant getProcessingStartedAt() {
        return processingStartedAt;
    }

    public String getLastError() {
        return lastError;
    }

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    public String getRaFinal() {
        return raFinal;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    public int getFeedbackAttempts() {
        return feedbackAttempts;
    }

    public Instant getFeedbackNextAttemptAt() {
        return feedbackNextAttemptAt;
    }

    public AppUser getReviewedBy() {
        return reviewedBy;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
