package br.edu.utfpr.edufeed.feedback.domain;

import java.time.Instant;

import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;
import br.edu.utfpr.edufeed.vlm.domain.VlmCall;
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

@Entity
@Table(name = "question_feedback")
public class QuestionFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "answer_sheet_id", nullable = false)
    private AnswerSheet answerSheet;

    @Column(name = "question_number", nullable = false)
    private int questionNumber;

    @Column(nullable = false, columnDefinition = "text")
    private String paragraph;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private FeedbackSource source;

    @Column(nullable = false)
    private boolean stale = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vlm_call_id")
    private VlmCall vlmCall;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private FeedbackTone tone = FeedbackTone.DEFAULT;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected QuestionFeedback() {
    }

    public QuestionFeedback(
            AnswerSheet answerSheet,
            int questionNumber,
            String paragraph,
            FeedbackSource source,
            boolean stale,
            VlmCall vlmCall,
            FeedbackTone tone,
            Instant updatedAt) {
        this.answerSheet = answerSheet;
        this.questionNumber = questionNumber;
        this.paragraph = paragraph;
        this.source = source;
        this.stale = stale;
        this.vlmCall = vlmCall;
        this.tone = tone == null ? FeedbackTone.DEFAULT : tone;
        this.updatedAt = updatedAt;
    }

    public static QuestionFeedback fromLlm(
            AnswerSheet sheet,
            int questionNumber,
            String paragraph,
            VlmCall vlmCall,
            FeedbackTone tone,
            Instant now) {
        return new QuestionFeedback(
                sheet,
                questionNumber,
                paragraph,
                FeedbackSource.LLM,
                false,
                vlmCall,
                tone,
                now);
    }

    public static QuestionFeedback fromTeacher(
            AnswerSheet sheet,
            int questionNumber,
            String paragraph,
            Instant now) {
        return new QuestionFeedback(
                sheet,
                questionNumber,
                paragraph,
                FeedbackSource.TEACHER,
                false,
                null,
                FeedbackTone.DEFAULT,
                now);
    }

    @PrePersist
    void ensureTimestamp() {
        if (this.updatedAt == null) {
            this.updatedAt = Instant.now();
        }
        if (this.tone == null) {
            this.tone = FeedbackTone.DEFAULT;
        }
    }

    public void replaceFromLlm(String paragraph, VlmCall vlmCall, FeedbackTone tone, Instant now) {
        this.paragraph = paragraph;
        this.source = FeedbackSource.LLM;
        this.stale = false;
        this.vlmCall = vlmCall;
        this.tone = tone == null ? FeedbackTone.DEFAULT : tone;
        this.updatedAt = now;
    }

    public void updateFromTeacher(String paragraph, Instant now) {
        this.paragraph = paragraph;
        this.source = FeedbackSource.TEACHER;
        this.stale = false;
        this.vlmCall = null;
        this.updatedAt = now;
    }

    public void markStale(Instant now) {
        this.stale = true;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public AnswerSheet getAnswerSheet() {
        return answerSheet;
    }

    public int getQuestionNumber() {
        return questionNumber;
    }

    public String getParagraph() {
        return paragraph;
    }

    public FeedbackSource getSource() {
        return source;
    }

    public boolean isStale() {
        return stale;
    }

    public VlmCall getVlmCall() {
        return vlmCall;
    }

    public FeedbackTone getTone() {
        return tone;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
