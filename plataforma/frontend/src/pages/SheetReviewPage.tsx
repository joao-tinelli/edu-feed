import {
  useEffect,
  useMemo,
  useRef,
  useState,
  useSyncExternalStore,
  type PointerEvent as ReactPointerEvent,
} from 'react';
import {
  Accordion,
  AccordionDetails,
  AccordionSummary,
  Alert,
  Autocomplete,
  Box,
  Button,
  Checkbox,
  Chip,
  CircularProgress,
  FormControlLabel,
  Paper,
  Stack,
  Tab,
  Tabs,
  TextField,
  Typography,
} from '@mui/material';
import { Link as RouterLink, useNavigate, useParams } from 'react-router-dom';
import { fetchSheetImageSourceApi } from '../api/sheets';
import type {
  AnswerSheetDetailDto,
  AnswerSheetStatus,
  Mark,
  SheetQuestionReviewDto,
  StudentDto,
} from '../api/types';
import { useStudentsQuery } from '../features/classroom/useClassrooms';
import {
  useMarkSheetReviewedMutation,
  useRegenerateSheetFeedbackMutation,
  useSheetDetailQuery,
  useUnpublishSheetMutation,
  useUpdateQuestionFeedbackMutation,
  useUpdateSheetAnswersMutation,
} from '../features/sheet/useSheets';
import { MENSAGENS } from '../utils/mensagens';

const ALL_MARKS: Mark[] = ['A', 'B', 'C', 'D', 'E', 'BLANK', 'MULTIPLE', 'ILLEGIBLE'];
const RESPONSIVE_BREAKPOINT_PX = 900;

function subscribeToViewportResize(callback: () => void) {
  if (typeof window === 'undefined') {
    return () => {};
  }
  window.addEventListener('resize', callback);
  return () => window.removeEventListener('resize', callback);
}

function useIsNarrowViewport(): boolean {
  return useSyncExternalStore(
    subscribeToViewportResize,
    () => (typeof window !== 'undefined' ? window.innerWidth < RESPONSIVE_BREAKPOINT_PX : false),
    () => false,
  );
}

function formatConfidencePct(value: number | null | undefined): string | null {
  if (value == null) return null;
  return `${Math.round(value * 100)}%`;
}

function statusChipColor(
  status: AnswerSheetStatus,
): 'default' | 'info' | 'warning' | 'error' | 'success' {
  switch (status) {
    case 'AWAITING_REVIEW':
      return 'warning';
    case 'REVIEWED':
    case 'PUBLISHED':
      return 'success';
    case 'FAILED':
      return 'error';
    default:
      return 'default';
  }
}

interface SheetPhotoViewerProps {
  sheetId: number;
  filename: string;
}

