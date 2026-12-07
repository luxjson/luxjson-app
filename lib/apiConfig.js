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
  if (url.pathname.replace(/\\/+$/, '') !== '/api') return fallback;

  if (url.origin === 'https://api.luxjson.is-a.dev') {
    return PRODUCTION_API_BASE_URL;
  }

  const localHttp =
    isDevelopment &&
    url.protocol === 'http:' &&
    LOCAL_HOSTS.has(url.hostname);

  return localHttp ? `${url.origin}/api` : fallback;
}

/**
 * Checks the actual URL Axios will target before an Authorization header is
 * attached. Axios baseURL alone is not a security boundary: absolute request
 * URLs and per-request baseURL overrides can otherwise redirect credentials.
 */
export function isTrustedApiRequestTarget(requestUrl, requestBaseUrl, trustedBaseUrl) {
  try {
    const trusted = new URL(String(trustedBaseUrl || ''));
    const trustedPath = trusted.pathname.replace(/\\/+$/, '') || '/';
    const requestBase = new URL(String(requestBaseUrl || trustedBaseUrl), trusted);

    if (
      trusted.username ||
      trusted.password ||
      requestBase.username ||
      requestBase.password ||
      requestBase.origin !== trusted.origin ||
      (requestBase.pathname.replace(/\\/+$/, '') || '/') !== trustedPath
    ) {
      return false;
    }

    const candidate = String(requestUrl || '').trim();
    if (!candidate || candidate.startsWith('//')) return false;

    let target;
    if (/^[a-z][a-z\\d+.-]*:/i.test(candidate)) {
      target = new URL(candidate);
    } else {
      // Axios combines a base URL with relative paths after removing leading
      // slashes from the request path. Reproduce that behavior for validation.
      const combinedPath = `${trustedPath.replace(/\\/+$/, '')}/${candidate.replace(/^\\/+/, '')}`;
      target = new URL(combinedPath, trusted.origin);
    }

    const allowedPath =
      target.pathname === trustedPath ||
      target.pathname.startsWith(`${trustedPath.replace(/\\/+$/, '')}/`);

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
