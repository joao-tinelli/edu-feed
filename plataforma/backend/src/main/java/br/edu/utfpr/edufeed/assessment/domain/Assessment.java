package br.edu.utfpr.edufeed.assessment.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import br.edu.utfpr.edufeed.classroom.domain.Classroom;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "assessment")
public class Assessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "classroom_id", nullable = false)
    private Classroom classroom;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "applied_on")
    private LocalDate appliedOn;

    @Column(name = "layout_version", nullable = false, length = 10)
    private String layoutVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssessmentStatus status = AssessmentStatus.DRAFT;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "assessment", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("number ASC")
    private List<Question> questions = new ArrayList<>();

    protected Assessment() {
    }

    public Assessment(
            Classroom classroom,
            String title,
            LocalDate appliedOn,
            String layoutVersion,
            Instant createdAt) {
        this.classroom = classroom;
        this.title = title.trim();
        this.appliedOn = appliedOn;
        this.layoutVersion = layoutVersion;
        this.status = AssessmentStatus.DRAFT;
        this.createdAt = createdAt;
    }

    @PrePersist
    void ensureTimestamp() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public void addQuestion(Question question) {
        this.questions.add(question);
    }

    public Long getId() {
        return id;
    }

    public Classroom getClassroom() {
        return classroom;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title.trim();
    }

    public LocalDate getAppliedOn() {
        return appliedOn;
    }

    public void setAppliedOn(LocalDate appliedOn) {
        this.appliedOn = appliedOn;
    }

    public String getLayoutVersion() {
        return layoutVersion;
    }

    public AssessmentStatus getStatus() {
        return status;
    }

    public void setStatus(AssessmentStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<Question> getQuestions() {
        return questions;
    }
}
