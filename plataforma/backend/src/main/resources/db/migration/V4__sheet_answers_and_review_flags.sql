-- Spec 02 / Spec 14 / RF10 / RF11 / RF13: respostas vigentes da folha e sinais de revisão

CREATE TABLE sheet_answer (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    answer_sheet_id BIGINT      NOT NULL REFERENCES answer_sheet (id) ON DELETE CASCADE,
    question_number INT         NOT NULL,
    mark            VARCHAR(15) NOT NULL,
    source          VARCHAR(15) NOT NULL,
    updated_by      BIGINT      REFERENCES app_user (id) ON DELETE SET NULL,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_sheet_answer_question UNIQUE (answer_sheet_id, question_number),
    CONSTRAINT ck_sheet_answer_question_range CHECK (question_number BETWEEN 1 AND 10),
    CONSTRAINT ck_sheet_answer_mark CHECK (
        mark IN ('A', 'B', 'C', 'D', 'E', 'BLANK', 'MULTIPLE', 'ILLEGIBLE')
    ),
    CONSTRAINT ck_sheet_answer_source CHECK (source IN ('VLM', 'TEACHER'))
);

CREATE INDEX idx_sheet_answer_sheet_id ON sheet_answer (answer_sheet_id);

CREATE TABLE review_flag (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    answer_sheet_id BIGINT      NOT NULL REFERENCES answer_sheet (id) ON DELETE CASCADE,
    type            VARCHAR(25) NOT NULL,
    question_number INT,
    resolved        BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_review_flag_type CHECK (
        type IN (
            'RA_INVALID',
            'RA_NOT_FOUND',
            'RA_DUPLICATE',
            'MULTIPLE',
            'ILLEGIBLE',
            'JSON_INVALID',
            'LOW_CONFIDENCE',
            'FEEDBACK_PENDING'
        )
    ),
    CONSTRAINT ck_review_flag_question_range CHECK (
        question_number IS NULL OR question_number BETWEEN 1 AND 10
    )
);

CREATE INDEX idx_review_flag_sheet_id ON review_flag (answer_sheet_id);

CREATE UNIQUE INDEX uq_review_flag_sheet_level
    ON review_flag (answer_sheet_id, type)
    WHERE question_number IS NULL;

CREATE UNIQUE INDEX uq_review_flag_question_level
    ON review_flag (answer_sheet_id, type, question_number)
    WHERE question_number IS NOT NULL;
