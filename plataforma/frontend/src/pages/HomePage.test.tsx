import { CssBaseline, ThemeProvider } from '@mui/material';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { AppRoutes } from '../routes/AppRoutes';
import { edufeedTheme } from '../theme/theme';
import { MENSAGENS } from '../utils/mensagens';

function renderAtRoute(route: string) {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  return render(
    <QueryClientProvider client={queryClient}>
      <ThemeProvider theme={edufeedTheme}>
        <CssBaseline />
        <MemoryRouter initialEntries={[route]}>
          <AppRoutes />
        </MemoryRouter>
      </ThemeProvider>
    </QueryClientProvider>,
  );
}

describe('HomePage', () => {
  it('exibe o cabeçalho e as etapas da plataforma em português', () => {
    renderAtRoute('/');

    expect(screen.getByText(MENSAGENS.app.nome)).toBeInTheDocument();
    expect(
      screen.getByRole('heading', { level: 1, name: MENSAGENS.inicio.titulo }),
    ).toBeInTheDocument();
    for (const etapa of MENSAGENS.inicio.etapas) {
      expect(screen.getByRole('heading', { level: 3, name: etapa.titulo })).toBeInTheDocument();
    }
  });

  it('exibe página não encontrada para rotas desconhecidas', () => {
    renderAtRoute('/rota-inexistente');

    expect(
      screen.getByRole('heading', { level: 1, name: MENSAGENS.erros.paginaNaoEncontradaTitulo }),
    ).toBeInTheDocument();
    expect(screen.getByRole('link', { name: MENSAGENS.erros.voltarInicio })).toHaveAttribute(
      'href',
      '/',
    );
  });
});
