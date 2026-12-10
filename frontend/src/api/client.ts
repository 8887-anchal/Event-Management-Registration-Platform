import axios from 'axios';

const TOKEN_KEY = 'eventsphere_token';
const ORG_KEY = 'eventsphere_org';

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  timeout: 20000,
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error?.response?.status === 401) {
      const path = window.location.pathname;
      if (!path.startsWith('/event/') && !path.startsWith('/tickets/') && path !== '/login' && path !== '/admin/login') {
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(ORG_KEY);
      }
    }
    return Promise.reject(error);
  }
);

export function getErrorMessage(err: any, fallback = 'Something went wrong'): string {
  return (
    err?.response?.data?.message ||
    err?.message ||
    fallback
  );
}

export function getFieldErrors(err: any): Record<string, string> {
  return err?.response?.data?.fieldErrors || {};
}

export const storageKeys = {
  TOKEN_KEY,
  ORG_KEY,
};
