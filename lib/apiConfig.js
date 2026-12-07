const PRODUCTION_API_BASE_URL = 'https://api.luxjson.is-a.dev/api';
const LOCAL_HOSTS = new Set(['localhost', '127.0.0.1', '[::1]', '10.0.2.2']);

export function resolveApiBaseUrl(configuredValue, isDevelopment = false) {
  const fallback = PRODUCTION_API_BASE_URL;
  const candidate = String(configuredValue || '').trim();
  if (!candidate) return fallback;

  let url;
  try {
    url = new URL(candidate);
  } catch {
    return fallback;
  }

  if (url.username || url.password || url.search || url.hash) return fallback;
  if (url.pathname.replace(/\/+$/, '') !== '/api') return fallback;

  if (url.origin === 'https://api.luxjson.is-a.dev') {
    return PRODUCTION_API_BASE_URL;
  }

  const localHttp =
    isDevelopment &&
    url.protocol === 'http:' &&
    LOCAL_HOSTS.has(url.hostname);

  return localHttp ? `${url.origin}/api` : fallback;
}