function SheetPhotoViewer({ sheetId, filename }: SheetPhotoViewerProps) {
  const [imageState, setImageState] = useState<{
    sheetId: number | null;
    url: string | null;
    error: string | null;
  }>({ sheetId: null, url: null, error: null });
  const [zoom, setZoom] = useState(1);
  const [offset, setOffset] = useState({ x: 0, y: 0 });
  const [isPanning, setIsPanning] = useState(false);
  const dragRef = useRef<{ active: boolean; startX: number; startY: number; origX: number; origY: number }>({
    active: false,
    startX: 0,
    startY: 0,
    origX: 0,
    origY: 0,
  });

  useEffect(() => {
    let cancelled = false;
    let revokeFn: (() => void) | null = null;

    fetchSheetImageSourceApi(sheetId)
      .then((res) => {
        if (cancelled) {
          res.revoke();
          return;
        }
        revokeFn = res.revoke;
        setImageState({ sheetId, url: res.url, error: null });
      })
      .catch((err: unknown) => {
        if (cancelled) return;
        const msg = err instanceof Error ? err.message : MENSAGENS.erros.inesperado;
        setImageState({ sheetId, url: null, error: msg });
      });

    return () => {
      cancelled = true;
      if (revokeFn) {
        revokeFn();
      }
    };
  }, [sheetId]);

  const handlePointerDown = (e: ReactPointerEvent<HTMLDivElement>) => {
    dragRef.current = {
      active: true,
      startX: e.clientX,
      startY: e.clientY,
      origX: offset.x,
      origY: offset.y,
    };
    setIsPanning(true);
  };

  const handlePointerMove = (e: ReactPointerEvent<HTMLDivElement>) => {
    if (!dragRef.current.active) return;
    const dx = e.clientX - dragRef.current.startX;
    const dy = e.clientY - dragRef.current.startY;
    setOffset({ x: dragRef.current.origX + dx, y: dragRef.current.origY + dy });
  };

  const handlePointerUp = () => {
    if (dragRef.current.active) {
      dragRef.current.active = false;
      setIsPanning(false);
    }
  };

  const isLoading = imageState.sheetId !== sheetId;

  return (
    <Paper variant="outlined" sx={{ p: 2 }}>
      <Stack spacing={1.5}>
        <Box
          sx={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            flexWrap: 'wrap',
            gap: 1,
          }}
        >
          <Typography variant="subtitle1" sx={{ fontWeight: 700 }}>
            {MENSAGENS.revisao.abaFoto}
          </Typography>
          <Box sx={{ display: 'flex', gap: 0.75, alignItems: 'center' }}>
            <Button
              size="small"
              variant="outlined"
              aria-label={MENSAGENS.revisao.zoomDiminuir}
              disabled={zoom <= 0.75}
              onClick={() => setZoom((z) => Math.max(0.75, Number((z - 0.25).toFixed(2))))}
            >
              −
            </Button>
            <Button
              size="small"
              variant="outlined"
              aria-label={MENSAGENS.revisao.zoomRedefinir}
              onClick={() => {
                setZoom(1);
                setOffset({ x: 0, y: 0 });
              }}
            >
              {Math.round(zoom * 100)}%
            </Button>
            <Button
              size="small"
              variant="outlined"
              aria-label={MENSAGENS.revisao.zoomAumentar}
              disabled={zoom >= 3}
              onClick={() => setZoom((z) => Math.min(3, Number((z + 0.25).toFixed(2))))}
            >
              +
            </Button>
          </Box>
        </Box>

        <Typography variant="caption" color="text.secondary">
          {MENSAGENS.revisao.zoomDica}
        </Typography>

        <Box
          onPointerDown={handlePointerDown}
          onPointerMove={handlePointerMove}
          onPointerUp={handlePointerUp}
          onPointerLeave={handlePointerUp}
          sx={{
            height: { xs: 420, md: 640 },
            overflow: 'hidden',
            borderRadius: 1,
            border: '1px solid',
            borderColor: 'divider',
            bgcolor: 'grey.100',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            cursor: zoom > 1 ? 'grab' : 'default',
            userSelect: 'none',
            touchAction: 'none',
          }}
        >
          {isLoading ? (
            <Stack spacing={1} sx={{ alignItems: 'center' }}>
              <CircularProgress size={24} />
              <Typography variant="body2">{MENSAGENS.revisao.fotoCarregando}</Typography>
            </Stack>
          ) : imageState.error ? (
            <Alert severity="error">{imageState.error}</Alert>
          ) : imageState.url ? (
            <Box
              component="img"
              src={imageState.url}
              alt={MENSAGENS.revisao.fotoAlt(filename)}
              draggable={false}
              sx={{
                maxWidth: '100%',
                maxHeight: '100%',
                objectFit: 'contain',
                transform: `translate(${offset.x}px, ${offset.y}px) scale(${zoom})`,
                transformOrigin: 'center center',
                transition: isPanning ? 'none' : 'transform 0.1s ease-out',
              }}
            />
          ) : null}
        </Box>
      </Stack>
    </Paper>
  );
}

interface QuestionReviewCardProps {
  question: SheetQuestionReviewDto;
  readOnly: boolean;
  updatingMark: boolean;
  savingFeedback: boolean;
  onSelectMark: (questionNumber: number, mark: Mark) => void;
  onSaveParagraph: (questionNumber: number, paragraph: string) => void;
}

