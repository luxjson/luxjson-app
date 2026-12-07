import axios from 'axios';
import { API_URL } from '../constants/config';
import { isTrustedApiRequestTarget } from './apiConfig';
import { getItem, removeItem } from './storage';
import { shouldClearSessionAfterUnauthorized } from './authPolicy';
import { recordDebugLog } from './debugLog';

let authToken = null;
let communityAuthToken = null;

export function setAuthToken(token) {
  authToken = token ? String(token) : null;
}

export function clearAuthToken() {
  authToken = null;
}

export function setCommunityAuthToken(token) {
  communityAuthToken = token ? String(token) : null;
}

export function clearCommunityAuthToken() {
  communityAuthToken = null;
}

export function getAuthToken() {
  return authToken;
}

export const api = axios.create({
  baseURL: API_URL,
  allowAbsoluteUrls: false,
  headers: {
    Accept: 'application/json',
  },
  timeout: 25000,
});

api.interceptors.request.use(
  async (config) => {
    const method = String(config.method || 'get').toLowerCase();
    const url = String(config.url || '');

    if (!isTrustedApiRequestTarget(url, config.baseURL, API_URL)) {
      throw new Error('Blocked API request to an untrusted destination.');
    }

    // Prevent per-request configuration from redirecting API credentials.
    config.baseURL = API_URL;
    config.allowAbsoluteUrls = false;

    const isCommunity = url.includes('/community');
    const isLogin = /\/auth\/login(?:[?#]|$)/i.test(url);

    let token = null;

    if (isCommunity) {
      /*
       * A comunidade usa SOMENTE o token da comunidade.
       * Não usamos lux-token como fallback porque ele pode
       * ter sido emitido por outro sistema/middleware.
       */
      token =
        communityAuthToken ||
        (await getItem('lux-community-token'));
    } else {
      /*
       * A API principal usa o token principal.
       */
      token =
        authToken ||
        (await getItem('lux-token'));
    }

    config.headers = config.headers || {};

    config.headers.Accept = 'application/json';

    if (
      ['post', 'put', 'patch', 'delete'].includes(method)
    ) {
      config.headers['Content-Type'] = 'application/json';
    }

    /*
     * Login nunca deve receber um Bearer antigo.
     */
    if (token && !isLogin) {
      config.headers.Authorization = `Bearer ${token}`;
    } else {
      delete config.headers.Authorization;
    }

    return config;
  },
  (error) => {
    recordDebugLog('error', 'api.request-interceptor', error);
    return Promise.reject(error);
  }
);

api.interceptors.response.use(
  (response) => response,

  async (error) => {
    const status = error?.response?.status;
    const url = String(error?.config?.url || '');
    const method = String(error?.config?.method || 'get').toUpperCase();
    const endpoint = url.split(/[?#]/, 1)[0] || '(unknown endpoint)';

    if (error?.code !== 'ERR_CANCELED') {
      recordDebugLog(
        status && status < 500 ? 'warning' : 'error',
        'api.request',
        `${method} ${endpoint} failed`,
        {
          status: status ?? null,
          code: error?.code ?? null,
          message: error?.message || 'Unknown API request error',
        },
      );
    }

    const responseCode = error?.response?.data?.code;

    if (shouldClearSessionAfterUnauthorized(status, url, responseCode)) {
      const isCommunity = url.includes('/community');

      if (isCommunity) {
        clearCommunityAuthToken();

        try {
          await removeItem('lux-community-token');
        } catch (storageError) {
          console.warn(
            'Não foi possível remover o token da comunidade:',
            storageError
          );
        }
      } else {
        clearAuthToken();

        try {
          await removeItem('lux-token');
        } catch (storageError) {
          console.warn(
            'Não foi possível remover o token principal:',
            storageError
          );
        }
      }
    }

    return Promise.reject(error);
  }
);

export function unwrapList(response) {
  const data = response?.data;

  if (Array.isArray(data)) {
    return data;
  }

  if (Array.isArray(data?.posts)) {
    return data.posts;
  }

  if (Array.isArray(data?.data)) {
    return data.data;
  }

  return [];
}

export function unwrapObject(response, key) {
  const data = response?.data;

  return data?.[key] ?? data?.data ?? data ?? null;
}

export function apiMessage(
  error,
  fallback = 'Não foi possível conectar à API do luxjson.'
) {
  return (
    error?.response?.data?.message ||
    error?.response?.data?.error ||
    fallback
  );
}

export function isBrowserCorsError(error) {
  return (
    typeof window !== 'undefined' &&
    !error?.response &&
    (
      error?.request ||
      /Network Error|CORS|cross-origin/i.test(
        String(error?.message || '')
      )
    )
  );
}

