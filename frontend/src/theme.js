import { createTheme } from '@mui/material/styles';

// CareerPulse AI design tokens (Phase 12).
// Deliberately not the generic cream+terracotta or near-black+neon
// combos AI-generated UIs default to — teal is the brand's "pulse"
// accent, amber is reserved for score/success moments only.
const tokens = {
  bg: '#F8FAFC',
  surface: '#FFFFFF',
  ink: '#0F172A',
  muted: '#64748B',
  brand: '#0EA5A4',
  brandDark: '#0B8483',
  amber: '#F59E0B',
  border: '#E2E8F0',
};

const theme = createTheme({
  palette: {
    mode: 'light',
    background: {
      default: tokens.bg,
      paper: tokens.surface,
    },
    primary: {
      main: tokens.brand,
      dark: tokens.brandDark,
      contrastText: '#FFFFFF',
    },
    secondary: {
      main: tokens.amber,
      contrastText: '#0F172A',
    },
    text: {
      primary: tokens.ink,
      secondary: tokens.muted,
    },
    divider: tokens.border,
  },
  typography: {
    fontFamily: '"Inter", system-ui, sans-serif',
    h1: { fontFamily: '"Space Grotesk", sans-serif', fontWeight: 600 },
    h2: { fontFamily: '"Space Grotesk", sans-serif', fontWeight: 600 },
    h3: { fontFamily: '"Space Grotesk", sans-serif', fontWeight: 600 },
    h4: { fontFamily: '"Space Grotesk", sans-serif', fontWeight: 600 },
    h5: { fontFamily: '"Space Grotesk", sans-serif', fontWeight: 600 },
    h6: { fontFamily: '"Space Grotesk", sans-serif', fontWeight: 600 },
    button: { fontWeight: 600, textTransform: 'none' },
  },
  shape: {
    borderRadius: 10,
  },
  components: {
    MuiButton: {
      styleOverrides: {
        root: {
          borderRadius: 8,
          paddingTop: 10,
          paddingBottom: 10,
        },
      },
    },
    MuiTextField: {
      defaultProps: {
        variant: 'outlined',
      },
    },
  },
});

export default theme;
