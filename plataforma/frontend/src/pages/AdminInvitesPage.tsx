import { useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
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
import type { InviteStatus } from '../api/types';
import {
  useCreateTeacherInviteMutation,
  useTeacherInvitesQuery,
} from '../features/auth/useAdminInvites';
import { MENSAGENS } from '../utils/mensagens';

function formatDateTimePtBr(iso: string): string {
  return new Date(iso).toLocaleString('pt-BR', {
    dateStyle: 'short',
    timeStyle: 'short',
  });
}

function statusChipColor(status: InviteStatus): 'warning' | 'success' | 'default' {
  switch (status) {
    case 'PENDING':
      return 'warning';
    case 'USED':
      return 'success';
    case 'EXPIRED':
      return 'default';
  }
}

export function AdminInvitesPage() {
  const invitesQuery = useTeacherInvitesQuery();
  const createMutation = useCreateTeacherInviteMutation();
  const [copiedCode, setCopiedCode] = useState<string | null>(null);

  const handleCopy = async (code: string) => {
    try {
      await navigator.clipboard?.writeText(code);
    } catch {
      // Ambientes sem permissão de clipboard ainda exibem o código para cópia manual
    }
    setCopiedCode(code);
  };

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
            {MENSAGENS.adminConvites.titulo}
          </Typography>
          <Typography variant="body2" color="text.secondary">
            {MENSAGENS.adminConvites.subtitulo}
          </Typography>
        </Box>

        <Button
          variant="contained"
          color="primary"
          onClick={() => createMutation.mutate()}
          disabled={createMutation.isPending}
        >
          {createMutation.isPending
            ? MENSAGENS.adminConvites.gerando
            : MENSAGENS.adminConvites.botaoGerar}
        </Button>
      </Box>

      {createMutation.error && (
        <Alert severity="error" role="alert">
          {createMutation.error.message}
        </Alert>
      )}

      {createMutation.data && (
        <Alert
          severity="success"
          action={
            <Button
              color="inherit"
              size="small"
              onClick={() => void handleCopy(createMutation.data.code)}
            >
              {copiedCode === createMutation.data.code
                ? MENSAGENS.adminConvites.copiado
                : MENSAGENS.adminConvites.botaoCopiar}
            </Button>
          }
        >
          <strong>{MENSAGENS.adminConvites.novoCodigoTitulo}:</strong>{' '}
          <code>{createMutation.data.code}</code>
        </Alert>
      )}

      {invitesQuery.isPending ? (
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, py: 4 }}>
          <CircularProgress size={24} />
          <Typography variant="body1">{MENSAGENS.app.carregando}</Typography>
        </Box>
      ) : invitesQuery.error ? (
        <Alert severity="error" role="alert">
          {invitesQuery.error.message}
        </Alert>
      ) : !invitesQuery.data || invitesQuery.data.length === 0 ? (
        <Paper variant="outlined" sx={{ p: 4 }}>
          <Typography variant="body1" color="text.secondary">
            {MENSAGENS.adminConvites.vazio}
          </Typography>
        </Paper>
      ) : (
        <TableContainer component={Paper} variant="outlined">
          <Table aria-label={MENSAGENS.adminConvites.titulo}>
            <TableHead>
              <TableRow>
                <TableCell>{MENSAGENS.adminConvites.colunas.codigo}</TableCell>
                <TableCell>{MENSAGENS.adminConvites.colunas.status}</TableCell>
                <TableCell>{MENSAGENS.adminConvites.colunas.criadoEm}</TableCell>
                <TableCell>{MENSAGENS.adminConvites.colunas.expiraEm}</TableCell>
                <TableCell>{MENSAGENS.adminConvites.colunas.utilizadoPor}</TableCell>
                <TableCell align="right">{MENSAGENS.adminConvites.colunas.acoes}</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {invitesQuery.data.map((invite) => (
                <TableRow key={invite.id}>
                  <TableCell sx={{ fontFamily: 'monospace', fontWeight: 700 }}>
                    {invite.code}
                  </TableCell>
                  <TableCell>
                    <Chip
                      label={MENSAGENS.adminConvites.status[invite.status]}
                      color={statusChipColor(invite.status)}
                      size="small"
                    />
                  </TableCell>
                  <TableCell>{formatDateTimePtBr(invite.createdAt)}</TableCell>
                  <TableCell>{formatDateTimePtBr(invite.expiresAt)}</TableCell>
                  <TableCell>
                    {invite.usedByName
                      ? `${invite.usedByName} (${invite.usedByEmail ?? ''})`
                      : '—'}
                  </TableCell>
                  <TableCell align="right">
                    {invite.status === 'PENDING' && (
                      <Button size="small" onClick={() => void handleCopy(invite.code)}>
                        {copiedCode === invite.code
                          ? MENSAGENS.adminConvites.copiado
                          : MENSAGENS.adminConvites.botaoCopiar}
                      </Button>
                    )}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      )}
    </Stack>
  );
}
