const CONTROL_CHARACTERS = /[\u0000-\u001f\u007f]/;

function parseHttpsUrl(value, baseUrl) {
  if (typeof value !== 'string') return null;
  const candidate = value.trim();
  if (!candidate || candidate.startsWith('//') || CONTROL_CHARACTERS.test(candidate)) {
    return null;
  }

  try {
    const url = new URL(candidate, baseUrl);
    if (url.protocol !== 'https:' || url.username || url.password) return null;
    return url.href;
  } catch {
    return null;
  }
}

export function normalizeExternalUrl(value) {
  if (typeof value !== 'string') return null;
  const candidate = value.trim();
  if (!candidate || candidate.startsWith('//') || CONTROL_CHARACTERS.test(candidate)) return null;

  const absolute = /^[a-z][a-z\d+.-]*:\/\//i.test(candidate)
    ? candidate
    : `https://${candidate}`;

  return parseHttpsUrl(absolute);
}

export function resolveImageUrl(value, baseUrl = 'https://luxjson.is-a.dev') {
  return parseHttpsUrl(value, baseUrl);
}
