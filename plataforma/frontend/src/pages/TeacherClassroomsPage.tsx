import { useEffect, useState } from 'react';
import { zodResolver } from '@hookform/resolvers/zod';
import {
  Alert,
  Box,
  Button,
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
import { Link as RouterLink } from 'react-router-dom';
import type { ClassroomDto } from '../api/types';
import { classroomSchema, type ClassroomFormData } from '../features/classroom/schemas';
import {
  useClassroomsQuery,
  useCreateClassroomMutation,
  useDeleteClassroomMutation,
  useUpdateClassroomMutation,
} from '../features/classroom/useClassrooms';
import { MENSAGENS } from '../utils/mensagens';

export function TeacherClassroomsPage() {
  const classroomsQuery = useClassroomsQuery();
  const createMutation = useCreateClassroomMutation();
  const updateMutation = useUpdateClassroomMutation();
  const deleteMutation = useDeleteClassroomMutation();

  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<ClassroomDto | null>(null);
  const [confirmDelete, setConfirmDelete] = useState<ClassroomDto | null>(null);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<ClassroomFormData>({
    resolver: zodResolver(classroomSchema),
    defaultValues: { name: '', term: '' },
  });

  useEffect(() => {
    if (formOpen) {
      reset({
        name: editing?.name ?? '',
        term: editing?.term ?? '',
      });
    }
  }, [formOpen, editing, reset]);

  const openCreate = () => {
    createMutation.reset();
    updateMutation.reset();
    setEditing(null);
    setFormOpen(true);
  };

  const openEdit = (classroom: ClassroomDto) => {
    createMutation.reset();
    updateMutation.reset();
    setEditing(classroom);
    setFormOpen(true);
  };

  const handleFormSubmit = (values: ClassroomFormData) => {
    if (editing) {
      updateMutation.mutate(
        { id: editing.id, payload: values },
        { onSuccess: () => setFormOpen(false) },
      );
    } else {
      createMutation.mutate(values, { onSuccess: () => setFormOpen(false) });
    }
  };

  const handleConfirmDelete = () => {
    if (!confirmDelete) return;
    deleteMutation.mutate(confirmDelete.id, {
      onSuccess: () => setConfirmDelete(null),
    });
  };

  const isSaving = createMutation.isPending || updateMutation.isPending;
  const formError = editing ? updateMutation.error : createMutation.error;

  return (
    <Stack spacing={3}>
      <Box
        sx={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: { xs: 'flex-start', sm: 'center' },
          flexDirection: { xs: 'column', sm: 'row' },
          gap: 2,
        }}
      >
        <Box>
          <Typography variant="h4" component="h1">
            {MENSAGENS.turmas.titulo}
          </Typography>
          <Typography variant="body2" color="text.secondary">
            {MENSAGENS.turmas.subtitulo}
          </Typography>
        </Box>

        <Button variant="contained" color="primary" onClick={openCreate}>
          {MENSAGENS.turmas.botaoNova}
        </Button>
      </Box>

      {deleteMutation.error && (
        <Alert severity="error" role="alert">
          {deleteMutation.error.message}
        </Alert>
      )}

      {classroomsQuery.isPending ? (
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, py: 4 }}>
          <CircularProgress size={24} />
          <Typography variant="body1">{MENSAGENS.app.carregando}</Typography>
        </Box>
      ) : classroomsQuery.error ? (
        <Alert severity="error" role="alert">
          {classroomsQuery.error.message}
        </Alert>
      ) : !classroomsQuery.data || classroomsQuery.data.length === 0 ? (
        <Paper variant="outlined" sx={{ p: 4 }}>
          <Typography variant="body1" color="text.secondary">
            {MENSAGENS.turmas.vazio}
          </Typography>
        </Paper>
      ) : (
        <TableContainer component={Paper} variant="outlined">
          <Table aria-label={MENSAGENS.turmas.titulo}>
            <TableHead>
              <TableRow>
                <TableCell>{MENSAGENS.turmas.colunas.nome}</TableCell>
                <TableCell>{MENSAGENS.turmas.colunas.periodo}</TableCell>
                <TableCell align="right">{MENSAGENS.turmas.colunas.alunos}</TableCell>
                <TableCell align="right">{MENSAGENS.turmas.colunas.avaliacoes}</TableCell>
                <TableCell align="right">{MENSAGENS.turmas.colunas.acoes}</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {classroomsQuery.data.map((classroom) => (
                <TableRow key={classroom.id}>
                  <TableCell sx={{ fontWeight: 600 }}>{classroom.name}</TableCell>
                  <TableCell>{classroom.term}</TableCell>
                  <TableCell align="right">{classroom.studentCount}</TableCell>
                  <TableCell align="right">{classroom.assessmentCount}</TableCell>
                  <TableCell align="right">
                    <Box sx={{ display: 'inline-flex', gap: 1, flexWrap: 'wrap' }}>
                      <Button
                        component={RouterLink}
                        to={`/professor/turmas/${classroom.id}`}
                        size="small"
                        variant="outlined"
                      >
                        {MENSAGENS.turmas.abrirTurma}
                      </Button>
                      <Button
                        component={RouterLink}
                        to={`/professor/turmas/${classroom.id}/avaliacoes`}
                        size="small"
                        variant="outlined"
                        color="secondary"
                      >
                        {MENSAGENS.turmas.abrirAvaliacoes}
                      </Button>
                      <Button size="small" onClick={() => openEdit(classroom)}>
                        {MENSAGENS.app.editar}
                      </Button>
                      <Button
                        size="small"
                        color="error"
                        disabled={classroom.assessmentCount > 0}
                        onClick={() => {
                          deleteMutation.reset();
                          setConfirmDelete(classroom);
                        }}
                      >
                        {MENSAGENS.app.excluir}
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
        open={formOpen}
        onClose={isSaving ? undefined : () => setFormOpen(false)}
        fullWidth
        maxWidth="xs"
      >
        <DialogTitle>
          {editing ? MENSAGENS.turmas.dialogoEditarTitulo : MENSAGENS.turmas.dialogoCriarTitulo}
        </DialogTitle>
        <DialogContent>
          <Stack
            spacing={2}
            component="form"
            id="classroom-form"
            onSubmit={handleSubmit(handleFormSubmit)}
            noValidate
            sx={{ pt: 1 }}
          >
            {formError && (
              <Alert severity="error" role="alert">
                {formError.message}
              </Alert>
            )}

            <TextField
              label={MENSAGENS.turmas.campoNome}
              fullWidth
              error={Boolean(errors.name)}
              helperText={errors.name?.message}
              {...register('name')}
            />

            <TextField
              label={MENSAGENS.turmas.campoPeriodo}
              fullWidth
              error={Boolean(errors.term)}
              helperText={errors.term?.message}
              {...register('term')}
            />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setFormOpen(false)} disabled={isSaving}>
            {MENSAGENS.app.cancelar}
          </Button>
          <Button type="submit" form="classroom-form" variant="contained" disabled={isSaving}>
            {isSaving ? MENSAGENS.turmas.salvando : MENSAGENS.app.salvar}
          </Button>
        </DialogActions>
      </Dialog>

      <Dialog
        open={Boolean(confirmDelete)}
        onClose={deleteMutation.isPending ? undefined : () => setConfirmDelete(null)}
        maxWidth="xs"
        fullWidth
      >
        <DialogTitle>{MENSAGENS.turmas.confirmarExclusaoTitulo}</DialogTitle>
        <DialogContent>
          <Typography variant="body2">{MENSAGENS.turmas.confirmarExclusaoTexto}</Typography>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setConfirmDelete(null)} disabled={deleteMutation.isPending}>
            {MENSAGENS.app.cancelar}
          </Button>
          <Button
            color="error"
            variant="contained"
            onClick={handleConfirmDelete}
            disabled={deleteMutation.isPending}
          >
            {MENSAGENS.app.excluir}
          </Button>
        </DialogActions>
      </Dialog>
    </Stack>
  );
}
