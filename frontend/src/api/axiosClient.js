import axios from 'axios';
import { getAccessToken, getRefreshToken, storeSession, clearSession } from '../utils/tokenStorage';

const baseURL = import.meta.env.VITE_API_BASE_URL || 'https://careerpulse-ai-sq0a.onrender.com/api';

const axiosClient = axios.create({ baseURL });

// --- Request interceptor: attach the access token, if we have one ---
axiosClient.interceptors.request.use((config) => {
  const token = getAccessToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// --- Response interceptor: on 401, refresh once and retry ---
//
// Concurrent requests can all hit a 401 at the same moment (e.g. a
// dashboard firing several calls right as the access token expires).
// Without coordination, each would independently call /auth/refresh,
// racing to overwrite the stored refresh token — whichever response
// lands last wins, and the others silently get a token that's already
// stale. `refreshPromise` below ensures only the *first* 401 triggers
// a refresh call; every other concurrent 401 just awaits that same
// promise and retries once it resolves.
let refreshPromise = null;

function onAuthFailure() {
  clearSession();
  if (window.location.pathname !== '/login') {
    window.location.href = '/login';
  }
}

axiosClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;
    const status = error.response?.status;

    if (status !== 401 || originalRequest._retry || originalRequest.url?.includes('/auth/')) {
      return Promise.reject(error);
    }

    const refreshToken = getRefreshToken();
    if (!refreshToken) {
      onAuthFailure();
      return Promise.reject(error);
    }

    originalRequest._retry = true;

    try {
      if (!refreshPromise) {
        refreshPromise = axios
          .post(`${baseURL}/auth/refresh`, { refreshToken })
          .then((res) => {
            storeSession(res.data);
            return res.data.accessToken;
          })
          .finally(() => {
            refreshPromise = null;
          });
      }

      const newAccessToken = await refreshPromise;
      originalRequest.headers.Authorization = `Bearer ${newAccessToken}`;
      return axiosClient(originalRequest);
    } catch (refreshError) {
      onAuthFailure();
      return Promise.reject(refreshError);
    }
  },
);

export default axiosClient;
