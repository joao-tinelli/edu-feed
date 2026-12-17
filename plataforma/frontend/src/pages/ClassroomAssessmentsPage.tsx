import { useEffect, useState } from 'react';
import { zodResolver } from '@hookform/resolvers/zod';
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Paper,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TextField,
  Typography,
} from '@mui/material';
import { useForm } from 'react-hook-form';
import { Link as RouterLink, useParams } from 'react-router-dom';
import type { AssessmentStatus } from '../api/types';
import {
  createAssessmentSchema,
  type CreateAssessmentFormData,
} from '../features/assessment/schemas';
import {
  useClassroomAssessmentsQuery,
  useCreateAssessmentMutation,
  useDownloadAnswerSheetMutation,
} from '../features/assessment/useAssessments';
import { useClassroomDetailQuery } from '../features/classroom/useClassrooms';
import { MENSAGENS } from '../utils/mensagens';

function statusChipColor(status: AssessmentStatus): 'default' | 'success' {
  return status === 'READY' ? 'success' : 'default';
}

function formatAppliedOn(appliedOn: string | null): string {
  if (!appliedOn) {
    return MENSAGENS.avaliacoes.semData;
  }
  const [year, month, day] = appliedOn.split('-');
  if (year && month && day) {
    return `${day}/${month}/${year}`;
  }
  return appliedOn;
}

