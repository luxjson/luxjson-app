export function shouldClearSessionAfterUnauthorized(status, requestUrl, responseCode) {
  const url = String(requestUrl || '');

  if (status === 401) {
    return !/\/auth\/login(?:[?#]|$)/i.test(url);
  }

  if (status === 403 && responseCode === 'ADMIN_REQUIRED') {
    return !url.includes('/community');
  }

  return false;
}
