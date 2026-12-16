import { useMemo, useState } from 'react';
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
  Typography,
} from '@mui/material';
import { Link as RouterLink, useParams } from 'react-router-dom';
import type { StudentAccountStatus, StudentDto } from '../api/types';
import { CsvImportDialog } from '../features/classroom/CsvImportDialog';
import { StudentFormDialog } from '../features/classroom/StudentFormDialog';
import type { StudentFormData } from '../features/classroom/schemas';
import {
  useClassroomDetailQuery,
  useCreateStudentMutation,
  useDeleteStudentMutation,
  useGenerateStudentInviteMutation,
  useImportStudentsCsvMutation,
  useStudentsQuery,
  useUpdateStudentMutation,
} from '../features/classroom/useClassrooms';
import { MENSAGENS } from '../utils/mensagens';

function accountStatusChipColor(
  status: StudentAccountStatus,
): 'default' | 'warning' | 'success' {
  switch (status) {
    case 'NO_INVITE':
      return 'default';
    case 'INVITE_PENDING':
      return 'warning';
    case 'LINKED':
      return 'success';
  }
}

export function ClassroomDetailPage() {
  const params = useParams<{ classroomId: string }>();
  const classroomId = Number(params.classroomId);

  const classroomQuery = useClassroomDetailQuery(classroomId);
  const studentsQuery = useStudentsQuery(classroomId);
  const createStudentMutation = useCreateStudentMutation(classroomId);
  const updateStudentMutation = useUpdateStudentMutation(classroomId);
  const deleteStudentMutation = useDeleteStudentMutation(classroomId);
  const importCsvMutation = useImportStudentsCsvMutation(classroomId);
  const generateInviteMutation = useGenerateStudentInviteMutation(classroomId);

  const [studentFormOpen, setStudentFormOpen] = useState(false);
  const [editingStudent, setEditingStudent] = useState<StudentDto | null>(null);
  const [csvOpen, setCsvOpen] = useState(false);
  const [confirmDeleteStudent, setConfirmDeleteStudent] = useState<StudentDto | null>(null);
  const [copiedCode, setCopiedCode] = useState<string | null>(null);
  const [bulkListText, setBulkListText] = useState<string | null>(null);

  const pendingInvitesText = useMemo(() => {
    const list = (studentsQuery.data ?? []).filter(
      (s) => s.accountStatus === 'INVITE_PENDING' && s.pendingInviteCode,
    );
    if (list.length === 0) return '';
    return list.map((s) => `${s.name} → ${s.pendingInviteCode}`).join('\n');
  }, [studentsQuery.data]);

  const copyText = async (text: string, codeMarker?: string) => {
    try {
      await navigator.clipboard?.writeText(text);
    } catch {
      // Ambientes sem permissão de clipboard ainda exibem o texto na interface
    }
    if (codeMarker) {
      setCopiedCode(codeMarker);
    }
  };

  const handleCopyAllPending = async () => {
    if (!pendingInvitesText) return;
    await copyText(pendingInvitesText);
    setBulkListText(pendingInvitesText);
  };

  const handleOpenCreateStudent = () => {
    createStudentMutation.reset();
    updateStudentMutation.reset();
    setEditingStudent(null);
    setStudentFormOpen(true);
  };

  const handleOpenEditStudent = (student: StudentDto) => {
    createStudentMutation.reset();
    updateStudentMutation.reset();
    setEditingStudent(student);
    setStudentFormOpen(true);
  };

  const handleSubmitStudent = (values: StudentFormData, confirmRaChange: boolean) => {
    if (editingStudent) {
      updateStudentMutation.mutate(
        {
          studentId: editingStudent.id,
          payload: { ...values, confirmRaChange },
        },
        { onSuccess: () => setStudentFormOpen(false) },
      );
    } else {
      createStudentMutation.mutate(values, {
        onSuccess: () => setStudentFormOpen(false),
      });
    }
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
              {classroom.name}
            </Typography>
            <Typography variant="subtitle1" color="text.secondary">
              {classroom.term}
            </Typography>
          </Box>

          <Box sx={{ display: 'flex', gap: 1, flexWrap: 'wrap' }}>
            <Button variant="contained" onClick={handleOpenCreateStudent}>
              {MENSAGENS.alunos.botaoNovoAluno}
            </Button>
            <Button
              variant="outlined"
              onClick={() => {
                importCsvMutation.reset();
                setCsvOpen(true);
              }}
            >
              {MENSAGENS.alunos.botaoImportarCsv}
            </Button>
            <Button
              variant="outlined"
              color="secondary"
              disabled={!pendingInvitesText}
              onClick={() => void handleCopyAllPending()}
            >
              {MENSAGENS.alunos.botaoCopiarPendentes}
            </Button>
            <Button
              component={RouterLink}
              to={`/professor/turmas/${classroom.id}/avaliacoes`}
              variant="outlined"
            >
              {MENSAGENS.avaliacoes.botaoVerAvaliacoes}
            </Button>
          </Box>
        </Box>
      </Box>

      {(generateInviteMutation.error || deleteStudentMutation.error) && (
        <Alert severity="error" role="alert">
          {generateInviteMutation.error?.message ?? deleteStudentMutation.error?.message}
        </Alert>
      )}

      {generateInviteMutation.data && (
        <Alert
          severity="success"
          action={
            <Button
              color="inherit"
              size="small"
              onClick={() =>
                void copyText(generateInviteMutation.data.code, generateInviteMutation.data.code)
              }
            >
              {copiedCode === generateInviteMutation.data.code
                ? MENSAGENS.alunos.codigoCopiado
                : MENSAGENS.alunos.botaoCopiarCodigo}
            </Button>
          }
        >
          {MENSAGENS.alunos.conviteGeradoAlerta}{' '}
          <strong>{generateInviteMutation.data.studentName}</strong>:{' '}
          <code>{generateInviteMutation.data.code}</code>
        </Alert>
      )}

      {studentsQuery.isPending ? (
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, py: 4 }}>
          <CircularProgress size={24} />
          <Typography variant="body1">{MENSAGENS.app.carregando}</Typography>
        </Box>
      ) : studentsQuery.error ? (
        <Alert severity="error" role="alert">
          {studentsQuery.error.message}
        </Alert>
      ) : !studentsQuery.data || studentsQuery.data.length === 0 ? (
        <Paper variant="outlined" sx={{ p: 4 }}>
          <Typography variant="body1" color="text.secondary">
            {MENSAGENS.alunos.vazio}
          </Typography>
        </Paper>
      ) : (
        <TableContainer component={Paper} variant="outlined">
          <Table aria-label={classroom.name}>
            <TableHead>
              <TableRow>
                <TableCell>{MENSAGENS.alunos.colunas.nome}</TableCell>
                <TableCell>{MENSAGENS.alunos.colunas.ra}</TableCell>
                <TableCell>{MENSAGENS.alunos.colunas.situacao}</TableCell>
                <TableCell>{MENSAGENS.alunos.colunas.convite}</TableCell>
                <TableCell align="right">{MENSAGENS.alunos.colunas.acoes}</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {studentsQuery.data.map((student) => (
                <TableRow key={student.id}>
                  <TableCell sx={{ fontWeight: 600 }}>{student.name}</TableCell>
                  <TableCell sx={{ fontFamily: 'monospace' }}>{student.ra}</TableCell>
                  <TableCell>
                    <Chip
                      label={MENSAGENS.alunos.situacao[student.accountStatus]}
                      color={accountStatusChipColor(student.accountStatus)}
                      size="small"
                    />
                  </TableCell>
                  <TableCell sx={{ fontFamily: 'monospace' }}>
                    {student.pendingInviteCode ? (
                      <Box sx={{ display: 'inline-flex', alignItems: 'center', gap: 1 }}>
                        <span>{student.pendingInviteCode}</span>
                        <Button
                          size="small"
                          onClick={() =>
                            void copyText(student.pendingInviteCode!, student.pendingInviteCode!)
                          }
                        >
                          {copiedCode === student.pendingInviteCode
                            ? MENSAGENS.alunos.codigoCopiado
                            : MENSAGENS.alunos.botaoCopiarCodigo}
                        </Button>
                      </Box>
                    ) : (
                      '—'
                    )}
                  </TableCell>
                  <TableCell align="right">
                    <Box sx={{ display: 'inline-flex', gap: 1, flexWrap: 'wrap' }}>
                      {student.accountStatus !== 'LINKED' && (
                        <Button
                          size="small"
                          variant="outlined"
                          disabled={generateInviteMutation.isPending}
                          onClick={() => generateInviteMutation.mutate(student.id)}
                        >
                          {student.accountStatus === 'INVITE_PENDING'
                            ? MENSAGENS.alunos.botaoRegenerarConvite
                            : MENSAGENS.alunos.botaoGerarConvite}
                        </Button>
                      )}
                      <Button size="small" onClick={() => handleOpenEditStudent(student)}>
                        {MENSAGENS.app.editar}
                      </Button>
                      <Button
                        size="small"
                        color="error"
                        onClick={() => {
                          deleteStudentMutation.reset();
                          setConfirmDeleteStudent(student);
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

      <StudentFormDialog
        key={studentFormOpen ? `open-${editingStudent?.id ?? 'new'}` : 'closed'}
        open={studentFormOpen}
        editingStudent={editingStudent}
        isSubmitting={createStudentMutation.isPending || updateStudentMutation.isPending}
        apiError={editingStudent ? updateStudentMutation.error : createStudentMutation.error}
        onClose={() => setStudentFormOpen(false)}
        onSubmit={handleSubmitStudent}
      />

      <CsvImportDialog
        open={csvOpen}
        isSubmitting={importCsvMutation.isPending}
        result={importCsvMutation.data ?? null}
        apiError={importCsvMutation.error}
        onClose={() => setCsvOpen(false)}
        onImport={(file) => importCsvMutation.mutate(file)}
      />

      <Dialog
        open={Boolean(bulkListText)}
        onClose={() => setBulkListText(null)}
        fullWidth
        maxWidth="sm"
      >
        <DialogTitle>{MENSAGENS.alunos.pendentesCopiadosTitulo}</DialogTitle>
        <DialogContent>
          <Box
            component="pre"
            sx={{
              p: 2,
              bgcolor: 'background.default',
              borderRadius: 1,
              fontFamily: 'monospace',
              whiteSpace: 'pre-wrap',
              m: 0,
            }}
          >
            {bulkListText}
          </Box>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setBulkListText(null)}>{MENSAGENS.app.fechar}</Button>
        </DialogActions>
      </Dialog>

      <Dialog
        open={Boolean(confirmDeleteStudent)}
        onClose={deleteStudentMutation.isPending ? undefined : () => setConfirmDeleteStudent(null)}
        maxWidth="xs"
        fullWidth
      >
        <DialogTitle>{MENSAGENS.alunos.confirmarExclusaoTitulo}</DialogTitle>
        <DialogContent>
          <Typography variant="body2">{MENSAGENS.alunos.confirmarExclusaoTexto}</Typography>
        </DialogContent>
        <DialogActions>
          <Button
            onClick={() => setConfirmDeleteStudent(null)}
            disabled={deleteStudentMutation.isPending}
          >
            {MENSAGENS.app.cancelar}
          </Button>
          <Button
            color="error"
            variant="contained"
            disabled={deleteStudentMutation.isPending}
            onClick={() => {
              if (!confirmDeleteStudent) return;
              deleteStudentMutation.mutate(confirmDeleteStudent.id, {
                onSuccess: () => setConfirmDeleteStudent(null),
              });
            }}
          >
            {MENSAGENS.app.excluir}
          </Button>
        </DialogActions>
      </Dialog>
    </Stack>
  );
}
