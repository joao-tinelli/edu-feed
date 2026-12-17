import { useMemo, useRef, useState, type DragEvent } from 'react';
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  FormControl,
  InputLabel,
  LinearProgress,
  MenuItem,
  Paper,
  Select,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';
import { Link as RouterLink, useParams } from 'react-router-dom';
import type { AnswerSheetStatus, UploadBatchResultDto } from '../api/types';
import { useAssessmentDetailQuery } from '../features/assessment/useAssessments';
import {
  hasActiveQueueSheets,
  useAssessmentSheetsQuery,
  useReprocessSheetMutation,
  useUploadAnswerSheetsMutation,
} from '../features/sheet/useSheets';
import { MENSAGENS } from '../utils/mensagens';

const ALL_STATUSES: AnswerSheetStatus[] = [
  'QUEUED',
  'PROCESSING',
  'UNAVAILABLE',
  'FAILED',
  'AWAITING_REVIEW',
  'REVIEWED',
  'PUBLISHED',
];

function sheetStatusColor(
  status: AnswerSheetStatus,
): 'default' | 'info' | 'warning' | 'error' | 'success' {
  switch (status) {
    case 'QUEUED':
      return 'default';
    case 'PROCESSING':
      return 'info';
    case 'UNAVAILABLE':
      return 'warning';
    case 'FAILED':
      return 'error';
    case 'AWAITING_REVIEW':
      return 'warning';
    case 'REVIEWED':
    case 'PUBLISHED':
      return 'success';
  }
}

