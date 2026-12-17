import { useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  FormControl,
  InputLabel,
  MenuItem,
  Paper,
  Select,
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
import type { VlmOutcome, VlmPurpose } from '../api/types';
import { useAdminVlmCallsQuery } from '../features/vlm/useAdminVlmCalls';
import { MENSAGENS } from '../utils/mensagens';

const PURPOSES: VlmPurpose[] = ['READING', 'FEEDBACK', 'JUSTIFICATION_DRAFT'];

function outcomeColor(outcome: VlmOutcome): 'success' | 'warning' | 'error' {
  if (outcome === 'OK') return 'success';
  if (outcome === 'CONFIG_ERROR') return 'error';
  return 'warning';
}

function formatUtcDateTime(iso: string): string {
  try {
    return new Date(iso).toLocaleString('pt-BR', { timeZone: 'UTC' }) + ' UTC';
  } catch {
    return iso;
  }
}

export function AdminVlmCallsPage() {
  const [purpose, setPurpose] = useState<VlmPurpose | ''>('');
  const [model, setModel] = useState('');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');
  const [page, setPage] = useState(0);

  const callsQuery = useAdminVlmCallsQuery({
    purpose,
    model: model.trim() || undefined,
    from: fromDate ? `${fromDate}T00:00:00Z` : undefined,
    to: toDate ? `${toDate}T23:59:59Z` : undefined,
    page,
    size: 20,
  });

  const handleClearFilters = () => {
    setPurpose('');
    setModel('');
    setFromDate('');
    setToDate('');
    setPage(0);
  };

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h4" component="h1">
          {MENSAGENS.adminChamadasVlm.titulo}
        </Typography>
        <Typography variant="body2" color="text.secondary">
          {MENSAGENS.adminChamadasVlm.subtitulo}
        </Typography>
      </Box>

      <Paper variant="outlined" sx={{ p: 2 }}>
        <Box
          sx={{
            display: 'grid',
            gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', md: '1fr 1fr 1fr 1fr auto' },
            gap: 2,
            alignItems: 'center',
          }}
        >
          <FormControl size="small" fullWidth>
            <InputLabel id="vlm-purpose-filter-label">
              {MENSAGENS.adminChamadasVlm.filtroFinalidade}
            </InputLabel>
            <Select
              labelId="vlm-purpose-filter-label"
              label={MENSAGENS.adminChamadasVlm.filtroFinalidade}
              value={purpose}
              onChange={(e) => {
                setPurpose(e.target.value as VlmPurpose | '');
                setPage(0);
              }}
            >
              <MenuItem value="">{MENSAGENS.adminChamadasVlm.filtroTodasFinalidades}</MenuItem>
              {PURPOSES.map((p) => (
                <MenuItem key={p} value={p}>
                  {MENSAGENS.adminChamadasVlm.finalidades[p]}
                </MenuItem>
              ))}
            </Select>
          </FormControl>

          <TextField
            size="small"
            label={MENSAGENS.adminChamadasVlm.filtroModelo}
            value={model}
            fullWidth
            onChange={(e) => {
              setModel(e.target.value);
              setPage(0);
            }}
          />

          <TextField
            size="small"
            label={MENSAGENS.adminChamadasVlm.filtroDe}
            type="date"
            value={fromDate}
            fullWidth
            slotProps={{ inputLabel: { shrink: true } }}
            onChange={(e) => {
              setFromDate(e.target.value);
              setPage(0);
            }}
          />

          <TextField
            size="small"
            label={MENSAGENS.adminChamadasVlm.filtroAte}
            type="date"
            value={toDate}
            fullWidth
            slotProps={{ inputLabel: { shrink: true } }}
            onChange={(e) => {
              setToDate(e.target.value);
              setPage(0);
            }}
          />

          <Button size="small" variant="outlined" onClick={handleClearFilters}>
            {MENSAGENS.adminChamadasVlm.botaoLimparFiltros}
          </Button>
        </Box>
      </Paper>

      {callsQuery.isPending ? (
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, py: 4 }}>
          <CircularProgress size={24} />
          <Typography variant="body1">{MENSAGENS.app.carregando}</Typography>
        </Box>
      ) : callsQuery.error ? (
        <Alert severity="error" role="alert">
          {callsQuery.error.message}
        </Alert>
      ) : !callsQuery.data || callsQuery.data.content.length === 0 ? (
        <Paper variant="outlined" sx={{ p: 4 }}>
          <Typography variant="body1" color="text.secondary">
            {MENSAGENS.adminChamadasVlm.vazio}
          </Typography>
        </Paper>
      ) : (
        <>
          <TableContainer component={Paper} variant="outlined">
            <Table aria-label={MENSAGENS.adminChamadasVlm.titulo}>
              <TableHead>
                <TableRow>
                  <TableCell>{MENSAGENS.adminChamadasVlm.colunas.data}</TableCell>
                  <TableCell>{MENSAGENS.adminChamadasVlm.colunas.finalidade}</TableCell>
                  <TableCell>{MENSAGENS.adminChamadasVlm.colunas.modelo}</TableCell>
                  <TableCell>{MENSAGENS.adminChamadasVlm.colunas.versao}</TableCell>
                  <TableCell align="right">{MENSAGENS.adminChamadasVlm.colunas.http}</TableCell>
                  <TableCell>{MENSAGENS.adminChamadasVlm.colunas.resultado}</TableCell>
                  <TableCell align="right">{MENSAGENS.adminChamadasVlm.colunas.latencia}</TableCell>
                  <TableCell align="right">{MENSAGENS.adminChamadasVlm.colunas.tokens}</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {callsQuery.data.content.map((call) => (
                  <TableRow key={call.id}>
                    <TableCell>{formatUtcDateTime(call.createdAt)}</TableCell>
                    <TableCell>{MENSAGENS.adminChamadasVlm.finalidades[call.purpose]}</TableCell>
                    <TableCell sx={{ fontFamily: 'monospace' }}>{call.modelRequested}</TableCell>
                    <TableCell sx={{ fontFamily: 'monospace' }}>
                      {call.modelVersion ?? '—'}
                    </TableCell>
                    <TableCell align="right">{call.httpStatus ?? '—'}</TableCell>
                    <TableCell>
                      <Chip
                        size="small"
                        color={outcomeColor(call.outcome)}
                        label={MENSAGENS.adminChamadasVlm.resultados[call.outcome]}
                      />
                    </TableCell>
                    <TableCell align="right">{call.latencyMs} ms</TableCell>
                    <TableCell align="right" sx={{ fontFamily: 'monospace' }}>
                      {`${call.tokensIn ?? '—'} / ${call.tokensOut ?? '—'} / ${call.tokensThinking ?? '—'}`}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TableContainer>

          <Box
            sx={{
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              flexWrap: 'wrap',
              gap: 1.5,
            }}
          >
            <Typography variant="body2" color="text.secondary">
              {MENSAGENS.adminChamadasVlm.paginaResumo(
                callsQuery.data.page + 1,
                callsQuery.data.totalPages,
                callsQuery.data.totalElements,
              )}
            </Typography>
            <Box sx={{ display: 'flex', gap: 1 }}>
              <Button
                size="small"
                variant="outlined"
                disabled={callsQuery.data.page <= 0}
                onClick={() => setPage((p) => Math.max(0, p - 1))}
              >
                {MENSAGENS.adminChamadasVlm.botaoAnterior}
              </Button>
              <Button
                size="small"
                variant="outlined"
                disabled={callsQuery.data.page + 1 >= callsQuery.data.totalPages}
                onClick={() => setPage((p) => p + 1)}
              >
                {MENSAGENS.adminChamadasVlm.botaoProxima}
              </Button>
            </Box>
          </Box>
        </>
      )}
    </Stack>
  );
}
