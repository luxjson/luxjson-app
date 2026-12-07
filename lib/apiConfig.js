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

  return localHttp ? url.origin + '/api' : fallback;
}

/**
 * Axios baseURL is not a security boundary: an absolute request URL or a
 * per-request baseURL override can redirect an Authorization header. This
 * app only needs relative API paths, so reject absolute and protocol-relative
 * targets before loading or attaching any saved credentials.
 */
export function isTrustedApiRequestTarget(requestUrl, requestBaseUrl, trustedBaseUrl) {
  try {
    const trusted = new URL(String(trustedBaseUrl || ''));
    const trustedPath = trusted.pathname.replace(/\/+$/, '') || '/';
    const requestBase = new URL(String(requestBaseUrl || trustedBaseUrl));

    if (
      trusted.username ||
      trusted.password ||
      trusted.search ||
      trusted.hash ||
      requestBase.username ||
      requestBase.password ||
      requestBase.search ||
      requestBase.hash ||
      requestBase.origin !== trusted.origin ||
      (requestBase.pathname.replace(/\/+$/, '') || '/') !== trustedPath
    ) {
      return false;
    }

    const candidate = String(requestUrl || '').trim();
    if (
      !candidate ||
      candidate.startsWith('//') ||
      /^[a-z][a-z\d+.-]*:/i.test(candidate) ||
      /[\u0000-\u001f\u007f\\]/.test(candidate)
    ) {
      return false;
    }

    // Mirror Axios URL joining while checking that normalized dot segments
    // cannot escape the configured /api prefix.
    const combinedPath =
      trustedPath.replace(/\/+$/, '') + '/' + candidate.replace(/^\/+/, '');
    const target = new URL(combinedPath, trusted.origin);
    const allowedPath =
      target.pathname === trustedPath ||
      target.pathname.startsWith(trustedPath.replace(/\/+$/, '') + '/');

    return (
      target.origin === trusted.origin &&
      target.protocol === trusted.protocol &&
      !target.username &&
      !target.password &&
      allowedPath
    );
  } catch {
    return false;
  }
}
