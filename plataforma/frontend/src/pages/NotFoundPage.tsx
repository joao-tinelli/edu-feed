import { Button, Paper, Stack, Typography } from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';
import { MENSAGENS } from '../utils/mensagens';

export function NotFoundPage() {
  return (
    <Paper variant="outlined" sx={{ p: 4 }}>
      <Stack spacing={2} sx={{ alignItems: 'flex-start' }}>
        <Typography variant="h5" component="h1">
          {MENSAGENS.erros.paginaNaoEncontradaTitulo}
        </Typography>
        <Typography variant="body1" color="text.secondary">
          {MENSAGENS.erros.paginaNaoEncontradaDetalhe}
        </Typography>
        <Button component={RouterLink} to="/" variant="contained" color="primary">
          {MENSAGENS.erros.voltarInicio}
        </Button>
      </Stack>
    </Paper>
  );
}
