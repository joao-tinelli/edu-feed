-- Spec 02 / Spec 15 / RF12: parágrafos de feedback pedagógico por questão e fila de retentativa em segundo plano

ALTER TABLE answer_sheet
    ADD COLUMN feedback_attempts        INT         NOT NULL DEFAULT 0,
    ADD COLUMN feedback_next_attempt_at TIMESTAMPTZ,
    ADD CONSTRAINT ck_answer_sheet_feedback_attempts CHECK (feedback_attempts >= 0);

CREATE INDEX idx_answer_sheet_feedback_retry
    ON answer_sheet (feedback_next_attempt_at, id)
    WHERE feedback_next_attempt_at IS NOT NULL;

CREATE TABLE question_feedback (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    answer_sheet_id BIGINT      NOT NULL REFERENCES answer_sheet (id) ON DELETE CASCADE,
    question_number INT         NOT NULL,
    paragraph       TEXT        NOT NULL,
    source          VARCHAR(15) NOT NULL,
    stale           BOOLEAN     NOT NULL DEFAULT FALSE,
    vlm_call_id     BIGINT      REFERENCES vlm_call (id) ON DELETE SET NULL,
    tone            VARCHAR(15) NOT NULL DEFAULT 'DEFAULT',
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_question_feedback_question UNIQUE (answer_sheet_id, question_number),
    CONSTRAINT ck_question_feedback_question_range CHECK (question_number BETWEEN 1 AND 10),
    CONSTRAINT ck_question_feedback_source CHECK (source IN ('LLM', 'TEACHER')),
    CONSTRAINT ck_question_feedback_tone CHECK (tone IN ('DEFAULT', 'DIRECT', 'DETAILED'))
);

CREATE INDEX idx_question_feedback_sheet_id ON question_feedback (answer_sheet_id);
