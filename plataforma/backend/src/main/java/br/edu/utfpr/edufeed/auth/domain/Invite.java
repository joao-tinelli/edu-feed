package br.edu.utfpr.edufeed.auth.domain;

import java.time.Instant;
import java.util.Objects;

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

@Entity
@Table(name = "invite")
public class Invite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 12)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private AppUser createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id")
    private Student student;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "used_by")
    private AppUser usedBy;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Invite() {
    }

    private Invite(String code, Role role, AppUser createdBy, Student student, Instant expiresAt, Instant createdAt) {
        this.code = Objects.requireNonNull(code);
        this.role = Objects.requireNonNull(role);
        this.createdBy = Objects.requireNonNull(createdBy);
        this.student = student;
        this.expiresAt = Objects.requireNonNull(expiresAt);
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    public static Invite forTeacher(String code, AppUser createdBy, Instant expiresAt, Instant createdAt) {
        return new Invite(code, Role.TEACHER, createdBy, null, expiresAt, createdAt);
    }

    public static Invite forStudent(String code, AppUser createdBy, Student student, Instant expiresAt, Instant createdAt) {
        return new Invite(code, Role.STUDENT, createdBy, Objects.requireNonNull(student), expiresAt, createdAt);
    }

    @PrePersist
    void ensureTimestamp() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public void markUsed(AppUser user, Instant now) {
        this.usedBy = Objects.requireNonNull(user);
        this.usedAt = Objects.requireNonNull(now);
    }

    public void revoke(Instant now) {
        this.revokedAt = Objects.requireNonNull(now);
    }

    public InviteStatus statusAt(Instant now) {
        if (usedAt != null) {
            return InviteStatus.USED;
        }
        if (revokedAt != null || !expiresAt.isAfter(now)) {
            return InviteStatus.EXPIRED;
        }
        return InviteStatus.PENDING;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public Role getRole() {
        return role;
    }

    public AppUser getCreatedBy() {
        return createdBy;
    }

    public Student getStudent() {
        return student;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getUsedAt() {
        return usedAt;
    }

    public AppUser getUsedBy() {
        return usedBy;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
