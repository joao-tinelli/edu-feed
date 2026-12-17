import { useCallback, useMemo, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  Paper,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { Link as RouterLink, useParams } from 'react-router-dom';
import type { ApiError } from '../api/client';
import type {
  AssessmentDetailDto,
  AssessmentStatus,
  OptionLetter,
  UpdateAssessmentRequest,
} from '../api/types';
import {
  QuestionCard,
  type EditableQuestionState,
} from '../features/assessment/QuestionCard';
import {
  useApproveJustificationsMutation,
  useAssessmentDetailQuery,
  useDownloadAnswerSheetMutation,
  useDraftJustificationsMutation,
  useMarkAssessmentReadyMutation,
  useReopenAssessmentDraftMutation,
  useUpdateAssessmentMutation,
} from '../features/assessment/useAssessments';
import { MENSAGENS } from '../utils/mensagens';

const LETTERS: OptionLetter[] = ['A', 'B', 'C', 'D', 'E'];

function toEditableQuestions(dto: AssessmentDetailDto): EditableQuestionState[] {
  return dto.questions.map((q) => ({
    number: q.number,
    statement: q.statement,
    correctOption: q.correctOption,
    options: q.options.map((o) => ({
      letter: o.letter,
      text: o.text,
      justification: o.justification,
      justificationStatus: o.justificationStatus,
    })),
  }));
}

function computeClientMissingItems(questions: EditableQuestionState[]): string[] {
  const missing: string[] = [];
  for (const q of questions) {
    if (!q.statement.trim()) {
      missing.push(`Questão ${q.number}: enunciado não preenchido.`);
    }
    if (!q.correctOption) {
      missing.push(`Questão ${q.number}: alternativa correta não definida.`);
    }
    const emptyTexts: string[] = [];
    const emptyJustifications: string[] = [];
    const unapprovedJustifications: string[] = [];

    for (const letter of LETTERS) {
      const opt = q.options.find((o) => o.letter === letter);
      if (!opt || !opt.text.trim()) {
        emptyTexts.push(letter);
      }
      if (!opt || !opt.justification.trim()) {
        emptyJustifications.push(letter);
      } else if (opt.justificationStatus !== 'APPROVED') {
        unapprovedJustifications.push(letter);
      }
    }

    if (emptyTexts.length > 0) {
      missing.push(
        `Questão ${q.number}: texto não preenchido nas alternativas ${emptyTexts.join(', ')}.`,
      );
    }
    if (emptyJustifications.length > 0) {
      missing.push(
        `Questão ${q.number}: justificativa não preenchida nas alternativas ${emptyJustifications.join(', ')}.`,
      );
    }
    if (unapprovedJustifications.length > 0) {
      missing.push(
        `Questão ${q.number}: justificativa pendente de aprovação nas alternativas ${unapprovedJustifications.join(', ')}.`,
      );
    }
  }
  return missing;
}

export function AssessmentEditorPage() {
  const params = useParams<{ assessmentId: string }>();
  const assessmentId = Number(params.assessmentId);
  const detailQuery = useAssessmentDetailQuery(assessmentId);

  if (detailQuery.isPending) {
    return (
      <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, py: 4 }}>
        <CircularProgress size={24} />
        <Typography variant="body1">{MENSAGENS.app.carregando}</Typography>
      </Box>
    );
  }

  if (detailQuery.error || !detailQuery.data) {
    return (
      <Stack spacing={2} sx={{ alignItems: 'flex-start' }}>
        <Alert severity="error" role="alert">
          {detailQuery.error?.message ?? MENSAGENS.erros.inesperado}
        </Alert>
        <Button component={RouterLink} to="/professor/turmas" variant="outlined">
          {MENSAGENS.alunos.voltarTurmas}
        </Button>
      </Stack>
    );
  }

  return (
    <AssessmentEditorForm
      key={detailQuery.data.id}
      initialAssessment={detailQuery.data}
    />
  );
}

