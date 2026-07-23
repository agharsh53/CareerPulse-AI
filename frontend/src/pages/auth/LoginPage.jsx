import { useState, useEffect } from 'react';
import { Link as RouterLink, useNavigate, useLocation } from 'react-router-dom';
import { Alert, Box, Button, Link, Stack, TextField, Typography } from '@mui/material';
import { AuthLayout } from '../../components/AuthLayout';
import { useAuth } from '../../hooks/useAuth';

export default function LoginPage() {
  const { login, isAuthenticated, authError, isSubmitting } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [touched, setTouched] = useState(false);

  useEffect(() => {
    if (isAuthenticated) {
      const redirectTo = location.state?.from?.pathname || '/';
      navigate(redirectTo, { replace: true });
    }
  }, [isAuthenticated, navigate, location.state]);

  const emailError = touched && !/^\S+@\S+\.\S+$/.test(email) ? 'Enter a valid email address' : '';
  const passwordError = touched && password.length === 0 ? 'Enter your password' : '';

  async function handleSubmit(e) {
    e.preventDefault();
    setTouched(true);
    if (emailError || passwordError) return;
    await login({ email, password });
  }

  return (
    <AuthLayout
      eyebrow="Welcome back"
      title="Log in to CareerPulse"
      subtitle="Pick up where you left off with your resume analysis."
    >
      <Box component="form" onSubmit={handleSubmit} noValidate>
        <Stack spacing={2.5}>
          {authError && <Alert severity="error">{authError}</Alert>}

          <TextField
            label="Email"
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            error={Boolean(emailError)}
            helperText={emailError}
            fullWidth
            autoComplete="email"
            autoFocus
          />

          <TextField
            label="Password"
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            error={Boolean(passwordError)}
            helperText={passwordError}
            fullWidth
            autoComplete="current-password"
          />

          <Button type="submit" variant="contained" size="large" disabled={isSubmitting} fullWidth>
            {isSubmitting ? 'Logging in…' : 'Log in'}
          </Button>

          <Typography variant="body2" color="text.secondary" textAlign="center">
            New to CareerPulse?{' '}
            <Link component={RouterLink} to="/signup" fontWeight={600}>
              Create an account
            </Link>
          </Typography>
        </Stack>
      </Box>
    </AuthLayout>
  );
}
