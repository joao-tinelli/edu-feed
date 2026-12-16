-- Spec 02 / Spec 12 / RF05 / RF07 / RF08: registro de chamadas VLM, avaliações, questões e alternativas

CREATE TABLE vlm_call (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    purpose             VARCHAR(30)  NOT NULL,
    answer_sheet_id     BIGINT,
    provider            VARCHAR(30)  NOT NULL,
    model_requested     VARCHAR(80)  NOT NULL,
    model_version       VARCHAR(120),
    response_id         VARCHAR(120),
    mode                VARCHAR(20)  NOT NULL DEFAULT 'SYNC',
    tier                VARCHAR(20)  NOT NULL DEFAULT 'FREE',
    params              JSONB,
    prompt_version      VARCHAR(50)  NOT NULL,
    prompt_hash         VARCHAR(16)  NOT NULL,
    attempt             INT          NOT NULL DEFAULT 1,
    http_status         INT,
    outcome             VARCHAR(30)  NOT NULL,
    error               TEXT,
    raw_output          TEXT,
    json_valid          BOOLEAN,
    latency_ms          BIGINT       NOT NULL DEFAULT 0,
    tokens_in           INT,
    tokens_out          INT,
    tokens_thinking     INT,
    cost_usd            NUMERIC(12, 6) NOT NULL DEFAULT 0,
    cost_equivalent_usd NUMERIC(12, 6),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    pacific_day         DATE         NOT NULL,
    CONSTRAINT ck_vlm_call_purpose CHECK (purpose IN ('READING', 'FEEDBACK', 'JUSTIFICATION_DRAFT')),
    CONSTRAINT ck_vlm_call_mode CHECK (mode IN ('SYNC')),
    CONSTRAINT ck_vlm_call_tier CHECK (tier IN ('FREE', 'PAID', 'LOCAL')),
    CONSTRAINT ck_vlm_call_outcome CHECK (
        outcome IN ('OK', 'UNAVAILABLE', 'QUOTA_DAY', 'RATE_LIMITED', 'CONFIG_ERROR', 'NETWORK')
    ),
    CONSTRAINT ck_vlm_call_prompt_hash CHECK (prompt_hash ~ '^[0-9a-f]{16}$')
);

CREATE INDEX idx_vlm_call_created_at ON vlm_call (created_at DESC);
CREATE INDEX idx_vlm_call_model_pacific_day ON vlm_call (model_requested, pacific_day);

CREATE TABLE assessment (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    classroom_id   BIGINT       NOT NULL REFERENCES classroom (id) ON DELETE RESTRICT,
    title          VARCHAR(200) NOT NULL,
    applied_on     DATE,
    layout_version VARCHAR(10)  NOT NULL DEFAULT '1.2',
    status         VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_assessment_status CHECK (status IN ('DRAFT', 'READY'))
);

CREATE INDEX idx_assessment_classroom_id ON assessment (classroom_id);

CREATE TABLE question (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assessment_id  BIGINT     NOT NULL REFERENCES assessment (id) ON DELETE CASCADE,
    number         INT        NOT NULL,
    statement      TEXT       NOT NULL DEFAULT '',
    correct_option VARCHAR(1),
    CONSTRAINT uq_question_assessment_number UNIQUE (assessment_id, number),
    CONSTRAINT ck_question_number_range CHECK (number BETWEEN 1 AND 10),
    CONSTRAINT ck_question_correct_option CHECK (
        correct_option IS NULL OR correct_option IN ('A', 'B', 'C', 'D', 'E')
    )
);

CREATE TABLE question_option (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    question_id          BIGINT      NOT NULL REFERENCES question (id) ON DELETE CASCADE,
    letter               VARCHAR(1)  NOT NULL,
    text                 TEXT        NOT NULL DEFAULT '',
    justification        TEXT        NOT NULL DEFAULT '',
    justification_status VARCHAR(20),
    draft_vlm_call_id    BIGINT      REFERENCES vlm_call (id) ON DELETE SET NULL,
    CONSTRAINT uq_question_option_letter UNIQUE (question_id, letter),
    CONSTRAINT ck_question_option_letter CHECK (letter IN ('A', 'B', 'C', 'D', 'E')),
    CONSTRAINT ck_question_option_just_status CHECK (
        justification_status IS NULL OR justification_status IN ('DRAFT_LLM', 'APPROVED')
    )
);