export function ClassroomAssessmentsPage() {
  const params = useParams<{ classroomId: string }>();
  const classroomId = Number(params.classroomId);

  const classroomQuery = useClassroomDetailQuery(classroomId);
  const assessmentsQuery = useClassroomAssessmentsQuery(classroomId);
  const createMutation = useCreateAssessmentMutation(classroomId);
  const downloadSheetMutation = useDownloadAnswerSheetMutation();

  const [createOpen, setCreateOpen] = useState(false);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<CreateAssessmentFormData>({
    resolver: zodResolver(createAssessmentSchema),
    defaultValues: { title: '', appliedOn: '' },
  });

  useEffect(() => {
    if (createOpen) {
      reset({ title: '', appliedOn: '' });
    }
  }, [createOpen, reset]);

  const handleOpenCreate = () => {
    createMutation.reset();
    setCreateOpen(true);
  };

  const handleCreateSubmit = (values: CreateAssessmentFormData) => {
    createMutation.mutate(
      {
        title: values.title.trim(),
        appliedOn: values.appliedOn.trim() ? values.appliedOn.trim() : null,
      },
      {
        onSuccess: () => setCreateOpen(false),
      },
    );
  };

  if (classroomQuery.isPending) {
    return (
      <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, py: 4 }}>
        <CircularProgress size={24} />
        <Typography variant="body1">{MENSAGENS.app.carregando}</Typography>
      </Box>
    );
  }

  if (classroomQuery.error || !classroomQuery.data) {
    return (
      <Stack spacing={2} sx={{ alignItems: 'flex-start' }}>
        <Alert severity="error" role="alert">
          {classroomQuery.error?.message ?? MENSAGENS.erros.inesperado}
        </Alert>
        <Button component={RouterLink} to="/professor/turmas" variant="outlined">
          {MENSAGENS.alunos.voltarTurmas}
        </Button>
      </Stack>
    );
  }

  const classroom = classroomQuery.data;

  return (
    <Stack spacing={3}>
      <Box>
        <Button component={RouterLink} to="/professor/turmas" size="small" sx={{ mb: 1 }}>
          ← {MENSAGENS.alunos.voltarTurmas}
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
            <Typography variant="h4" component="h1">
              {MENSAGENS.avaliacoes.tituloLista} — {classroom.name}
            </Typography>
            <Typography variant="subtitle2" color="text.secondary">
              {classroom.term} · {MENSAGENS.avaliacoes.subtituloLista}
            </Typography>
          </Box>

          <Box sx={{ display: 'flex', gap: 1, flexWrap: 'wrap' }}>
            <Button variant="contained" onClick={handleOpenCreate}>
              {MENSAGENS.avaliacoes.botaoNova}
            </Button>
            <Button
              variant="outlined"
              disabled={downloadSheetMutation.isPending}
              onClick={() => downloadSheetMutation.mutate()}
            >
              {downloadSheetMutation.isPending
                ? MENSAGENS.avaliacoes.baixandoFolha
                : MENSAGENS.avaliacoes.botaoBaixarFolha}
            </Button>
            <Button
              component={RouterLink}
              to={`/professor/turmas/${classroom.id}`}
              variant="outlined"
              color="secondary"
            >
              {MENSAGENS.avaliacoes.botaoVerAlunos}
            </Button>
          </Box>
        </Box>
      </Box>

      {downloadSheetMutation.error && (
        <Alert severity="error" role="alert">
          {downloadSheetMutation.error.message}
        </Alert>
      )}

      {assessmentsQuery.isPending ? (
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, py: 4 }}>
          <CircularProgress size={24} />
          <Typography variant="body1">{MENSAGENS.app.carregando}</Typography>
        </Box>
      ) : assessmentsQuery.error ? (
        <Alert severity="error" role="alert">
          {assessmentsQuery.error.message}
        </Alert>
      ) : !assessmentsQuery.data || assessmentsQuery.data.length === 0 ? (
        <Paper variant="outlined" sx={{ p: 4 }}>
          <Typography variant="body1" color="text.secondary">
            {MENSAGENS.avaliacoes.vazio}
          </Typography>
        </Paper>
      ) : (
        <TableContainer component={Paper} variant="outlined">
          <Table aria-label={MENSAGENS.avaliacoes.tituloLista}>
            <TableHead>
              <TableRow>
                <TableCell>{MENSAGENS.avaliacoes.colunas.titulo}</TableCell>
                <TableCell>{MENSAGENS.avaliacoes.colunas.data}</TableCell>
                <TableCell>{MENSAGENS.avaliacoes.colunas.status}</TableCell>
                <TableCell align="right">{MENSAGENS.avaliacoes.colunas.folhas}</TableCell>
                <TableCell align="right">{MENSAGENS.avaliacoes.colunas.acoes}</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {assessmentsQuery.data.map((assessment) => (
                <TableRow key={assessment.id}>
                  <TableCell sx={{ fontWeight: 600 }}>{assessment.title}</TableCell>
                  <TableCell>{formatAppliedOn(assessment.appliedOn)}</TableCell>
                  <TableCell>
                    <Chip
                      size="small"
                      color={statusChipColor(assessment.status)}
                      label={MENSAGENS.avaliacoes.status[assessment.status]}
                    />
                  </TableCell>
                  <TableCell align="right">{assessment.sheetCount}</TableCell>
                  <TableCell align="right">
                    <Box sx={{ display: 'inline-flex', gap: 1, flexWrap: 'wrap' }}>
                      <Button
                        component={RouterLink}
                        to={`/professor/avaliacoes/${assessment.id}`}
                        size="small"
                        variant="outlined"
                      >
                        {MENSAGENS.avaliacoes.abrirEditor}
                      </Button>
                      <Button
                        component={RouterLink}
                        to={`/professor/avaliacoes/${assessment.id}/folhas`}
                        size="small"
                        variant="contained"
                        color="secondary"
                      >
                        {MENSAGENS.avaliacoes.abrirFolhas}
                      </Button>
                    </Box>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      )}

      <Dialog
        open={createOpen}
        onClose={createMutation.isPending ? undefined : () => setCreateOpen(false)}
        fullWidth
        maxWidth="sm"
      >
        <DialogTitle>{MENSAGENS.avaliacoes.dialogoCriarTitulo}</DialogTitle>
        <DialogContent>
          <Stack
            spacing={2}
            component="form"
            id="create-assessment-form"
            onSubmit={handleSubmit(handleCreateSubmit)}
            noValidate
            sx={{ pt: 1 }}
          >
            {createMutation.error && (
              <Alert severity="error" role="alert">
                {createMutation.error.message}
              </Alert>
            )}

            <TextField
              label={MENSAGENS.avaliacoes.campoTitulo}
              fullWidth
              error={Boolean(errors.title)}
              helperText={errors.title?.message}
              {...register('title')}
            />

            <TextField
              label={MENSAGENS.avaliacoes.campoDataAplicacao}
              type="date"
              fullWidth
              slotProps={{ inputLabel: { shrink: true } }}
              error={Boolean(errors.appliedOn)}
              helperText={errors.appliedOn?.message}
              {...register('appliedOn')}
            />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setCreateOpen(false)} disabled={createMutation.isPending}>
            {MENSAGENS.app.cancelar}
          </Button>
          <Button
            type="submit"
            form="create-assessment-form"
            variant="contained"
            disabled={createMutation.isPending}
          >
            {createMutation.isPending ? MENSAGENS.avaliacoes.criando : MENSAGENS.app.salvar}
          </Button>
        </DialogActions>
      </Dialog>
    </Stack>
  );
}
