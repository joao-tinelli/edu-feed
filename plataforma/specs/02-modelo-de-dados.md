# Spec 02 — Modelo de dados

PostgreSQL, nomes em `snake_case`, `id bigint generated always as identity`, `created_at timestamptz not null default now()`. Abaixo, as tabelas do MVP; specs posteriores podem acrescentar colunas por migração nova.

## Usuários e convites

**app_user**: `id`, `email` (único, minúsculo), `password_hash`, `name`, `role` (`ADMIN`|`TEACHER`|`STUDENT`), `active` (bool, padrão true), `created_at`.

**invite**: `id`, `code` (único, 12 caracteres alfanuméricos sem ambíguos `0/O/1/I/L`, gerado com `SecureRandom`), `role` (`TEACHER`|`STUDENT`), `created_by` → app_user, `student_id` → student (obrigatório se `role=STUDENT`, nulo se `TEACHER`), `expires_at` (padrão 30 dias), `used_at`, `used_by` → app_user. Um convite só pode ser usado uma vez.

## Turmas e alunos

**classroom**: `id`, `teacher_id` → app_user, `name`, `term` (ex.: `2027/1`), `created_at`. Único (`teacher_id`, `name`, `term`).

**student**: `id`, `classroom_id` → classroom, `name`, `ra` (`char(7)`, `CHECK ra ~ '^[0-9]{7}$'`), `user_id` → app_user (nulo até o aluno usar o convite), `created_at`. **RA único em todo o sistema** (decisão do Documento de Concepção, RF06): `UNIQUE (ra)`. Um usuário aluno está vinculado a no máximo um `student` por turma.

> Observação: no MVP o aluno pertence a uma turma por registro `student`; um mesmo aluno em duas turmas teria dois registros com o mesmo RA, o que a restrição impede. Ver "Dúvidas abertas".

## Avaliações

**assessment**: `id`, `classroom_id` → classroom, `title`, `applied_on` (date, opcional), `layout_version` (`'1.2'`), `status` (`DRAFT`|`READY`), `created_at`. Só avaliações `READY` aceitam envio de fotos (exige 10 questões completas, com justificativas aprovadas).

**question**: `id`, `assessment_id` → assessment, `number` (1–10, único por avaliação), `statement` (texto), `correct_option` (`A`–`E`).

**question_option**: `id`, `question_id` → question, `letter` (`A`–`E`, único por questão), `text`, `justification`, `justification_status` (`DRAFT_LLM`|`APPROVED`), `draft_vlm_call_id` → vlm_call (nulo se escrita à mão).

## Envio e processamento

**upload_batch**: `id`, `assessment_id`, `created_by` → app_user, `created_at`, `file_count`.

**answer_sheet**: `id`, `assessment_id`, `batch_id` → upload_batch, `image_key` (SHA-256), `image_mime`, `original_filename`, `status` (`QUEUED`|`PROCESSING`|`UNAVAILABLE`|`FAILED`|`AWAITING_REVIEW`|`REVIEWED`|`PUBLISHED`), `attempts` (int), `next_attempt_at`, `last_error` (texto curto, sem dados sensíveis), `student_id` → student (nulo se o RA não foi associado), `ra_final` (char(7), após revisão), `score` (0–10, nulo até haver leitura), `reviewed_by`, `reviewed_at`, `published_at`, `created_at`. Único (`assessment_id`, `image_key`): a mesma foto não é enviada duas vezes para a mesma avaliação.

**reading**: `id`, `answer_sheet_id`, `vlm_call_id` → vlm_call, `json_valid` (bool), `ra_read` (texto como veio, pode ter `?` ou tamanho errado), `ra_format_valid` (bool), `ra_confidence` (numeric), `created_at`. Uma folha pode ter várias leituras (reprocessamento); a vigente é a mais recente.

**reading_answer**: `id`, `reading_id`, `question_number` (1–10), `mark` (`A`..`E`|`BLANK`|`MULTIPLE`|`ILLEGIBLE`), `confidence` (numeric). Único (`reading_id`, `question_number`).

**sheet_answer** (resposta vigente usada na nota): `id`, `answer_sheet_id`, `question_number`, `mark`, `source` (`VLM`|`TEACHER`), `updated_by`, `updated_at`. Único (`answer_sheet_id`, `question_number`).

**review_flag**: `id`, `answer_sheet_id`, `type` (`RA_INVALID`|`RA_NOT_FOUND`|`RA_DUPLICATE`|`MULTIPLE`|`ILLEGIBLE`|`JSON_INVALID`|`LOW_CONFIDENCE`|`FEEDBACK_PENDING`), `question_number` (nulo quando é da folha), `resolved` (bool).

## Feedback

**question_feedback**: `id`, `answer_sheet_id`, `question_number`, `paragraph` (texto), `source` (`LLM`|`TEACHER`), `stale` (bool: a marcação mudou depois da geração), `vlm_call_id` (nulo se editado à mão), `tone` (`DEFAULT`|`DIRECT`|`DETAILED`, para a spec 22), `updated_at`. Único (`answer_sheet_id`, `question_number`). O bloco determinístico **não é armazenado**: é montado a partir de `question` e `question_option` na hora de exibir.

## Registro de chamadas ao VLM (RF05)

**vlm_call**: `id`, `purpose` (`READING`|`FEEDBACK`|`JUSTIFICATION_DRAFT`), `answer_sheet_id` (nulo para rascunho), `provider`, `model_requested`, `model_version`, `response_id`, `mode` (`SYNC`), `tier` (`FREE`|`PAID`|`LOCAL`), `params` (jsonb), `prompt_version`, `prompt_hash` (16 hex), `attempt`, `http_status`, `outcome` (`OK`|`UNAVAILABLE`|`QUOTA_DAY`|`RATE_LIMITED`|`CONFIG_ERROR`|`NETWORK`), `error` (texto truncado), `raw_output` (texto), `json_valid`, `latency_ms`, `tokens_in`, `tokens_out`, `tokens_thinking`, `cost_usd` (0 no tier gratuito), `cost_equivalent_usd` (nulo se o preço não estiver configurado), `created_at`, `pacific_day` (date, para a contagem de cota diária). O prompt completo não é guardado (é reproduzível pela versão + hash); a imagem também não.

## Experimento (spec 19)

**experiment_run**: `id`, `name`, `description`, `imported_by`, `imported_at`, `source_info` (jsonb: versão do gerador, prompt, semente, tag do git).

**experiment_metric**: `id`, `experiment_run_id`, `model`, `level` (`boa`|`ruim`|`pessima` ou nome de variante), `metric` (texto, ex.: `acuracia`), `value` (numeric), `ci_low`, `ci_high`.

**experiment_confusion**: `id`, `experiment_run_id`, `model`, `level`, `real_class`, `read_class`, `count`.

**experiment_comparison**: `id`, `experiment_run_id`, `level`, `model_1`, `model_2`, `metric`, `test`, `difference`, `p_value`, `p_holm`.

**experiment_availability**: `id`, `experiment_run_id`, `model`, `requests`, `ok_200`, `e503`, `e429`, `network`, `other`, `images_done`.

## Dúvidas abertas
- RA único global impede o mesmo aluno em duas turmas. Alternativa: tabela `person(ra)` + matrícula por turma. Decidir com o autor antes da spec 11 se isso importa para o TCC (no experimento, cada aluno fictício está numa turma só).
- Resposta: Sim, cada aluno está matriculado em um turma só
