import { zodResolver } from '@hookform/resolvers/zod';
import { Alert, Box, Button, Link, Paper, Stack, TextField, Typography } from '@mui/material';
import { useMutation } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { Link as RouterLink, Navigate, useNavigate } from 'react-router-dom';
import { loginApi } from '../api/auth';
import type { ApiError } from '../api/client';
import type { AuthResponse } from '../api/types';
import { loginSchema, type LoginFormData } from '../features/auth/schemas';
import { getDefaultRouteForRole, useAuth } from '../features/auth/useAuth';
import { MENSAGENS } from '../utils/mensagens';

export function LoginPage() {
  const { user, completeAuth } = useAuth();
  const navigate = useNavigate();

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<LoginFormData>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: '', password: '' },
  });

  const loginMutation = useMutation<AuthResponse, ApiError, LoginFormData>({
    mutationFn: loginApi,
    onSuccess: (data) => {
      completeAuth(data);
      navigate(getDefaultRouteForRole(data.user.role), { replace: true });
    },
  });

  if (user) {
    return <Navigate to={getDefaultRouteForRole(user.role)} replace />;
  }

  const onSubmit = (values: LoginFormData) => {
    loginMutation.mutate(values);
  };

  return (
    <Box sx={{ maxWidth: 460, mx: 'auto' }}>
      <Paper variant="outlined" sx={{ p: { xs: 3, sm: 4 } }}>
        <Stack spacing={2.5} component="form" onSubmit={handleSubmit(onSubmit)} noValidate>
          <Box>
            <Typography variant="h5" component="h1" sx={{ fontWeight: 700 }}>
              {MENSAGENS.login.titulo}
            </Typography>
            <Typography variant="body2" color="text.secondary">
              {MENSAGENS.login.subtitulo}
            </Typography>
          </Box>

          {loginMutation.error && (
            <Alert severity="error" role="alert">
              {loginMutation.error.message}
            </Alert>
          )}

          <TextField
            label={MENSAGENS.login.campoEmail}
            type="email"
            autoComplete="email"
            fullWidth
            error={Boolean(errors.email)}
            helperText={errors.email?.message}
            {...register('email')}
          />

          <TextField
            label={MENSAGENS.login.campoSenha}
            type="password"
            autoComplete="current-password"
            fullWidth
            error={Boolean(errors.password)}
            helperText={errors.password?.message}
            {...register('password')}
          />

          <Button
            type="submit"
            variant="contained"
            color="primary"
            size="large"
            disabled={loginMutation.isPending}
          >
            {loginMutation.isPending ? MENSAGENS.login.entrando : MENSAGENS.login.botaoEntrar}
          </Button>

          <Link component={RouterLink} to="/cadastro" underline="hover" sx={{ textAlign: 'center' }}>
            {MENSAGENS.login.linkConvite}
          </Link>
        </Stack>
      </Paper>
    </Box>
  );
}
