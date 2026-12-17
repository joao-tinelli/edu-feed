package br.edu.utfpr.edufeed.sheet.domain;

import java.time.Instant;

import br.edu.utfpr.edufeed.auth.domain.AppUser;
import br.edu.utfpr.edufeed.reading.domain.Mark;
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
@Table(name = "sheet_answer")
public class SheetAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "answer_sheet_id", nullable = false)
    private AnswerSheet answerSheet;

    @Column(name = "question_number", nullable = false)
    private int questionNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private Mark mark;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private AnswerSource source;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private AppUser updatedBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SheetAnswer() {
    }

    public SheetAnswer(
            AnswerSheet answerSheet,
            int questionNumber,
            Mark mark,
            AnswerSource source,
            AppUser updatedBy,
            Instant updatedAt) {
        this.answerSheet = answerSheet;
        this.questionNumber = questionNumber;
        this.mark = mark;
        this.source = source;
        this.updatedBy = updatedBy;
        this.updatedAt = updatedAt;
    }

    public static SheetAnswer fromVlm(AnswerSheet sheet, int questionNumber, Mark mark, Instant now) {
        return new SheetAnswer(sheet, questionNumber, mark, AnswerSource.VLM, null, now);
    }

    @PrePersist
    void ensureTimestamp() {
        if (this.updatedAt == null) {
            this.updatedAt = Instant.now();
        }
    }

    public void replaceFromVlm(Mark mark, Instant now) {
        this.mark = mark;
        this.source = AnswerSource.VLM;
        this.updatedBy = null;
        this.updatedAt = now;
    }

    public void updateFromTeacher(Mark mark, AppUser teacher, Instant now) {
        this.mark = mark;
        this.source = AnswerSource.TEACHER;
        this.updatedBy = teacher;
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

    public Mark getMark() {
        return mark;
    }

    public AnswerSource getSource() {
        return source;
    }

    public AppUser getUpdatedBy() {
        return updatedBy;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
