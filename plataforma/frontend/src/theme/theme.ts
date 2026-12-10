import { createTheme } from '@mui/material/styles';

export const edufeedTheme = createTheme({
  palette: {
    mode: 'light',
    primary: {
      main: '#1B3A57',
      dark: '#102538',
      light: '#2F5B84',
      contrastText: '#FFFFFF',
    },
    secondary: {
      main: '#D99B00',
      dark: '#A67500',
      light: '#F2B705',
      contrastText: '#1A1A1A',
    },
    background: {
      default: '#F6F8FA',
      paper: '#FFFFFF',
    },
  },
  shape: {
    borderRadius: 10,
  },
  typography: {
    fontFamily: '"Inter", "Roboto", "Helvetica Neue", Arial, sans-serif',
    h4: {
      fontWeight: 700,
    },
    h6: {
      fontWeight: 600,
    },
  },
  components: {
    MuiButton: {
      defaultProps: {
        disableElevation: true,
      },
      styleOverrides: {
        root: {
          textTransform: 'none',
          fontWeight: 600,
        },
      },
    },
  },
});
