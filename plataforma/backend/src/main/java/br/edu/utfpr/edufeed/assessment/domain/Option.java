package br.edu.utfpr.edufeed.assessment.domain;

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
@Table(name = "question_option")
public class Option {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(nullable = false, length = 1)
    private String letter;

    @Column(nullable = false, columnDefinition = "text")
    private String text = "";

    @Column(nullable = false, columnDefinition = "text")
    private String justification = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "justification_status", length = 20)
    private JustificationStatus justificationStatus;

    @Column(name = "draft_vlm_call_id")
    private Long draftVlmCallId;

    protected Option() {
    }

    public Option(Question question, String letter) {
        this.question = question;
        this.letter = letter;
        this.text = "";
        this.justification = "";
    }

    public void applyManualEdit(String newText, String newJustification, boolean correctOptionChanged) {
        this.text = newText == null ? "" : newText.trim();
        String trimmedJustification = newJustification == null ? "" : newJustification.trim();
        if (trimmedJustification.isEmpty()) {
            this.justification = "";
            this.justificationStatus = null;
            this.draftVlmCallId = null;
            return;
        }
        if (!trimmedJustification.equals(this.justification)) {
            this.justification = trimmedJustification;
            this.justificationStatus = null;
            this.draftVlmCallId = null;
            return;
        }
        if (correctOptionChanged && this.justificationStatus == JustificationStatus.APPROVED) {
            this.justificationStatus = null;
        }
    }

    public void applyLlmDraft(String draftJustification, Long vlmCallId) {
        this.justification = draftJustification == null ? "" : draftJustification.trim();
        this.justificationStatus = JustificationStatus.DRAFT_LLM;
        this.draftVlmCallId = vlmCallId;
    }

    public void approveJustification() {
        this.justificationStatus = JustificationStatus.APPROVED;
    }

    public void applySeedApproved(String seedText, String seedJustification) {
        this.text = seedText.trim();
        this.justification = seedJustification.trim();
        this.justificationStatus = JustificationStatus.APPROVED;
        this.draftVlmCallId = null;
    }

    public Long getId() {
        return id;
    }

    public Question getQuestion() {
        return question;
    }

    public String getLetter() {
        return letter;
    }

    public String getText() {
        return text;
    }

    public String getJustification() {
        return justification;
    }

    public JustificationStatus getJustificationStatus() {
        return justificationStatus;
    }

    public Long getDraftVlmCallId() {
        return draftVlmCallId;
    }
}
