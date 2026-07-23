import { useState, useEffect } from 'react';
import { Link as RouterLink, useNavigate } from 'react-router-dom';
import { Alert, Box, Button, Link, Stack, TextField, Typography } from '@mui/material';
import { AuthLayout } from '../../components/AuthLayout';
import { useAuth } from '../../hooks/useAuth';

export default function SignupPage() {
  const { signup, isAuthenticated, authError, isSubmitting } = useAuth();
  const navigate = useNavigate();

  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [touched, setTouched] = useState(false);

  useEffect(() => {
    if (isAuthenticated) {
      navigate('/', { replace: true });
    }
  }, [isAuthenticated, navigate]);

  const nameError = touched && name.trim().length === 0 ? 'Enter your name' : '';
  const emailError = touched && !/^\S+@\S+\.\S+$/.test(email) ? 'Enter a valid email address' : '';
  const passwordError =
    touched && password.length < 8 ? 'Password must be at least 8 characters' : '';
  const confirmError =
    touched && confirmPassword !== password ? 'Passwords do not match' : '';

  async function handleSubmit(e) {
    e.preventDefault();
    setTouched(true);
    if (nameError || emailError || passwordError || confirmError) return;
    await signup({ name, email, password });
  }

  return (
    <AuthLayout
      eyebrow="Get started"
      title="Create your account"
      subtitle="Free ATS scoring and resume feedback in under a minute."
    >
      <Box component="form" onSubmit={handleSubmit} noValidate>
        <Stack spacing={2.5}>
          {authError && <Alert severity="error">{authError}</Alert>}

          <TextField
            label="Full name"
            value={name}
            onChange={(e) => setName(e.target.value)}
            error={Boolean(nameError)}
            helperText={nameError}
            fullWidth
            autoComplete="name"
            autoFocus
          />

          <TextField
            label="Email"
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            error={Boolean(emailError)}
            helperText={emailError}
            fullWidth
            autoComplete="email"
          />

          <TextField
            label="Password"
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            error={Boolean(passwordError)}
            helperText={passwordError || 'At least 8 characters'}
            fullWidth
            autoComplete="new-password"
          />

          <TextField
            label="Confirm password"
            type="password"
            value={confirmPassword}
            onChange={(e) => setConfirmPassword(e.target.value)}
            error={Boolean(confirmError)}
            helperText={confirmError}
            fullWidth
            autoComplete="new-password"
          />

          <Button type="submit" variant="contained" size="large" disabled={isSubmitting} fullWidth>
            {isSubmitting ? 'Creating account…' : 'Create account'}
          </Button>

          <Typography variant="body2" color="text.secondary" textAlign="center">
            Already have an account?{' '}
            <Link component={RouterLink} to="/login" fontWeight={600}>
              Log in
            </Link>
          </Typography>
        </Stack>
      </Box>
    </AuthLayout>
  );
}
