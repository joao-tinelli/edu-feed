import { useState } from 'react';
import { zodResolver } from '@hookform/resolvers/zod';
import {
  Alert,
  Button,
  Checkbox,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControlLabel,
  Stack,
  TextField,
} from '@mui/material';
import { useForm, useWatch } from 'react-hook-form';
import type { ApiError } from '../../api/client';
import type { StudentDto } from '../../api/types';
import { MENSAGENS } from '../../utils/mensagens';
import { studentSchema, type StudentFormData } from './schemas';

interface StudentFormDialogProps {
  open: boolean;
  editingStudent: StudentDto | null;
  isSubmitting: boolean;
  apiError: ApiError | null;
  onClose: () => void;
  onSubmit: (values: StudentFormData, confirmRaChange: boolean) => void;
}

export function StudentFormDialog({
  open,
  editingStudent,
  isSubmitting,
  apiError,
  onClose,
  onSubmit,
}: StudentFormDialogProps) {
  const [confirmRaChange, setConfirmRaChange] = useState(false);

  const {
    register,
    handleSubmit,
    control,
    formState: { errors },
  } = useForm<StudentFormData>({
    resolver: zodResolver(studentSchema),
    defaultValues: {
      name: editingStudent?.name ?? '',
      ra: editingStudent?.ra ?? '',
    },
  });

  const currentRa = useWatch({ control, name: 'ra' }) ?? '';
  const needsConfirmation =
    Boolean(editingStudent) &&
    ((editingStudent!.associatedSheetsCount > 0 && currentRa.trim() !== editingStudent!.ra) ||
      apiError?.code === 'RA_CHANGE_CONFIRMATION_REQUIRED');

  const submitForm = (values: StudentFormData) => {
    onSubmit(values, confirmRaChange);
  };

  return (
    <Dialog open={open} onClose={isSubmitting ? undefined : onClose} fullWidth maxWidth="xs">
      <DialogTitle>
        {editingStudent
          ? MENSAGENS.alunos.dialogoEditarTitulo
          : MENSAGENS.alunos.dialogoCriarTitulo}
      </DialogTitle>
      <DialogContent>
        <Stack
          spacing={2}
          component="form"
          id="student-form"
          onSubmit={handleSubmit(submitForm)}
          noValidate
          sx={{ pt: 1 }}
        >
          {apiError && (
            <Alert severity="error" role="alert">
              {apiError.message}
            </Alert>
          )}

          <TextField
            label={MENSAGENS.alunos.campoNome}
            fullWidth
            error={Boolean(errors.name)}
            helperText={errors.name?.message}
            {...register('name')}
          />

          <TextField
            label={MENSAGENS.alunos.campoRa}
            fullWidth
            slotProps={{ htmlInput: { maxLength: 7, inputMode: 'numeric' } }}
            error={Boolean(errors.ra)}
            helperText={errors.ra?.message}
            {...register('ra')}
          />

          {needsConfirmation && (
            <FormControlLabel
              control={
                <Checkbox
                  checked={confirmRaChange}
                  onChange={(e) => setConfirmRaChange(e.target.checked)}
                />
              }
              label={MENSAGENS.alunos.confirmarMudancaRa}
            />
          )}
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} disabled={isSubmitting}>
          {MENSAGENS.app.cancelar}
        </Button>
        <Button
          type="submit"
          form="student-form"
          variant="contained"
          disabled={isSubmitting || (needsConfirmation && !confirmRaChange)}
        >
          {isSubmitting ? MENSAGENS.turmas.salvando : MENSAGENS.app.salvar}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
