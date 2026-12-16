package br.edu.utfpr.edufeed.reading.domain;

import java.math.BigDecimal;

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
import jakarta.persistence.Table;

@Entity
@Table(name = "reading_answer")
public class ReadingAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reading_id", nullable = false)
    private Reading reading;

    @Column(name = "question_number", nullable = false)
    private int questionNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private Mark mark;

    @Column(precision = 5, scale = 4)
    private BigDecimal confidence;

    protected ReadingAnswer() {
    }

    public ReadingAnswer(Reading reading, int questionNumber, Mark mark, BigDecimal confidence) {
        this.reading = reading;
        this.questionNumber = questionNumber;
        this.mark = mark;
        this.confidence = confidence;
    }

    public Long getId() {
        return id;
    }

    public Reading getReading() {
        return reading;
    }

    public int getQuestionNumber() {
        return questionNumber;
    }

    public Mark getMark() {
        return mark;
    }

    public BigDecimal getConfidence() {
        return confidence;
    }
}