function QuestionReviewCard({
  question,
  readOnly,
  updatingMark,
  savingFeedback,
  onSelectMark,
  onSaveParagraph,
}: QuestionReviewCardProps) {
  const [paragraphDraft, setParagraphDraft] = useState(question.feedback?.paragraph ?? '');

  const unresolvedFlags = useMemo(
    () => question.flags.filter((f) => !f.resolved),
    [question.flags],
  );
  const isStale = Boolean(question.feedback?.stale);
  const hasFeedbackPending = unresolvedFlags.some((f) => f.type === 'FEEDBACK_PENDING');
  const isHighlighted = unresolvedFlags.length > 0 || isStale || !question.feedback;

  const readingConfText = formatConfidencePct(question.readingConfidence);
  const readingLabel = question.readingMark
    ? MENSAGENS.folhas.marcacoes[question.readingMark]
    : '—';

  return (
    <Paper
      variant="outlined"
      data-testid={`review-question-card-${question.questionNumber}`}
      sx={{
        p: 2,
        borderWidth: isHighlighted ? 2 : 1,
        borderColor: isHighlighted ? 'warning.main' : 'divider',
      }}
    >
      <Stack spacing={1.5}>
        <Box
          sx={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            flexWrap: 'wrap',
            gap: 1,
          }}
        >
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, flexWrap: 'wrap' }}>
            <Typography variant="subtitle1" sx={{ fontWeight: 700 }}>
              {MENSAGENS.revisao.questaoTitulo(question.questionNumber)}
            </Typography>
            <Chip
              size="small"
              color="primary"
              variant="outlined"
              label={MENSAGENS.revisao.gabaritoOficial(question.correctOption)}
            />
            <Chip
              size="small"
              color={question.correct ? 'success' : 'default'}
              label={MENSAGENS.revisao.pontuacaoQuestao(question.correct)}
            />
            <Chip
              size="small"
              variant="outlined"
              label={MENSAGENS.revisao.leituraOriginal(readingLabel, readingConfText)}
            />
            <Chip
              size="small"
              color={question.answerSource === 'TEACHER' ? 'info' : 'default'}
              variant="outlined"
              label={MENSAGENS.revisao.fonteResposta[question.answerSource]}
            />
          </Box>

          {unresolvedFlags.length > 0 && (
            <Box sx={{ display: 'flex', gap: 0.5, flexWrap: 'wrap' }}>
              {unresolvedFlags.map((fl) => (
                <Chip
                  key={fl.id}
                  size="small"
                  color="warning"
                  label={MENSAGENS.folhas.sinaisTipos[fl.type]}
                />
              ))}
            </Box>
          )}
        </Box>

        <Typography variant="body2">{question.statement}</Typography>

        <Box
          role="group"
          aria-label={MENSAGENS.revisao.grupoMarcacaoAria(question.questionNumber)}
          sx={{ display: 'flex', gap: 0.75, flexWrap: 'wrap' }}
        >
          {ALL_MARKS.map((mark) => {
            const selected = question.currentMark === mark;
            return (
              <Button
                key={mark}
                size="small"
                variant={selected ? 'contained' : 'outlined'}
                color={selected ? 'primary' : 'inherit'}
                disabled={readOnly || updatingMark}
                aria-pressed={selected}
                onClick={() => {
                  if (!selected) {
                    onSelectMark(question.questionNumber, mark);
                  }
                }}
              >
                {MENSAGENS.folhas.marcacoes[mark]}
              </Button>
            );
          })}
        </Box>

        <Accordion disableGutters variant="outlined" sx={{ bgcolor: 'background.default' }}>
          <AccordionSummary>
            <Typography variant="body2" sx={{ fontWeight: 600 }}>
              {MENSAGENS.revisao.blocoDeterministicoResumo}
            </Typography>
          </AccordionSummary>
          <AccordionDetails>
            <Typography
              variant="body2"
              sx={{ whiteSpace: 'pre-wrap', fontFamily: 'monospace', fontSize: '0.82rem' }}
            >
              {question.deterministicBlock}
            </Typography>
          </AccordionDetails>
        </Accordion>

        {isStale && (
          <Alert severity="warning">{MENSAGENS.revisao.avisoParagrafoDesatualizado}</Alert>
        )}
        {!isStale && hasFeedbackPending && (
          <Alert severity="warning">{MENSAGENS.revisao.avisoFeedbackPendente}</Alert>
        )}

        <Stack spacing={1}>
          <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 1 }}>
            <Typography variant="caption" color="text.secondary">
              {question.feedback
                ? MENSAGENS.revisao.fonteFeedback[question.feedback.source]
                : 'Sem parágrafo gerado'}
            </Typography>
          </Box>
          <TextField
            multiline
            minRows={2}
            fullWidth
            size="small"
            disabled={readOnly || savingFeedback}
            label={MENSAGENS.revisao.campoParagrafoRotulo(question.questionNumber)}
            value={paragraphDraft}
            onChange={(e) => setParagraphDraft(e.target.value)}
          />
          {!readOnly && (
            <Box sx={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button
                size="small"
                variant="outlined"
                disabled={savingFeedback || paragraphDraft.trim().length === 0}
                onClick={() => onSaveParagraph(question.questionNumber, paragraphDraft)}
              >
                {savingFeedback
                  ? MENSAGENS.revisao.salvandoParagrafo
                  : MENSAGENS.revisao.botaoSalvarParagrafo}
              </Button>
            </Box>
          )}
        </Stack>
      </Stack>
    </Paper>
  );
}

