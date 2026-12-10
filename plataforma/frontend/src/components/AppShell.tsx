import type { ReactNode } from 'react';
import { AppBar, Box, Chip, Container, Toolbar, Typography } from '@mui/material';
import { MENSAGENS } from '../utils/mensagens';

interface AppShellProps {
  children: ReactNode;
}

export function AppShell({ children }: AppShellProps) {
  return (
    <Box sx={{ minHeight: '100vh', display: 'flex', flexDirection: 'column', bgcolor: 'background.default' }}>
      <AppBar position="static" color="primary" elevation={0}>
        <Toolbar sx={{ gap: 2 }}>
          <Typography variant="h6" component="div" sx={{ flexGrow: 1 }}>
            {MENSAGENS.app.nome}
          </Typography>
          <Chip
            label={MENSAGENS.app.instituicao}
            color="secondary"
            size="small"
            sx={{ fontWeight: 600 }}
          />
        </Toolbar>
      </AppBar>
      <Container component="main" maxWidth="lg" sx={{ py: { xs: 3, md: 5 }, flexGrow: 1 }}>
        {children}
      </Container>
    </Box>
  );
}
