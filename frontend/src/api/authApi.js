import axiosClient from './axiosClient';

export function registerRequest({ name, email, password }) {
  return axiosClient.post('/auth/register', { name, email, password }).then((res) => res.data);
}

export function loginRequest({ email, password }) {
  return axiosClient.post('/auth/login', { email, password }).then((res) => res.data);
}

export function logoutRequest() {
  return axiosClient.post('/auth/logout').then((res) => res.data);
}
