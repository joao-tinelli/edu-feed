import { useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  List,
  ListItem,
  ListItemText,
  Stack,
  Typography,
} from '@mui/material';
import type { ApiError } from '../../api/client';
import type { CsvImportResultDto } from '../../api/types';
import { MENSAGENS } from '../../utils/mensagens';

interface CsvImportDialogProps {
  open: boolean;
  isSubmitting: boolean;
  result: CsvImportResultDto | null;
  apiError: ApiError | null;
  onClose: () => void;
  onImport: (file: File) => void;
}

export function CsvImportDialog({
  open,
  isSubmitting,
  result,
  apiError,
  onClose,
  onImport,
}: CsvImportDialogProps) {
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [localError, setLocalError] = useState<string | null>(null);

  const handleClose = () => {
    setSelectedFile(null);
    setLocalError(null);
    onClose();
  };

  const handleSend = () => {
    if (!selectedFile) {
      setLocalError(MENSAGENS.alunos.csv.selecioneArquivo);
      return;
    }
    setLocalError(null);
    onImport(selectedFile);
  };

  return (
    <Dialog open={open} onClose={isSubmitting ? undefined : handleClose} fullWidth maxWidth="sm">
      <DialogTitle>{MENSAGENS.alunos.csv.dialogoTitulo}</DialogTitle>
      <DialogContent>
        <Stack spacing={2} sx={{ pt: 1 }}>
          <Typography variant="body2" color="text.secondary">
            {MENSAGENS.alunos.csv.instrucoes}
          </Typography>

          <Box>
            <input
              type="file"
              accept=".csv,text/csv"
              aria-label={MENSAGENS.alunos.csv.campoArquivo}
              onChange={(e) => {
                setSelectedFile(e.target.files?.[0] ?? null);
                setLocalError(null);
              }}
            />
          </Box>

          {(localError || apiError) && (
            <Alert severity="error" role="alert">
              {localError ?? apiError?.message}
            </Alert>
          )}

          {result && (
            <Stack spacing={1.5}>
              <Alert severity={result.rejectedCount > 0 ? 'warning' : 'success'}>
                {MENSAGENS.alunos.csv.resumoSucesso(result.acceptedCount, result.rejectedCount)}
              </Alert>

              {result.rejected.length > 0 && (
                <Box>
                  <Typography variant="subtitle2" sx={{ fontWeight: 700 }}>
                    {MENSAGENS.alunos.csv.rejeitadasTitulo}
                  </Typography>
                  <List dense disablePadding>
                    {result.rejected.map((line) => (
                      <ListItem key={`${line.lineNumber}-${line.rawLine}`} disableGutters>
                        <ListItemText
                          primary={`${MENSAGENS.alunos.csv.linhaPrefixo} ${line.lineNumber}: ${line.reason}`}
                          secondary={line.rawLine || '(vazia)'}
                        />
                      </ListItem>
                    ))}
                  </List>
                </Box>
              )}
            </Stack>
          )}
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={handleClose} disabled={isSubmitting}>
          {MENSAGENS.app.fechar}
        </Button>
        <Button variant="contained" onClick={handleSend} disabled={isSubmitting}>
          {isSubmitting ? MENSAGENS.alunos.csv.enviando : MENSAGENS.alunos.csv.botaoEnviar}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
