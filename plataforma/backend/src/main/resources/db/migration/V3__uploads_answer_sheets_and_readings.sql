-- Spec 02 / Spec 13 / RF03 / RF04 / RF05 / RF09: lotes de envio, folhas de respostas e leituras do VLM

CREATE TABLE upload_batch (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assessment_id BIGINT      NOT NULL REFERENCES assessment (id) ON DELETE CASCADE,
    created_by    BIGINT      NOT NULL REFERENCES app_user (id) ON DELETE RESTRICT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    file_count    INT         NOT NULL,
    CONSTRAINT ck_upload_batch_file_count CHECK (file_count >= 0)
);

CREATE INDEX idx_upload_batch_assessment_id ON upload_batch (assessment_id);

CREATE TABLE answer_sheet (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assessment_id         BIGINT       NOT NULL REFERENCES assessment (id) ON DELETE CASCADE,
    batch_id              BIGINT       NOT NULL REFERENCES upload_batch (id) ON DELETE CASCADE,
    image_key             VARCHAR(64)  NOT NULL,
    image_mime            VARCHAR(30)  NOT NULL,
    original_filename     VARCHAR(255) NOT NULL,
    status                VARCHAR(25)  NOT NULL DEFAULT 'QUEUED',
    attempts              INT          NOT NULL DEFAULT 0,
    next_attempt_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    processing_started_at TIMESTAMPTZ,
    last_error            TEXT,
    student_id            BIGINT       REFERENCES student (id) ON DELETE SET NULL,
    ra_final              CHAR(7),
    score                 INT,
    reviewed_by           BIGINT       REFERENCES app_user (id) ON DELETE SET NULL,
    reviewed_at           TIMESTAMPTZ,
    published_at          TIMESTAMPTZ,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_answer_sheet_assessment_image UNIQUE (assessment_id, image_key),
    CONSTRAINT ck_answer_sheet_image_key CHECK (image_key ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_answer_sheet_image_mime CHECK (image_mime IN ('image/jpeg', 'image/png')),
    CONSTRAINT ck_answer_sheet_status CHECK (
        status IN (
            'QUEUED',
            'PROCESSING',
            'UNAVAILABLE',
            'FAILED',
            'AWAITING_REVIEW',
            'REVIEWED',
            'PUBLISHED'
        )
    ),
    CONSTRAINT ck_answer_sheet_attempts CHECK (attempts >= 0),
    CONSTRAINT ck_answer_sheet_ra_final CHECK (ra_final IS NULL OR ra_final ~ '^[0-9]{7}$'),
    CONSTRAINT ck_answer_sheet_score CHECK (score IS NULL OR score BETWEEN 0 AND 10)
);

CREATE INDEX idx_answer_sheet_queue ON answer_sheet (status, next_attempt_at, id);
CREATE INDEX idx_answer_sheet_assessment_id ON answer_sheet (assessment_id, created_at DESC);
CREATE INDEX idx_answer_sheet_student_id ON answer_sheet (student_id);

ALTER TABLE vlm_call
    ADD CONSTRAINT fk_vlm_call_answer_sheet
        FOREIGN KEY (answer_sheet_id) REFERENCES answer_sheet (id) ON DELETE SET NULL;

CREATE INDEX idx_vlm_call_answer_sheet_id ON vlm_call (answer_sheet_id);

CREATE TABLE reading (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    answer_sheet_id BIGINT        NOT NULL REFERENCES answer_sheet (id) ON DELETE CASCADE,
    vlm_call_id     BIGINT        NOT NULL REFERENCES vlm_call (id) ON DELETE RESTRICT,
    json_valid      BOOLEAN       NOT NULL,
    ra_read         TEXT,
    ra_format_valid BOOLEAN       NOT NULL,
    ra_confidence   NUMERIC(5, 4),
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_reading_answer_sheet_created ON reading (answer_sheet_id, created_at DESC, id DESC);

CREATE TABLE reading_answer (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reading_id      BIGINT        NOT NULL REFERENCES reading (id) ON DELETE CASCADE,
    question_number INT           NOT NULL,
    mark            VARCHAR(15)   NOT NULL,
    confidence      NUMERIC(5, 4),
    CONSTRAINT uq_reading_answer_question UNIQUE (reading_id, question_number),
    CONSTRAINT ck_reading_answer_question_range CHECK (question_number BETWEEN 1 AND 10),
    CONSTRAINT ck_reading_answer_mark CHECK (
        mark IN ('A', 'B', 'C', 'D', 'E', 'BLANK', 'MULTIPLE', 'ILLEGIBLE')
    )
);