export function AssessmentSheetsPage() {
  const params = useParams<{ assessmentId: string }>();
  const assessmentId = Number(params.assessmentId);

  const assessmentQuery = useAssessmentDetailQuery(assessmentId);
  const sheetsQuery = useAssessmentSheetsQuery(assessmentId);
  const uploadMutation = useUploadAnswerSheetsMutation(assessmentId);
  const reprocessMutation = useReprocessSheetMutation(assessmentId);

  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [selectedFiles, setSelectedFiles] = useState<File[]>([]);
  const [isDragging, setIsDragging] = useState(false);
  const [lastUploadResult, setLastUploadResult] = useState<UploadBatchResultDto | null>(null);
  const [statusFilter, setStatusFilter] = useState<AnswerSheetStatus | 'ALL'>('ALL');
  const [reprocessingId, setReprocessingId] = useState<number | null>(null);

  const allSheets = useMemo(() => sheetsQuery.data ?? [], [sheetsQuery.data]);
  const isPolling = useMemo(() => hasActiveQueueSheets(allSheets), [allSheets]);

  const countsByStatus = useMemo(() => {
    const counts: Record<AnswerSheetStatus, number> = {
      QUEUED: 0,
      PROCESSING: 0,
      UNAVAILABLE: 0,
      FAILED: 0,
      AWAITING_REVIEW: 0,
      REVIEWED: 0,
      PUBLISHED: 0,
    };
    for (const s of allSheets) {
      counts[s.status] = (counts[s.status] ?? 0) + 1;
    }
    return counts;
  }, [allSheets]);

  const visibleSheets = useMemo(() => {
    if (statusFilter === 'ALL') return allSheets;
    return allSheets.filter((s) => s.status === statusFilter);
  }, [allSheets, statusFilter]);

  const handleFilesAdded = (fileList: FileList | null) => {
    if (!fileList || fileList.length === 0) return;
    const incoming = Array.from(fileList);
    setSelectedFiles((prev) => [...prev, ...incoming]);
  };

  const handleDrop = (event: DragEvent<HTMLDivElement>) => {
    event.preventDefault();
    setIsDragging(false);
    handleFilesAdded(event.dataTransfer.files);
  };

  const handleSendFiles = () => {
    if (selectedFiles.length === 0) return;
    uploadMutation.mutate(selectedFiles, {
      onSuccess: (result) => {
        setLastUploadResult(result);
        setSelectedFiles([]);
        if (fileInputRef.current) {
          fileInputRef.current.value = '';
        }
      },
    });
  };

  const handleReprocess = (sheetId: number) => {
    setReprocessingId(sheetId);
    reprocessMutation.mutate(sheetId, {
      onSettled: () => setReprocessingId(null),
    });
  };

  if (assessmentQuery.isPending) {
    return (
      <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, py: 4 }}>
        <CircularProgress size={24} />
        <Typography variant="body1">{MENSAGENS.app.carregando}</Typography>
      </Box>
    );
  }

  if (assessmentQuery.error || !assessmentQuery.data) {
    return (
      <Stack spacing={2} sx={{ alignItems: 'flex-start' }}>
        <Alert severity="error" role="alert">
          {assessmentQuery.error?.message ?? MENSAGENS.erros.inesperado}
        </Alert>
        <Button component={RouterLink} to="/professor/turmas" variant="outlined">
          {MENSAGENS.alunos.voltarTurmas}
        </Button>
      </Stack>
    );
  }

  const assessment = assessmentQuery.data;

  return (
    <Stack spacing={3}>
      <Box>
        <Box sx={{ display: 'flex', gap: 1, flexWrap: 'wrap', mb: 1 }}>
          <Button
            component={RouterLink}
            to={`/professor/turmas/${assessment.classroomId}/avaliacoes`}
            size="small"
          >
            ← {MENSAGENS.avaliacoes.voltarAvaliacoes}
          </Button>
          <Button
            component={RouterLink}
            to={`/professor/avaliacoes/${assessment.id}`}
            size="small"
          >
            {MENSAGENS.folhas.voltarEditor}
          </Button>
        </Box>

        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, flexWrap: 'wrap' }}>
          <Typography variant="h4" component="h1">
            {MENSAGENS.folhas.titulo} — {assessment.title}
          </Typography>
          <Chip
            color={assessment.status === 'READY' ? 'success' : 'default'}
            label={MENSAGENS.avaliacoes.status[assessment.status]}
          />
        </Box>
        <Typography variant="subtitle2" color="text.secondary">
          {assessment.classroomName} ({assessment.classroomTerm})
        </Typography>
      </Box>

      {assessment.status !== 'READY' ? (
        <Alert
          severity="warning"
          action={
            <Button
              component={RouterLink}
              to={`/professor/avaliacoes/${assessment.id}`}
              color="inherit"
              size="small"
            >
              {MENSAGENS.avaliacoes.abrirEditor}
            </Button>
          }
        >
          {MENSAGENS.folhas.avaliacaoRascunhoAviso}
        </Alert>
      ) : (
        <Paper variant="outlined" sx={{ p: { xs: 2, sm: 3 } }}>
          <Stack spacing={2}>
            <Alert severity="info">
              <Typography variant="subtitle2" sx={{ fontWeight: 700 }}>
                {MENSAGENS.folhas.orientacaoTitulo}
              </Typography>
              <Typography variant="body2">{MENSAGENS.folhas.orientacaoTexto}</Typography>
            </Alert>

            <Box
              onDragOver={(e) => {
                e.preventDefault();
                setIsDragging(true);
              }}
              onDragLeave={() => setIsDragging(false)}
              onDrop={handleDrop}
              sx={{
                p: 3,
                borderRadius: 1,
                border: '2px dashed',
                borderColor: isDragging ? 'primary.main' : 'divider',
                bgcolor: isDragging ? 'action.hover' : 'background.default',
                textAlign: 'center',
              }}
            >
              <Stack spacing={1.5} sx={{ alignItems: 'center' }}>
                <Typography variant="body1">{MENSAGENS.folhas.dropzoneInstrucao}</Typography>
                <Button variant="outlined" component="label" disabled={uploadMutation.isPending}>
                  {MENSAGENS.folhas.campoArquivos}
                  <input
                    ref={fileInputRef}
                    hidden
                    type="file"
                    multiple
                    accept="image/jpeg,image/png"
                    aria-label={MENSAGENS.folhas.campoArquivos}
                    onChange={(e) => handleFilesAdded(e.target.files)}
                  />
                </Button>
              </Stack>
            </Box>

            {selectedFiles.length > 0 && (
              <Box
                sx={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  flexWrap: 'wrap',
                  gap: 1.5,
                }}
              >
                <Typography variant="body2" sx={{ fontWeight: 600 }}>
                  {MENSAGENS.folhas.arquivosSelecionados(selectedFiles.length)}
                </Typography>
                <Box sx={{ display: 'flex', gap: 1 }}>
                  <Button
                    size="small"
                    disabled={uploadMutation.isPending}
                    onClick={() => {
                      setSelectedFiles([]);
                      if (fileInputRef.current) fileInputRef.current.value = '';
                    }}
                  >
                    {MENSAGENS.folhas.botaoLimparSelecao}
                  </Button>
                  <Button
                    variant="contained"
                    disabled={uploadMutation.isPending}
                    onClick={handleSendFiles}
                  >
                    {uploadMutation.isPending
                      ? MENSAGENS.folhas.enviandoFotos
                      : MENSAGENS.folhas.botaoEnviarFotos}
                  </Button>
                </Box>
              </Box>
            )}

            {uploadMutation.isPending && (
              <Box aria-label={MENSAGENS.folhas.enviandoFotos}>
                <LinearProgress />
              </Box>
            )}

            {uploadMutation.error && (
              <Alert severity="error" role="alert">
                {uploadMutation.error.message}
              </Alert>
            )}

            {lastUploadResult && (
              <Alert
                severity={lastUploadResult.rejectedCount > 0 ? 'warning' : 'success'}
                role="status"
              >
                <Typography variant="subtitle2" sx={{ fontWeight: 700 }}>
                  {MENSAGENS.folhas.resumoEnvio(
                    lastUploadResult.acceptedCount,
                    lastUploadResult.rejectedCount,
                  )}
                </Typography>
                {lastUploadResult.rejected.length > 0 && (
                  <Box sx={{ mt: 1 }}>
                    <Typography variant="body2" sx={{ fontWeight: 600 }}>
                      {MENSAGENS.folhas.rejeitadosTitulo}:
                    </Typography>
                    <Box component="ul" sx={{ m: 0, pl: 2.5 }}>
                      {lastUploadResult.rejected.map((rej, idx) => (
                        <li key={`${rej.filename}-${idx}`}>
                          <Typography variant="body2">
                            <strong>{rej.filename}</strong>: {rej.reason}
                          </Typography>
                        </li>
                      ))}
                    </Box>
                  </Box>
                )}
              </Alert>
            )}
          </Stack>
        </Paper>
      )}

      {reprocessMutation.error && (
        <Alert severity="error" role="alert">
          {reprocessMutation.error.message}
        </Alert>
      )}

      <Paper variant="outlined" sx={{ p: 2 }}>
        <Stack spacing={2}>
          <Box
            sx={{
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              flexWrap: 'wrap',
              gap: 1.5,
            }}
          >
            <Box sx={{ display: 'flex', gap: 1, flexWrap: 'wrap' }}>
              {ALL_STATUSES.map((st) => (
                <Chip
                  key={st}
                  size="small"
                  color={sheetStatusColor(st)}
                  variant={statusFilter === st ? 'filled' : 'outlined'}
                  label={`${MENSAGENS.folhas.status[st]}: ${countsByStatus[st]}`}
                  onClick={() => setStatusFilter((prev) => (prev === st ? 'ALL' : st))}
                />
              ))}
            </Box>

            <FormControl size="small" sx={{ minWidth: 210 }}>
              <InputLabel id="sheet-status-filter-label">
                {MENSAGENS.folhas.filtroStatusRotulo}
              </InputLabel>
              <Select
                labelId="sheet-status-filter-label"
                label={MENSAGENS.folhas.filtroStatusRotulo}
                value={statusFilter}
                onChange={(e) =>
                  setStatusFilter(e.target.value as AnswerSheetStatus | 'ALL')
                }
              >
                <MenuItem value="ALL">{MENSAGENS.folhas.filtroTodos}</MenuItem>
                {ALL_STATUSES.map((st) => (
                  <MenuItem key={st} value={st}>
                    {MENSAGENS.folhas.status[st]}
                  </MenuItem>
                ))}
              </Select>
            </FormControl>
          </Box>

          {isPolling && (
            <Typography variant="caption" color="text.secondary">
              {MENSAGENS.folhas.pollingAtivo}
            </Typography>
          )}
        </Stack>
      </Paper>

      {sheetsQuery.isPending ? (
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, py: 4 }}>
          <CircularProgress size={24} />
          <Typography variant="body1">{MENSAGENS.app.carregando}</Typography>
        </Box>
      ) : sheetsQuery.error ? (
        <Alert severity="error" role="alert">
          {sheetsQuery.error.message}
        </Alert>
      ) : visibleSheets.length === 0 ? (
        <Paper variant="outlined" sx={{ p: 4 }}>
          <Typography variant="body1" color="text.secondary">
            {MENSAGENS.folhas.vazio}
          </Typography>
        </Paper>
      ) : (
        <TableContainer component={Paper} variant="outlined">
          <Table aria-label={MENSAGENS.folhas.titulo}>
            <TableHead>
              <TableRow>
                <TableCell>{MENSAGENS.folhas.colunas.arquivo}</TableCell>
                <TableCell>{MENSAGENS.folhas.colunas.raLido}</TableCell>
                <TableCell>{MENSAGENS.folhas.colunas.aluno}</TableCell>
                <TableCell align="right">{MENSAGENS.folhas.colunas.nota}</TableCell>
                <TableCell align="right">{MENSAGENS.folhas.colunas.sinais}</TableCell>
                <TableCell>{MENSAGENS.folhas.colunas.status}</TableCell>
                <TableCell align="right">{MENSAGENS.folhas.colunas.tentativas}</TableCell>
                <TableCell>{MENSAGENS.folhas.colunas.detalhe}</TableCell>
                <TableCell align="right">{MENSAGENS.folhas.colunas.acoes}</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {visibleSheets.map((sheet) => (
                <TableRow key={sheet.id}>
                  <TableCell sx={{ fontWeight: 600 }}>{sheet.originalFilename}</TableCell>
                  <TableCell sx={{ fontFamily: 'monospace' }}>
                    {sheet.raRead ?? MENSAGENS.folhas.semRaLido}
                  </TableCell>
                  <TableCell>
                    {sheet.studentName
                      ? `${sheet.studentName} (${sheet.studentRa})`
                      : MENSAGENS.folhas.semAlunoAssociado}
                  </TableCell>
                  <TableCell align="right" sx={{ fontWeight: sheet.score !== null ? 600 : 400 }}>
                    {sheet.score !== null
                      ? MENSAGENS.folhas.notaFormato(sheet.score)
                      : MENSAGENS.folhas.semNota}
                  </TableCell>
                  <TableCell align="right">
                    {sheet.flagCount > 0 ? (
                      <Chip
                        size="small"
                        color="warning"
                        variant="outlined"
                        label={MENSAGENS.folhas.sinaisContagem(sheet.flagCount)}
                      />
                    ) : (
                      MENSAGENS.folhas.semSinais
                    )}
                  </TableCell>
                  <TableCell>
                    <Chip
                      size="small"
                      color={sheetStatusColor(sheet.status)}
                      label={MENSAGENS.folhas.status[sheet.status]}
                    />
                  </TableCell>
                  <TableCell align="right">{sheet.attempts}</TableCell>
                  <TableCell>{sheet.lastError ?? '—'}</TableCell>
                  <TableCell align="right">
                    {sheet.status === 'FAILED' && (
                      <Button
                        size="small"
                        variant="outlined"
                        disabled={reprocessMutation.isPending}
                        onClick={() => handleReprocess(sheet.id)}
                      >
                        {reprocessingId === sheet.id
                          ? MENSAGENS.folhas.reprocessando
                          : MENSAGENS.folhas.botaoReprocessar}
                      </Button>
                    )}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      )}
    </Stack>
  );
}
