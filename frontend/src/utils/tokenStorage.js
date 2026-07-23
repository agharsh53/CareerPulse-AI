/**
 * JWT storage for the browser.
 *
 * Tradeoff, stated plainly: this stores both the access and refresh
 * tokens in localStorage, which is readable by any JS running on the
 * page — an XSS vulnerability elsewhere in the app could exfiltrate
 * both tokens. The hardened alternative is an httpOnly cookie for the
 * refresh token (invisible to JS entirely) with the access token kept
 * in memory only. That requires backend cookie support the Phase 4
 * auth endpoints don't currently have (they return tokens in the JSON
 * body, not as Set-Cookie headers), so localStorage is the pragmatic
 * choice for this phase. Swapping to httpOnly cookies later would only
 * require changes here and in `axiosClient.js` — no page changes.
 */

const ACCESS_TOKEN_KEY = 'careerpulse.accessToken';
const REFRESH_TOKEN_KEY = 'careerpulse.refreshToken';
const USER_KEY = 'careerpulse.user';

export function getAccessToken() {
  return localStorage.getItem(ACCESS_TOKEN_KEY);
}

export function getRefreshToken() {
  return localStorage.getItem(REFRESH_TOKEN_KEY);
}

export function getStoredUser() {
  const raw = localStorage.getItem(USER_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw);
  } catch {
    return null;
  }
}

/**
 * @param {{accessToken: string, refreshToken: string, userId: number, name: string, email: string, role: string}} authResponse
 */
export function storeSession(authResponse) {
  localStorage.setItem(ACCESS_TOKEN_KEY, authResponse.accessToken);
  localStorage.setItem(REFRESH_TOKEN_KEY, authResponse.refreshToken);
  localStorage.setItem(
    USER_KEY,
    JSON.stringify({
      userId: authResponse.userId,
      name: authResponse.name,
      email: authResponse.email,
      role: authResponse.role,
    }),
  );
}

export function clearSession() {
  localStorage.removeItem(ACCESS_TOKEN_KEY);
  localStorage.removeItem(REFRESH_TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
}
