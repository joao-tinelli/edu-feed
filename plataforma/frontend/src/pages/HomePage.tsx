import { Card, CardContent, Grid, Paper, Stack, Typography } from '@mui/material';
import { MENSAGENS } from '../utils/mensagens';

export function HomePage() {
  return (
    <Stack spacing={4}>
      <Paper
        elevation={0}
        sx={{
          p: { xs: 3, md: 5 },
          border: '1px solid',
          borderColor: 'divider',
          bgcolor: 'background.paper',
        }}
      >
        <Stack spacing={2}>
          <Typography variant="overline" color="secondary.dark" sx={{ fontWeight: 700 }}>
            {MENSAGENS.app.subtitulo}
          </Typography>
          <Typography variant="h4" component="h1" color="primary.main">
            {MENSAGENS.inicio.titulo}
          </Typography>
          <Typography variant="body1" color="text.secondary" sx={{ maxWidth: 780 }}>
            {MENSAGENS.inicio.descricao}
          </Typography>
        </Stack>
      </Paper>

      <Stack spacing={2}>
        <Typography variant="h6" component="h2" color="text.primary">
          {MENSAGENS.inicio.etapasTitulo}
        </Typography>
        <Grid container spacing={2.5}>
          {MENSAGENS.inicio.etapas.map((etapa) => (
            <Grid key={etapa.titulo} size={{ xs: 12, md: 4 }}>
              <Card
                variant="outlined"
                sx={{ height: '100%', display: 'flex', flexDirection: 'column' }}
              >
                <CardContent>
                  <Typography variant="subtitle1" component="h3" sx={{ fontWeight: 700, mb: 1 }}>
                    {etapa.titulo}
                  </Typography>
                  <Typography variant="body2" color="text.secondary">
                    {etapa.texto}
                  </Typography>
                </CardContent>
              </Card>
            </Grid>
          ))}
        </Grid>
      </Stack>
    </Stack>
  );
}
