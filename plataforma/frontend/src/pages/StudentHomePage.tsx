import { Chip, Divider, Paper, Stack, Typography } from '@mui/material';
import { useAuth } from '../features/auth/useAuth';
import { MENSAGENS } from '../utils/mensagens';

export function StudentHomePage() {
  const { user } = useAuth();
  const student = user?.student;

  return (
    <Paper variant="outlined" sx={{ p: 4 }}>
      <Stack spacing={2}>
        <Typography variant="h4" component="h1">
          {MENSAGENS.areas.alunoTitulo}
        </Typography>
        {student && (
          <>
            <Stack direction="row" spacing={1.5} sx={{ flexWrap: 'wrap', gap: 1 }}>
              <Chip
                label={`${MENSAGENS.areas.rotuloRa}: ${student.ra}`}
                color="primary"
                variant="outlined"
              />
              <Chip
                label={`${MENSAGENS.areas.rotuloTurma}: ${student.classroomName} (${student.classroomTerm})`}
                color="secondary"
              />
            </Stack>
            <Divider />
          </>
        )}
        <Typography variant="body1" color="text.secondary">
          {MENSAGENS.areas.alunoResumo}
        </Typography>
      </Stack>
    </Paper>
  );
}
