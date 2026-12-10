import { Button, Paper, Stack, Typography } from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';
import { getDefaultRouteForRole, useAuth } from '../features/auth/useAuth';
import { MENSAGENS } from '../utils/mensagens';

export function ForbiddenPage() {
  const { user } = useAuth();
  const homePath = user ? getDefaultRouteForRole(user.role) : '/';

  return (
    <Paper variant="outlined" sx={{ p: 4 }}>
      <Stack spacing={2} sx={{ alignItems: 'flex-start' }}>
        <Typography variant="h5" component="h1">
          {MENSAGENS.erros.acessoNegadoTitulo}
        </Typography>
        <Typography variant="body1" color="text.secondary">
          {MENSAGENS.erros.acessoNegadoDetalhe}
        </Typography>
        <Button component={RouterLink} to={homePath} variant="contained" color="primary">
          {MENSAGENS.erros.voltarInicio}
        </Button>
      </Stack>
    </Paper>
  );
}