interface ReadingAndFeedbackPanelProps {
  sheet: AnswerSheetDetailDto;
  students: StudentDto[];
  readOnly: boolean;
  onAssociateStudent: (studentId: number) => void;
  associatingStudent: boolean;
  onSelectMark: (questionNumber: number, mark: Mark) => void;
  updatingMark: boolean;
  onSaveParagraph: (questionNumber: number, paragraph: string) => void;
  savingFeedbackQuestion: number | null;
  onRegenerateFeedback: (replaceTeacherEdits: boolean) => void;
  regeneratingFeedback: boolean;
}

function ReadingAndFeedbackPanel({
  sheet,
  students,
  readOnly,
  onAssociateStudent,
  associatingStudent,
  onSelectMark,
  updatingMark,
  onSaveParagraph,
  savingFeedbackQuestion,
  onRegenerateFeedback,
  regeneratingFeedback,
}: ReadingAndFeedbackPanelProps) {
  const [selectedStudentId, setSelectedStudentId] = useState<number | null>(sheet.studentId);
  const [replaceTeacherEdits, setReplaceTeacherEdits] = useState(false);

  const selectedStudent = useMemo(
    () => students.find((s) => s.id === (selectedStudentId ?? sheet.studentId)) ?? null,
    [students, selectedStudentId, sheet.studentId],
  );

  const unresolvedSheetFlags = useMemo(
    () => sheet.sheetFlags.filter((f) => !f.resolved),
    [sheet.sheetFlags],
  );

  const raConfText = formatConfidencePct(sheet.reading?.raConfidence);

  return (
    <Stack spacing={2.5}>
      <Paper variant="outlined" sx={{ p: 2 }}>
        <Stack spacing={1.5}>
          <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 1 }}>
            <Typography variant="subtitle1" sx={{ fontWeight: 700 }}>
              {MENSAGENS.revisao.secaoAlunoTitulo}
            </Typography>
            {unresolvedSheetFlags.length > 0 && (
              <Box sx={{ display: 'flex', gap: 0.5, flexWrap: 'wrap' }}>
                {unresolvedSheetFlags.map((fl) => (
                  <Chip
                    key={fl.id}
                    size="small"
                    color="warning"
                    label={MENSAGENS.folhas.sinaisTipos[fl.type]}
                  />
                ))}
              </Box>
            )}
          </Box>

          <Typography variant="body2" sx={{ fontFamily: 'monospace' }}>
            {MENSAGENS.revisao.raLidoRotulo(sheet.reading?.raRead ?? null, raConfText)}
          </Typography>
          <Typography variant="body2" sx={{ fontWeight: 600 }}>
            {MENSAGENS.revisao.alunoAtualRotulo(sheet.studentName, sheet.studentRa)}
          </Typography>

          {!readOnly && (
            <Box sx={{ display: 'flex', gap: 1.5, alignItems: 'center', flexWrap: 'wrap' }}>
              <Autocomplete
                size="small"
                sx={{ flex: 1, minWidth: 240 }}
                options={students}
                value={selectedStudent}
                getOptionLabel={(opt) => `${opt.name} (${opt.ra})`}
                isOptionEqualToValue={(a, b) => a.id === b.id}
                onChange={(_, next) => setSelectedStudentId(next ? next.id : null)}
                renderInput={(inputParams) => (
                  <TextField
                    {...inputParams}
                    label={MENSAGENS.revisao.campoSelecionarAluno}
                  />
                )}
              />
              <Button
                variant="outlined"
                disabled={
                  associatingStudent ||
                  selectedStudent == null ||
                  selectedStudent.id === sheet.studentId
                }
                onClick={() => {
                  if (selectedStudent) {
                    onAssociateStudent(selectedStudent.id);
                  }
                }}
              >
                {associatingStudent
                  ? MENSAGENS.revisao.associandoAluno
                  : MENSAGENS.revisao.botaoAssociarAluno}
              </Button>
            </Box>
          )}
        </Stack>
      </Paper>

      <Paper variant="outlined" sx={{ p: 2 }}>
        <Box
          sx={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            flexWrap: 'wrap',
            gap: 1.5,
          }}
        >
          <Typography variant="subtitle1" sx={{ fontWeight: 700 }}>
            {MENSAGENS.revisao.secaoFeedbackGlobalTitulo}
          </Typography>

          {!readOnly && (
            <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, flexWrap: 'wrap' }}>
              <FormControlLabel
                control={
                  <Checkbox
                    size="small"
                    checked={replaceTeacherEdits}
                    onChange={(e) => setReplaceTeacherEdits(e.target.checked)}
                  />
                }
                label={
                  <Typography variant="body2">
                    {MENSAGENS.revisao.substituirEditadosRotulo}
                  </Typography>
                }
              />
              <Button
                size="small"
                variant="outlined"
                disabled={regeneratingFeedback}
                onClick={() => onRegenerateFeedback(replaceTeacherEdits)}
              >
                {regeneratingFeedback
                  ? MENSAGENS.revisao.regenerandoFeedback
                  : MENSAGENS.revisao.botaoRegenerarFeedback}
              </Button>
            </Box>
          )}
        </Box>
      </Paper>

      <Stack spacing={2}>
        {sheet.questions.map((q) => (
          <QuestionReviewCard
            key={`${sheet.id}-${q.questionNumber}-${q.feedback?.updatedAt ?? 'empty'}-${q.feedback?.stale ?? false}`}
            question={q}
            readOnly={readOnly}
            updatingMark={updatingMark}
            savingFeedback={savingFeedbackQuestion === q.questionNumber}
            onSelectMark={onSelectMark}
            onSaveParagraph={onSaveParagraph}
          />
        ))}
      </Stack>
    </Stack>
  );
}

