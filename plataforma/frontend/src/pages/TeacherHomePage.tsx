import { Paper, Stack, Typography } from '@mui/material';
import { MENSAGENS } from '../utils/mensagens';

export function TeacherHomePage() {
  return (
    <Paper variant="outlined" sx={{ p: 4 }}>
      <Stack spacing={1.5}>
        <Typography variant="h4" component="h1">
          {MENSAGENS.areas.professorTitulo}
        </Typography>
        <Typography variant="body1" color="text.secondary">
          {MENSAGENS.areas.professorResumo}
        </Typography>
      </Stack>
    </Paper>
  );
}
