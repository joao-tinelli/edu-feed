-- Spec 02 / Spec 10 / Spec 11: usuários, turmas, alunos e convites

CREATE TABLE app_user (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    name          VARCHAR(150) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_app_user_email UNIQUE (email),
    CONSTRAINT ck_app_user_email_lower CHECK (email = LOWER(email)),
    CONSTRAINT ck_app_user_role CHECK (role IN ('ADMIN', 'TEACHER', 'STUDENT'))
);

CREATE TABLE classroom (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    teacher_id BIGINT       NOT NULL REFERENCES app_user (id) ON DELETE RESTRICT,
    name       VARCHAR(150) NOT NULL,
    term       VARCHAR(30)  NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_classroom_teacher_name_term UNIQUE (teacher_id, name, term)
);

CREATE INDEX idx_classroom_teacher_id ON classroom (teacher_id);

CREATE TABLE student (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    classroom_id BIGINT       NOT NULL REFERENCES classroom (id) ON DELETE CASCADE,
    name         VARCHAR(150) NOT NULL,
    ra           CHAR(7)      NOT NULL,
    user_id      BIGINT       REFERENCES app_user (id) ON DELETE SET NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_student_ra UNIQUE (ra),
    CONSTRAINT uq_student_user_id UNIQUE (user_id),
    CONSTRAINT ck_student_ra_format CHECK (ra ~ '^[0-9]{7}$')
);

CREATE INDEX idx_student_classroom_id ON student (classroom_id);

CREATE TABLE invite (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code       VARCHAR(12) NOT NULL,
    role       VARCHAR(20) NOT NULL,
    created_by BIGINT      NOT NULL REFERENCES app_user (id) ON DELETE RESTRICT,
    student_id BIGINT      REFERENCES student (id) ON DELETE CASCADE,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ,
    used_by    BIGINT      REFERENCES app_user (id) ON DELETE SET NULL,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_invite_code UNIQUE (code),
    CONSTRAINT ck_invite_code_alphabet CHECK (code ~ '^[2-9A-HJ-KM-NP-Z]{12}$'),
    CONSTRAINT ck_invite_role CHECK (role IN ('TEACHER', 'STUDENT')),
    CONSTRAINT ck_invite_student_role CHECK (
        (role = 'STUDENT' AND student_id IS NOT NULL)
        OR (role = 'TEACHER' AND student_id IS NULL)
    ),
    CONSTRAINT ck_invite_usage_consistency CHECK (
        (used_at IS NULL AND used_by IS NULL)
        OR (used_at IS NOT NULL AND used_by IS NOT NULL)
    )
);

CREATE INDEX idx_invite_role_created_at ON invite (role, created_at DESC);
CREATE INDEX idx_invite_student_id ON invite (student_id);
