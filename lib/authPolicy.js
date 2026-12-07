export function shouldClearSessionAfterUnauthorized(status, requestUrl) {
  if (status !== 401) return false;
  const url = String(requestUrl || '');
  return !/\/auth\/login(?:[?#]|$)/i.test(url);
}
