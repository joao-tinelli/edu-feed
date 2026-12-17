package br.edu.utfpr.edufeed.review.domain;

import java.time.Instant;

import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;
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
@Table(name = "review_flag")
public class ReviewFlag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "answer_sheet_id", nullable = false)
    private AnswerSheet answerSheet;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private ReviewFlagType type;

    @Column(name = "question_number")
    private Integer questionNumber;

    @Column(nullable = false)
    private boolean resolved = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ReviewFlag() {
    }

    public ReviewFlag(
            AnswerSheet answerSheet,
            ReviewFlagType type,
            Integer questionNumber,
            Instant createdAt) {
        this.answerSheet = answerSheet;
        this.type = type;
        this.questionNumber = questionNumber;
        this.resolved = false;
        this.createdAt = createdAt;
    }

    @PrePersist
    void ensureTimestamp() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public void setResolved(boolean resolved) {
        this.resolved = resolved;
    }

    public Long getId() {
        return id;
    }

    public AnswerSheet getAnswerSheet() {
        return answerSheet;
    }

    public ReviewFlagType getType() {
        return type;
    }

    public Integer getQuestionNumber() {
        return questionNumber;
    }

    public boolean isResolved() {
        return resolved;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
