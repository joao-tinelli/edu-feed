package br.edu.utfpr.edufeed.reading.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import br.edu.utfpr.edufeed.sheet.domain.AnswerSheet;
import br.edu.utfpr.edufeed.vlm.domain.VlmCall;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "reading")
public class Reading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "answer_sheet_id", nullable = false)
    private AnswerSheet answerSheet;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vlm_call_id", nullable = false)
    private VlmCall vlmCall;

    @Column(name = "json_valid", nullable = false)
    private boolean jsonValid;

    @Column(name = "ra_read", columnDefinition = "text")
    private String raRead;

    @Column(name = "ra_format_valid", nullable = false)
    private boolean raFormatValid;

    @Column(name = "ra_confidence", precision = 5, scale = 4)
    private BigDecimal raConfidence;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "reading", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("questionNumber ASC")
    private List<ReadingAnswer> answers = new ArrayList<>();

    protected Reading() {
    }

    public Reading(
            AnswerSheet answerSheet,
            VlmCall vlmCall,
            boolean jsonValid,
            String raRead,
            boolean raFormatValid,
            BigDecimal raConfidence,
            Instant createdAt) {
        this.answerSheet = answerSheet;
        this.vlmCall = vlmCall;
        this.jsonValid = jsonValid;
        this.raRead = raRead;
        this.raFormatValid = raFormatValid;
        this.raConfidence = raConfidence;
        this.createdAt = createdAt;
    }

    @PrePersist
    void ensureTimestamp() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public void addAnswer(ReadingAnswer answer) {
        this.answers.add(answer);
    }

    public Long getId() {
        return id;
    }

    public AnswerSheet getAnswerSheet() {
        return answerSheet;
    }

    public VlmCall getVlmCall() {
        return vlmCall;
    }

    public boolean isJsonValid() {
        return jsonValid;
    }

    public String getRaRead() {
        return raRead;
    }

    public boolean isRaFormatValid() {
        return raFormatValid;
    }

    public BigDecimal getRaConfidence() {
        return raConfidence;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<ReadingAnswer> getAnswers() {
        return answers;
    }
}
