import { useState } from 'react';
import { zodResolver } from '@hookform/resolvers/zod';
import {
  Alert,
  Box,
  Button,
  Chip,
  Divider,
  Link,
  Paper,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { useMutation } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { Link as RouterLink, Navigate, useNavigate } from 'react-router-dom';
import { inspectInviteApi, registerApi } from '../api/auth';
import type { ApiError } from '../api/client';
import type { AuthResponse, InvitePreview } from '../api/types';
import {
  inviteCodeSchema,
  registerSchema,
  type InviteCodeFormData,
  type RegisterFormData,
} from '../features/auth/schemas';
import { getDefaultRouteForRole, useAuth } from '../features/auth/useAuth';
import { MENSAGENS } from '../utils/mensagens';

export function RegisterPage() {
  const { user, completeAuth } = useAuth();
  const navigate = useNavigate();
  const [invitePreview, setInvitePreview] = useState<InvitePreview | null>(null);

  const codeForm = useForm<InviteCodeFormData>({
    resolver: zodResolver(inviteCodeSchema),
    defaultValues: { code: '' },
  });

  const registerForm = useForm<RegisterFormData>({
    resolver: zodResolver(registerSchema),
    defaultValues: { name: '', email: '', password: '' },
  });

  const inspectMutation = useMutation<InvitePreview, ApiError, string>({
    mutationFn: (code) => inspectInviteApi(code),
    onSuccess: (preview) => {
      setInvitePreview(preview);
      registerForm.reset({
        name: preview.studentName ?? '',
        email: '',
        password: '',
      });
    },
  });

  const registerMutation = useMutation<AuthResponse, ApiError, RegisterFormData>({
    mutationFn: (values) => {
      if (!invitePreview) {
        throw new Error('Convite não validado.');
      }
      return registerApi({
        code: invitePreview.code,
        name: values.name,
        email: values.email,
        password: values.password,
      });
    },
    onSuccess: (data) => {
      completeAuth(data);
      navigate(getDefaultRouteForRole(data.user.role), { replace: true });
    },
  });

  if (user) {
    return <Navigate to={getDefaultRouteForRole(user.role)} replace />;
  }

  const handleValidateCode = (values: InviteCodeFormData) => {
    inspectMutation.mutate(values.code.trim().toUpperCase());
  };

  const handleChangeCode = () => {
    setInvitePreview(null);
    inspectMutation.reset();
    registerMutation.reset();
  };

  const handleRegister = (values: RegisterFormData) => {
    registerMutation.mutate(values);
  };

  return (
    <Box sx={{ maxWidth: 520, mx: 'auto' }}>
      <Paper variant="outlined" sx={{ p: { xs: 3, sm: 4 } }}>
        <Stack spacing={2.5}>
          <Box>
            <Typography variant="h5" component="h1" sx={{ fontWeight: 700 }}>
              {MENSAGENS.cadastro.titulo}
            </Typography>
            {!invitePreview && (
              <Typography variant="body2" color="text.secondary">
                {MENSAGENS.cadastro.subtituloCodigo}
              </Typography>
            )}
          </Box>

          {!invitePreview ? (
            <Stack
              spacing={2.5}
              component="form"
              onSubmit={codeForm.handleSubmit(handleValidateCode)}
              noValidate
            >
              {inspectMutation.error && (
                <Alert severity="error" role="alert">
                  {inspectMutation.error.message}
                </Alert>
              )}

              <TextField
                label={MENSAGENS.cadastro.campoCodigo}
                fullWidth
                slotProps={{ htmlInput: { maxLength: 12, style: { textTransform: 'uppercase' } } }}
                error={Boolean(codeForm.formState.errors.code)}
                helperText={codeForm.formState.errors.code?.message}
                {...codeForm.register('code')}
              />

              <Button
                type="submit"
                variant="contained"
                color="primary"
                size="large"
                disabled={inspectMutation.isPending}
              >
                {inspectMutation.isPending
                  ? MENSAGENS.cadastro.validandoCodigo
                  : MENSAGENS.cadastro.botaoValidarCodigo}
              </Button>
            </Stack>
          ) : (
            <Stack
              spacing={2.5}
              component="form"
              onSubmit={registerForm.handleSubmit(handleRegister)}
              noValidate
            >
              <Paper
                variant="outlined"
                sx={{ p: 2, bgcolor: 'background.default' }}
                aria-label={MENSAGENS.cadastro.resumoConviteTitulo}
              >
                <Stack spacing={1}>
                  <Box
                    sx={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      alignItems: 'center',
                      gap: 1,
                      flexWrap: 'wrap',
                    }}
                  >
                    <Typography variant="subtitle2" sx={{ fontWeight: 700 }}>
                      {MENSAGENS.cadastro.rotuloPapel}:{' '}
                      <Chip
                        label={MENSAGENS.papeis[invitePreview.role]}
                        color="primary"
                        size="small"
                      />
                    </Typography>
                    <Button size="small" onClick={handleChangeCode}>
                      {MENSAGENS.cadastro.trocarCodigo}
                    </Button>
                  </Box>

                  {invitePreview.role === 'STUDENT' && (
                    <>
                      <Divider />
                      <Typography variant="body2">
                        <strong>{MENSAGENS.cadastro.rotuloAluno}:</strong>{' '}
                        {invitePreview.studentName}
                      </Typography>
                      <Typography variant="body2">
                        <strong>{MENSAGENS.cadastro.rotuloTurma}:</strong>{' '}
                        {invitePreview.classroomName} ({invitePreview.classroomTerm})
                      </Typography>
                    </>
                  )}
                </Stack>
              </Paper>

              {registerMutation.error && (
                <Alert severity="error" role="alert">
                  {registerMutation.error.message}
                </Alert>
              )}

              <TextField
                label={MENSAGENS.cadastro.campoNome}
                autoComplete="name"
                fullWidth
                error={Boolean(registerForm.formState.errors.name)}
                helperText={registerForm.formState.errors.name?.message}
                {...registerForm.register('name')}
              />

              <TextField
                label={MENSAGENS.cadastro.campoEmail}
                type="email"
                autoComplete="email"
                fullWidth
                error={Boolean(registerForm.formState.errors.email)}
                helperText={registerForm.formState.errors.email?.message}
                {...registerForm.register('email')}
              />

              <TextField
                label={MENSAGENS.cadastro.campoSenha}
                type="password"
                autoComplete="new-password"
                fullWidth
                error={Boolean(registerForm.formState.errors.password)}
                helperText={registerForm.formState.errors.password?.message}
                {...registerForm.register('password')}
              />

              <Button
                type="submit"
                variant="contained"
                color="primary"
                size="large"
                disabled={registerMutation.isPending}
              >
                {registerMutation.isPending
                  ? MENSAGENS.cadastro.cadastrando
                  : MENSAGENS.cadastro.botaoCadastrar}
              </Button>
            </Stack>
          )}

          <Link component={RouterLink} to="/login" underline="hover" sx={{ textAlign: 'center' }}>
            {MENSAGENS.cadastro.linkLogin}
          </Link>
        </Stack>
      </Paper>
    </Box>
  );
}
