import type { ReactNode } from 'react';
import { AppBar, Box, Button, Chip, Container, Toolbar, Typography } from '@mui/material';
import { Link as RouterLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../features/auth/useAuth';
import { MENSAGENS } from '../utils/mensagens';

interface AppShellProps {
  children: ReactNode;
}

export function AppShell({ children }: AppShellProps) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <Box
      sx={{
        minHeight: '100vh',
        display: 'flex',
        flexDirection: 'column',
        bgcolor: 'background.default',
      }}
    >
      <AppBar position="static" color="primary" elevation={0}>
        <Toolbar sx={{ gap: 1.5, flexWrap: 'wrap', py: 0.5 }}>
          <Typography
            variant="h6"
            component={RouterLink}
            to="/"
            sx={{ flexGrow: 1, color: 'inherit', textDecoration: 'none' }}
          >
            {MENSAGENS.app.nome}
          </Typography>

          {user?.role === 'ADMIN' && (
            <>
              <Button component={RouterLink} to="/admin/convites" color="inherit">
                {MENSAGENS.navegacao.adminConvites}
              </Button>
              <Button component={RouterLink} to="/admin/chamadas-vlm" color="inherit">
                {MENSAGENS.navegacao.adminChamadasVlm}
              </Button>
            </>
          )}
          {user?.role === 'TEACHER' && (
            <Button component={RouterLink} to="/professor/turmas" color="inherit">
              {MENSAGENS.navegacao.painelProfessor}
            </Button>
          )}
          {user?.role === 'STUDENT' && (
            <Button component={RouterLink} to="/aluno" color="inherit">
              {MENSAGENS.navegacao.painelAluno}
            </Button>
          )}

          {user ? (
            <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
              <Chip
                label={`${user.name} (${MENSAGENS.papeis[user.role]})`}
                color="secondary"
                size="small"
                sx={{ fontWeight: 600 }}
              />
              <Button color="inherit" variant="outlined" size="small" onClick={handleLogout}>
                {MENSAGENS.app.sair}
              </Button>
            </Box>
          ) : (
            <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
              <Button component={RouterLink} to="/login" color="inherit">
                {MENSAGENS.navegacao.entrar}
              </Button>
              <Button
                component={RouterLink}
                to="/cadastro"
                color="secondary"
                variant="contained"
                size="small"
              >
                {MENSAGENS.navegacao.criarConta}
              </Button>
            </Box>
          )}
        </Toolbar>
      </AppBar>

      <Container component="main" maxWidth="lg" sx={{ py: { xs: 3, md: 5 }, flexGrow: 1 }}>
        {children}
      </Container>
    </Box>
  );
}