function AssessmentEditorForm({
  initialAssessment,
}: {
  initialAssessment: AssessmentDetailDto;
}) {
  const assessmentId = initialAssessment.id;

  const updateMutation = useUpdateAssessmentMutation(assessmentId);
  const draftMutation = useDraftJustificationsMutation(assessmentId);
  const approveMutation = useApproveJustificationsMutation(assessmentId);
  const markReadyMutation = useMarkAssessmentReadyMutation(assessmentId);
  const reopenDraftMutation = useReopenAssessmentDraftMutation(assessmentId);
  const downloadSheetMutation = useDownloadAnswerSheetMutation();

  const [title, setTitle] = useState(initialAssessment.title);
  const [appliedOn, setAppliedOn] = useState(initialAssessment.appliedOn ?? '');
  const [status, setStatus] = useState<AssessmentStatus>(initialAssessment.status);
  const [sheetCount, setSheetCount] = useState(initialAssessment.sheetCount);
  const [questions, setQuestions] = useState<EditableQuestionState[]>(() =>
    toEditableQuestions(initialAssessment),
  );
  const [isDirty, setIsDirty] = useState(false);

  const [topError, setTopError] = useState<string | null>(null);
  const [saveFeedback, setSaveFeedback] = useState<string | null>(null);
  const [serverMissingOverride, setServerMissingOverride] = useState<string[] | null>(null);
  const [questionErrors, setQuestionErrors] = useState<Record<number, string | null>>({});
  const [activeDraftQuestion, setActiveDraftQuestion] = useState<number | null>(null);
  const [activeApproveQuestion, setActiveApproveQuestion] = useState<number | null>(null);
  const [expandedQuestions, setExpandedQuestions] = useState<Record<number, boolean>>({ 1: true });

  const handleToggleExpand = useCallback((questionNumber: number) => {
    setExpandedQuestions((prev) => ({
      ...prev,
      [questionNumber]: !prev[questionNumber],
    }));
  }, []);

  const allExpanded = useMemo(
    () => questions.every((q) => Boolean(expandedQuestions[q.number])),
    [questions, expandedQuestions],
  );

  const handleToggleAllQuestions = () => {
    if (allExpanded) {
      setExpandedQuestions({});
    } else {
      const next: Record<number, boolean> = {};
      for (const q of questions) {
        next[q.number] = true;
      }
      setExpandedQuestions(next);
    }
  };

  const liveMissingItems = useMemo(() => computeClientMissingItems(questions), [questions]);
  const displayedMissingItems = serverMissingOverride ?? liveMissingItems;

  const isBusy =
    updateMutation.isPending ||
    draftMutation.isPending ||
    approveMutation.isPending ||
    markReadyMutation.isPending ||
    reopenDraftMutation.isPending;

  const isReadOnly = status === 'READY';

  const applyServerAssessment = (dto: AssessmentDetailDto) => {
    setTitle(dto.title);
    setAppliedOn(dto.appliedOn ?? '');
    setStatus(dto.status);
    setSheetCount(dto.sheetCount);
    setQuestions(toEditableQuestions(dto));
    setServerMissingOverride(null);
    setIsDirty(false);
  };

  const buildUpdatePayload = (): UpdateAssessmentRequest => ({
    title: title.trim(),
    appliedOn: appliedOn.trim() ? appliedOn.trim() : null,
    questions: questions.map((q) => ({
      number: q.number,
      statement: q.statement,
      correctOption: q.correctOption,
      options: q.options.map((o) => ({
        letter: o.letter,
        text: o.text,
        justification: o.justification,
      })),
    })),
  });

  const saveCurrentIfDirty = async (): Promise<boolean> => {
    if (!title.trim()) {
      setTopError(MENSAGENS.validacao.avaliacaoTituloObrigatorio);
      return false;
    }
    if (!isDirty) {
      return true;
    }
    const saved = await updateMutation.mutateAsync(buildUpdatePayload());
    applyServerAssessment(saved);
    return true;
  };

  const handleSave = async () => {
    setTopError(null);
    setSaveFeedback(null);
    if (!title.trim()) {
      setTopError(MENSAGENS.validacao.avaliacaoTituloObrigatorio);
      return;
    }
    try {
      const saved = await updateMutation.mutateAsync(buildUpdatePayload());
      applyServerAssessment(saved);
      setSaveFeedback(MENSAGENS.avaliacoes.editor.salvoSucesso);
    } catch (err) {
      setTopError((err as ApiError).message);
    }
  };

  const handleDraftQuestion = async (questionNumber: number) => {
    setTopError(null);
    setSaveFeedback(null);
    setQuestionErrors((prev) => ({ ...prev, [questionNumber]: null }));
    setActiveDraftQuestion(questionNumber);
    try {
      const ok = await saveCurrentIfDirty();
      if (!ok) return;
      const updated = await draftMutation.mutateAsync(questionNumber);
      applyServerAssessment(updated);
    } catch (err) {
      setQuestionErrors((prev) => ({
        ...prev,
        [questionNumber]: (err as ApiError).message,
      }));
    } finally {
      setActiveDraftQuestion(null);
    }
  };

  const handleApproveQuestion = async (questionNumber: number) => {
    setTopError(null);
    setSaveFeedback(null);
    setQuestionErrors((prev) => ({ ...prev, [questionNumber]: null }));
    setActiveApproveQuestion(questionNumber);
    try {
      const ok = await saveCurrentIfDirty();
      if (!ok) return;
      const updated = await approveMutation.mutateAsync(questionNumber);
      applyServerAssessment(updated);
    } catch (err) {
      setQuestionErrors((prev) => ({
        ...prev,
        [questionNumber]: (err as ApiError).message,
      }));
    } finally {
      setActiveApproveQuestion(null);
    }
  };

  const handleMarkReady = async () => {
    setTopError(null);
    setSaveFeedback(null);
    try {
      const ok = await saveCurrentIfDirty();
      if (!ok) return;
      const updated = await markReadyMutation.mutateAsync();
      applyServerAssessment(updated);
    } catch (err) {
      const apiErr = err as ApiError;
      setTopError(apiErr.message);
      if (apiErr.missingItems && apiErr.missingItems.length > 0) {
        setServerMissingOverride(apiErr.missingItems);
      }
    }
  };

  const handleReopenDraft = async () => {
    setTopError(null);
    setSaveFeedback(null);
    try {
      const updated = await reopenDraftMutation.mutateAsync();
      applyServerAssessment(updated);
    } catch (err) {
      setTopError((err as ApiError).message);
    }
  };

  const updateQuestion = useCallback(
    (
      questionNumber: number,
      updater: (q: EditableQuestionState) => EditableQuestionState,
    ) => {
      setSaveFeedback(null);
      setServerMissingOverride(null);
      setIsDirty(true);
      setQuestions((prev) =>
        prev.map((q) => (q.number === questionNumber ? updater(q) : q)),
      );
    },
    [],
  );

  const handleStatementChange = useCallback(
    (questionNumber: number, val: string) => {
      updateQuestion(questionNumber, (q) => ({ ...q, statement: val }));
    },
    [updateQuestion],
  );

  const handleCorrectOptionChange = useCallback(
    (questionNumber: number, newCorrect: OptionLetter | null) => {
      updateQuestion(questionNumber, (q) => ({
        ...q,
        correctOption: newCorrect,
        options: q.options.map((o) => ({
          ...o,
          justificationStatus:
            newCorrect !== q.correctOption && o.justificationStatus === 'APPROVED'
              ? null
              : o.justificationStatus,
        })),
      }));
    },
    [updateQuestion],
  );

  const handleOptionTextChange = useCallback(
    (questionNumber: number, letter: OptionLetter, val: string) => {
      updateQuestion(questionNumber, (q) => ({
        ...q,
        options: q.options.map((o) => (o.letter === letter ? { ...o, text: val } : o)),
      }));
    },
    [updateQuestion],
  );

  const handleOptionJustificationChange = useCallback(
    (questionNumber: number, letter: OptionLetter, val: string) => {
      updateQuestion(questionNumber, (q) => ({
        ...q,
        options: q.options.map((o) =>
          o.letter === letter
            ? {
                ...o,
                justification: val,
                // Editar à mão exige nova aprovação explícita pelo botão "Aprovar justificativas"
                justificationStatus: null,
              }
            : o,
        ),
      }));
    },
    [updateQuestion],
  );

  return (
    <Stack spacing={3}>
      <Box>
        <Button
          component={RouterLink}
          to={`/professor/turmas/${initialAssessment.classroomId}/avaliacoes`}
          size="small"
          sx={{ mb: 1 }}
        >
          ← {MENSAGENS.avaliacoes.voltarAvaliacoes}
        </Button>

        <Box
          sx={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: { xs: 'flex-start', md: 'center' },
            flexDirection: { xs: 'column', md: 'row' },
            gap: 2,
          }}
        >
          <Box>
            <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, flexWrap: 'wrap' }}>
              <Typography variant="h4" component="h1">
                {title || initialAssessment.title}
              </Typography>
              <Chip
                color={status === 'READY' ? 'success' : 'default'}
                label={MENSAGENS.avaliacoes.status[status]}
              />
            </Box>
            <Typography variant="subtitle2" color="text.secondary">
              {initialAssessment.classroomName} ({initialAssessment.classroomTerm}) ·{' '}
              {MENSAGENS.avaliacoes.editor.resumoLayout}
            </Typography>
          </Box>

          <Box sx={{ display: 'flex', gap: 1, flexWrap: 'wrap' }}>
            {!isReadOnly && (
              <Button variant="outlined" disabled={isBusy} onClick={() => void handleSave()}>
                {updateMutation.isPending
                  ? MENSAGENS.avaliacoes.editor.salvando
                  : MENSAGENS.avaliacoes.editor.botaoSalvar}
              </Button>
            )}

            <Button
              variant="outlined"
              disabled={downloadSheetMutation.isPending}
              onClick={() => downloadSheetMutation.mutate()}
            >
              {downloadSheetMutation.isPending
                ? MENSAGENS.avaliacoes.baixandoFolha
                : MENSAGENS.avaliacoes.botaoBaixarFolha}
            </Button>

            {status === 'DRAFT' ? (
              <Button
                variant="contained"
                color="primary"
                disabled={isBusy}
                onClick={() => void handleMarkReady()}
              >
                {markReadyMutation.isPending
                  ? MENSAGENS.avaliacoes.editor.marcandoPronta
                  : MENSAGENS.avaliacoes.editor.botaoMarcarPronta}
              </Button>
            ) : (
              <Button
                variant="outlined"
                color="warning"
                disabled={isBusy || sheetCount > 0}
                onClick={() => void handleReopenDraft()}
              >
                {MENSAGENS.avaliacoes.editor.botaoVoltarRascunho}
              </Button>
            )}

            <Button
              component={RouterLink}
              to={`/professor/avaliacoes/${initialAssessment.id}/folhas`}
              variant="contained"
              color="secondary"
            >
              {MENSAGENS.avaliacoes.abrirFolhas}
            </Button>
          </Box>
        </Box>
      </Box>

      {(topError || downloadSheetMutation.error) && (
        <Alert severity="error" role="alert">
          {topError ?? downloadSheetMutation.error?.message}
        </Alert>
      )}

      {saveFeedback && (
        <Alert severity="success" role="status">
          {saveFeedback}
        </Alert>
      )}

      <Paper variant="outlined" sx={{ p: { xs: 2, sm: 3 } }}>
        <Box
          sx={{
            display: 'grid',
            gridTemplateColumns: { xs: '1fr', md: '1fr 240px' },
            gap: 2,
          }}
        >
          <TextField
            label={MENSAGENS.avaliacoes.campoTitulo}
            value={title}
            disabled={isReadOnly}
            fullWidth
            onChange={(e) => {
              setSaveFeedback(null);
              setIsDirty(true);
              setTitle(e.target.value);
            }}
          />

          <TextField
            label={MENSAGENS.avaliacoes.campoDataAplicacao}
            type="date"
            value={appliedOn}
            disabled={isReadOnly}
            fullWidth
            slotProps={{ inputLabel: { shrink: true } }}
            onChange={(e) => {
              setSaveFeedback(null);
              setIsDirty(true);
              setAppliedOn(e.target.value);
            }}
          />
        </Box>
      </Paper>

      {status === 'READY' ? (
        <Alert severity="success">
          {MENSAGENS.avaliacoes.editor.avaliacaoProntaAviso}
          {sheetCount > 0 ? ` ${MENSAGENS.avaliacoes.editor.bloqueadaPorFolhas}` : ''}
        </Alert>
      ) : displayedMissingItems.length === 0 ? (
        <Alert severity="success">{MENSAGENS.avaliacoes.editor.prontaParaMarcar}</Alert>
      ) : (
        <Alert severity="warning">
          <Typography variant="subtitle2" sx={{ fontWeight: 700, mb: 0.5 }}>
            {MENSAGENS.avaliacoes.editor.pendenciasTitulo} ({displayedMissingItems.length})
          </Typography>
          <Box component="ul" sx={{ m: 0, pl: 2.5 }}>
            {displayedMissingItems.map((item) => (
              <li key={item}>
                <Typography variant="body2">{item}</Typography>
              </li>
            ))}
          </Box>
        </Alert>
      )}

      <Box sx={{ display: 'flex', justifyContent: 'flex-end' }}>
        <Button size="small" variant="text" onClick={handleToggleAllQuestions}>
          {allExpanded
            ? MENSAGENS.avaliacoes.editor.botaoRecolherTodas
            : MENSAGENS.avaliacoes.editor.botaoExpandirTodas}
        </Button>
      </Box>

      <Stack spacing={2}>
        {questions.map((question) => (
          <QuestionCard
            key={question.number}
            question={question}
            expanded={Boolean(expandedQuestions[question.number])}
            readOnly={isReadOnly}
            isDrafting={activeDraftQuestion === question.number}
            isApproving={activeApproveQuestion === question.number}
            isBusy={isBusy}
            errorMessage={questionErrors[question.number] ?? null}
            onToggleExpand={handleToggleExpand}
            onChangeStatement={handleStatementChange}
            onChangeCorrectOption={handleCorrectOptionChange}
            onChangeOptionText={handleOptionTextChange}
            onChangeOptionJustification={handleOptionJustificationChange}
            onDraftJustifications={(num) => void handleDraftQuestion(num)}
            onApproveJustifications={(num) => void handleApproveQuestion(num)}
          />
        ))}
      </Stack>
    </Stack>
  );
}