export function SheetReviewPage() {
  const params = useParams<{ sheetId: string }>();
  const sheetId = Number(params.sheetId);
  const navigate = useNavigate();
  const isNarrow = useIsNarrowViewport();

  const sheetQuery = useSheetDetailQuery(sheetId);
  const classroomId = sheetQuery.data?.classroomId ?? 0;
  const studentsQuery = useStudentsQuery(classroomId);

  const updateAnswersMutation = useUpdateSheetAnswersMutation(sheetId);
  const updateFeedbackMutation = useUpdateQuestionFeedbackMutation(sheetId);
  const regenerateFeedbackMutation = useRegenerateSheetFeedbackMutation(sheetId);
  const markReviewedMutation = useMarkSheetReviewedMutation(sheetId);
  const unpublishMutation = useUnpublishSheetMutation(sheetQuery.data?.assessmentId);

  const [activeTab, setActiveTab] = useState<'photo' | 'reading'>('photo');
  const [savingFeedbackQuestion, setSavingFeedbackQuestion] = useState<number | null>(null);

  if (sheetQuery.isPending) {
    return (
      <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, py: 4 }}>
        <CircularProgress size={24} />
        <Typography variant="body1">{MENSAGENS.app.carregando}</Typography>
      </Box>
    );
  }

  if (sheetQuery.error || !sheetQuery.data) {
    return (
      <Stack spacing={2} sx={{ alignItems: 'flex-start' }}>
        <Alert severity="error" role="alert">
          {sheetQuery.error?.message ?? MENSAGENS.erros.inesperado}
        </Alert>
        <Button component={RouterLink} to="/professor/turmas" variant="outlined">
          {MENSAGENS.alunos.voltarTurmas}
        </Button>
      </Stack>
    );
  }

  const sheet = sheetQuery.data;
  const readOnly = sheet.status === 'PUBLISHED';

  const handleAssociateStudent = (studentId: number) => {
    updateAnswersMutation.mutate({ studentId });
  };

  const handleSelectMark = (questionNumber: number, mark: Mark) => {
    updateAnswersMutation.mutate({
      answers: [{ questionNumber, mark }],
    });
  };

  const handleSaveParagraph = (questionNumber: number, paragraph: string) => {
    setSavingFeedbackQuestion(questionNumber);
    updateFeedbackMutation.mutate(
      { questionNumber, payload: { paragraph } },
      { onSettled: () => setSavingFeedbackQuestion(null) },
    );
  };

  const handleMarkReviewed = (goToNext: boolean) => {
    markReviewedMutation.mutate(undefined, {
      onSuccess: (updated) => {
        if (goToNext) {
          const targetNext = updated.nextPendingSheetId ?? updated.nextSheetId;
          if (targetNext) {
            navigate(`/professor/folhas/${targetNext}/revisao`);
          } else {
            navigate(`/professor/avaliacoes/${updated.assessmentId}/folhas`);
          }
        }
      },
    });
  };

  const activeError =
    markReviewedMutation.error ??
    updateAnswersMutation.error ??
    updateFeedbackMutation.error ??
    regenerateFeedbackMutation.error ??
    unpublishMutation.error;

  const photoNode = (
    <SheetPhotoViewer sheetId={sheet.id} filename={sheet.originalFilename} />
  );

  const readingNode = (
    <ReadingAndFeedbackPanel
      key={`${sheet.id}-${sheet.studentId ?? 'none'}`}
      sheet={sheet}
      students={studentsQuery.data ?? []}
      readOnly={readOnly}
      onAssociateStudent={handleAssociateStudent}
      associatingStudent={updateAnswersMutation.isPending}
      onSelectMark={handleSelectMark}
      updatingMark={updateAnswersMutation.isPending}
      onSaveParagraph={handleSaveParagraph}
      savingFeedbackQuestion={savingFeedbackQuestion}
      onRegenerateFeedback={(replaceAll) => regenerateFeedbackMutation.mutate(replaceAll)}
      regeneratingFeedback={regenerateFeedbackMutation.isPending}
    />
  );

  return (
    <Stack spacing={2.5}>
      <Box>
        <Button
          component={RouterLink}
          to={`/professor/avaliacoes/${sheet.assessmentId}/folhas`}
          size="small"
          sx={{ mb: 1 }}
        >
          ← {MENSAGENS.revisao.voltarFila}
        </Button>

        <Box
          sx={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            flexWrap: 'wrap',
            gap: 1.5,
          }}
        >
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, flexWrap: 'wrap' }}>
            <Typography variant="h4" component="h1">
              {MENSAGENS.revisao.titulo(sheet.originalFilename)}
            </Typography>
            <Chip
              color={statusChipColor(sheet.status)}
              label={MENSAGENS.folhas.status[sheet.status]}
            />
            <Chip
              color="primary"
              label={`${MENSAGENS.folhas.colunas.nota}: ${
                sheet.score !== null ? MENSAGENS.folhas.notaFormato(sheet.score) : MENSAGENS.folhas.semNota
              }`}
            />
          </Box>

          <Box sx={{ display: 'flex', gap: 1, flexWrap: 'wrap' }}>
            <Button
              size="small"
              variant="outlined"
              disabled={sheet.previousSheetId == null}
              onClick={() => {
                if (sheet.previousSheetId != null) {
                  navigate(`/professor/folhas/${sheet.previousSheetId}/revisao`);
                }
              }}
            >
              {MENSAGENS.revisao.botaoAnterior}
            </Button>
            <Button
              size="small"
              variant="outlined"
              disabled={sheet.nextSheetId == null}
              onClick={() => {
                if (sheet.nextSheetId != null) {
                  navigate(`/professor/folhas/${sheet.nextSheetId}/revisao`);
                }
              }}
            >
              {MENSAGENS.revisao.botaoProxima}
            </Button>

            {readOnly ? (
              <Button
                size="small"
                color="warning"
                variant="contained"
                disabled={unpublishMutation.isPending}
                onClick={() => unpublishMutation.mutate(sheet.id)}
              >
                {unpublishMutation.isPending
                  ? MENSAGENS.folhas.despublicando
                  : MENSAGENS.folhas.botaoDespublicar}
              </Button>
            ) : (
              <>
                <Button
                  size="small"
                  variant="outlined"
                  color="success"
                  disabled={!sheet.canMarkReviewed || markReviewedMutation.isPending}
                  onClick={() => handleMarkReviewed(false)}
                >
                  {markReviewedMutation.isPending
                    ? MENSAGENS.revisao.salvandoRevisao
                    : MENSAGENS.revisao.botaoMarcarRevisada}
                </Button>
                <Button
                  size="small"
                  variant="contained"
                  color="success"
                  disabled={!sheet.canMarkReviewed || markReviewedMutation.isPending}
                  onClick={() => handleMarkReviewed(true)}
                >
                  {markReviewedMutation.isPending
                    ? MENSAGENS.revisao.salvandoRevisao
                    : MENSAGENS.revisao.botaoRevisarEProxima}
                </Button>
              </>
            )}
          </Box>
        </Box>

        <Typography variant="subtitle2" color="text.secondary">
          {sheet.assessmentTitle} · {sheet.classroomName} ({sheet.classroomTerm})
        </Typography>
      </Box>

      {readOnly && (
        <Alert severity="info">{MENSAGENS.revisao.publicadaAviso}</Alert>
      )}

      {!readOnly && sheet.reviewBlockers.length > 0 && (
        <Alert severity="warning">
          <Typography variant="subtitle2" sx={{ fontWeight: 700 }}>
            {MENSAGENS.revisao.pendenciasTitulo}
          </Typography>
          <Box component="ul" sx={{ m: 0, pl: 2.5 }}>
            {sheet.reviewBlockers.map((item, idx) => (
              <li key={idx}>
                <Typography variant="body2">{item}</Typography>
              </li>
            ))}
          </Box>
        </Alert>
      )}

      {activeError && (
        <Alert severity="error" role="alert">
          {activeError.message}
        </Alert>
      )}

      {isNarrow ? (
        <Box data-testid="review-layout-tabs">
          <Paper variant="outlined" sx={{ mb: 2 }}>
            <Tabs
              value={activeTab}
              onChange={(_, next: 'photo' | 'reading') => setActiveTab(next)}
              variant="fullWidth"
            >
              <Tab value="photo" label={MENSAGENS.revisao.abaFoto} />
              <Tab value="reading" label={MENSAGENS.revisao.abaLeitura} />
            </Tabs>
          </Paper>
          {activeTab === 'photo' ? photoNode : readingNode}
        </Box>
      ) : (
        <Box
          data-testid="review-layout-side-by-side"
          sx={{
            display: 'grid',
            gridTemplateColumns: 'minmax(340px, 5fr) minmax(420px, 7fr)',
            gap: 2.5,
            alignItems: 'start',
          }}
        >
          <Box sx={{ position: 'sticky', top: 16 }}>{photoNode}</Box>
          <Box>{readingNode}</Box>
        </Box>
      )}
    </Stack>
  );
}
