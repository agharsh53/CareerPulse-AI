import { createContext, useState, useCallback } from 'react';
import { registerRequest, loginRequest, logoutRequest } from '../api/authApi';
import { getAccessToken, getStoredUser, storeSession, clearSession } from '../utils/tokenStorage';

export const AuthContext = createContext(null);

/**
 * There's no backend "/me" endpoint yet (not built in any phase so
 * far) to verify a stored token is still valid on page load. So on
 * mount, "authenticated" means "we have a stored access token and the
 * user info that came with it" — optimistic, not verified. If that
 * token has actually expired, the first API call will 401, the Axios
 * interceptor will try to refresh it, and if that also fails the user
 * gets bounced to /login then. This is a reasonable tradeoff for now;
 * revisit if/when a /me endpoint exists to check eagerly instead.
 */
export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => (getAccessToken() ? getStoredUser() : null));
  const [authError, setAuthError] = useState(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const login = useCallback(async (credentials) => {
    setAuthError(null);
    setIsSubmitting(true);
    try {
      const authResponse = await loginRequest(credentials);
      storeSession(authResponse);
      setUser({
        userId: authResponse.userId,
        name: authResponse.name,
        email: authResponse.email,
        role: authResponse.role,
      });
      return true;
    } catch (err) {
      setAuthError(err.response?.data?.message || 'Could not log in. Check your email and password.');
      return false;
    } finally {
      setIsSubmitting(false);
    }
  }, []);

  const signup = useCallback(async (details) => {
    setAuthError(null);
    setIsSubmitting(true);
    try {
      const authResponse = await registerRequest(details);
      storeSession(authResponse);
      setUser({
        userId: authResponse.userId,
        name: authResponse.name,
        email: authResponse.email,
        role: authResponse.role,
      });
      return true;
    } catch (err) {
      setAuthError(err.response?.data?.message || 'Could not create your account. Please try again.');
      return false;
    } finally {
      setIsSubmitting(false);
    }
  }, []);

  const logout = useCallback(async () => {
    try {
      await logoutRequest();
    } catch {
      // Best-effort — clear the local session regardless of whether the
      // server call succeeded (e.g. the access token was already
      // expired, network hiccup). Staying "logged in" locally after a
      // failed logout call would be a worse outcome than a redundant
      // no-op on the server side.
    }
    clearSession();
    setUser(null);
  }, []);

  const value = {
    user,
    isAuthenticated: Boolean(user),
    authError,
    isSubmitting,
    login,
    signup,
    logout,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
