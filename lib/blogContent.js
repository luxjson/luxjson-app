const ENTITY_MAP = {
  amp: '&',
  apos: "'",
  gt: '>',
  lt: '<',
  nbsp: ' ',
  quot: '"',
  '#39': "'",
};

function decodeHtmlEntities(value) {
  return String(value || '').replace(/&(#x[\da-f]+|#\d+|[a-z]+);/gi, (match, entity) => {
    const normalized = entity.toLowerCase();
    if (Object.prototype.hasOwnProperty.call(ENTITY_MAP, normalized)) {
      return ENTITY_MAP[normalized];
    }

    const codePoint = normalized.startsWith('#x')
      ? Number.parseInt(normalized.slice(2), 16)
      : normalized.startsWith('#')
        ? Number.parseInt(normalized.slice(1), 10)
        : NaN;

    if (!Number.isInteger(codePoint) || codePoint < 0 || codePoint > 0x10ffff) {
      return match;
    }

    try {
      return String.fromCodePoint(codePoint);
    } catch {
      return match;
    }
  });
}

export function normalizeBlogContent(value) {
  const source = String(value || '');
  if (!/<\/?[a-z][^>]*>/i.test(source)) return source;

  return decodeHtmlEntities(
    source
      .replace(/<(script|style)\b[^>]*>[\s\S]*?<\/\1\s*>/gi, '')
      .replace(/<br\s*\/?>/gi, '\n')
      .replace(/<h1\b[^>]*>/gi, '\n\n# ')
      .replace(/<\/h1\s*>/gi, '\n\n')
      .replace(/<h2\b[^>]*>/gi, '\n\n## ')
      .replace(/<\/h2\s*>/gi, '\n\n')
      .replace(/<h3\b[^>]*>/gi, '\n\n### ')
      .replace(/<\/h3\s*>/gi, '\n\n')
      .replace(/<h4\b[^>]*>/gi, '\n\n#### ')
      .replace(/<\/h4\s*>/gi, '\n\n')
      .replace(/<p\b[^>]*>/gi, '')
      .replace(/<\/p\s*>/gi, '\n\n')
      .replace(/<li\b[^>]*>/gi, '\n• ')
      .replace(/<\/li\s*>/gi, '')
      .replace(/<\/?(?:ul|ol)\b[^>]*>/gi, '\n')
      .replace(/<blockquote\b[^>]*>/gi, '\n> ')
      .replace(/<\/blockquote\s*>/gi, '\n\n')
      .replace(/<pre\b[^>]*>/gi, '\n\n')
      .replace(/<\/pre\s*>/gi, '\n\n')
      .replace(/<(?:strong|b)\b[^>]*>/gi, '**')
      .replace(/<\/(?:strong|b)\s*>/gi, '**')
      .replace(/<(?:em|i)\b[^>]*>/gi, '*')
      .replace(/<\/(?:em|i)\s*>/gi, '*')
      .replace(/<code\b[^>]*>/gi, '`')
      .replace(/<\/code\s*>/gi, '`')
      .replace(/<[^>]*>/g, '')
      .replace(/[ \t]+\n/g, '\n')
      .replace(/\n{3,}/g, '\n\n')
      .trim(),
  );
}
