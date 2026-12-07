const MAX_DEBUG_ENTRIES = 80;
const MAX_MESSAGE_LENGTH = 1800;
const MAX_STACK_LENGTH = 3000;

export const DEBUG_TOOLS_ENABLED =
  (typeof __DEV__ !== 'undefined' && __DEV__) ||
  (typeof process !== 'undefined' &&
    process.env.EXPO_PUBLIC_DEBUG_TOOLS === '1');

let nextId = 1;
let entries = [];
let handlersInstalled = false;
const listeners = new Set();

function redactText(value) {
  return String(value ?? '')
    .replace(/\bBearer\s+[^\s"'&,}]+/gi, 'Bearer [REDACTED]')
    .replace(
      /\b(authorization|access[_-]?token|accesstoken|refresh[_-]?token|refreshtoken|token|password|secret|api[_-]?key)\b(\s*[:=]\s*)(["']?)[^\s,"'&}]+/gi,
      '$1$2[REDACTED]',
    )
    .slice(0, MAX_MESSAGE_LENGTH);
}

function redactValue(value, depth = 0, seen = new WeakSet()) {
  if (value == null || typeof value === 'boolean' || typeof value === 'number') {
    return value;
  }

  if (typeof value === 'string') return redactText(value);
  if (typeof value !== 'object') return String(value);
  if (depth > 5) return '[Max depth reached]';
  if (seen.has(value)) return '[Circular]';

  seen.add(value);

  if (Array.isArray(value)) {
    return value.slice(0, 30).map((item) => redactValue(item, depth + 1, seen));
  }

  return Object.fromEntries(
    Object.entries(value).slice(0, 50).map(([key, item]) => [
      key,
      /authorization|password|secret|token|api.?key/i.test(key)
        ? '[REDACTED]'
        : redactValue(item, depth + 1, seen),
    ]),
  );
}

function formatUnknown(value) {
  if (value instanceof Error) {
    return {
      message: redactText(`${value.name}: ${value.message}`),
      stack: redactText(value.stack || '').slice(0, MAX_STACK_LENGTH),
    };
  }

  if (typeof value === 'string') return { message: redactText(value) };

  try {
    return { message: JSON.stringify(redactValue(value), null, 2) || String(value) };
  } catch {
    return { message: redactText(value) };
  }
}

function notifyListeners() {
  for (const listener of listeners) {
    try {
      listener(entries);
    } catch {
      // A diagnostics subscriber must never interrupt application code.
    }
  }
}

export function recordDebugLog(level, source, message, details = null) {
  if (!DEBUG_TOOLS_ENABLED) return null;

  const normalized = formatUnknown(message);
  const safeDetails = details == null ? null : redactValue(details);

  const entry = {
    id: nextId++,
    timestamp: new Date().toISOString(),
    level: ['error', 'warning', 'info'].includes(level) ? level : 'info',
    source: redactText(source || 'app').slice(0, 80),
    message: normalized.message.slice(0, MAX_MESSAGE_LENGTH),
    stack: normalized.stack || (
      typeof safeDetails?.stack === 'string'
        ? safeDetails.stack.slice(0, MAX_STACK_LENGTH)
        : null
    ),
    details: safeDetails,
  };

  entries = [...entries, entry].slice(-MAX_DEBUG_ENTRIES);
  notifyListeners();
  return entry;
}

export function recordDebugError(error, source = 'runtime', details = null) {
  return recordDebugLog('error', source, error, details);
}

export function getDebugLogs() {
  return entries.slice();
}

export function clearDebugLogs() {
  entries = [];
  notifyListeners();
}

export function subscribeDebugLogs(listener) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

export function formatDebugReport(metadata = {}) {
  return JSON.stringify(
    {
      app: 'luxjson',
      generatedAt: new Date().toISOString(),
      metadata: redactValue(metadata),
      logCount: entries.length,
      logs: entries,
    },
    null,
    2,
  );
}

function formatConsoleArguments(args) {
  return args.map((value) => formatUnknown(value).message).join(' ');
}

export function installDebugHandlers() {
  if (!DEBUG_TOOLS_ENABLED || handlersInstalled) return;
  handlersInstalled = true;

  const runtime = globalThis;
  const errorUtils = runtime.ErrorUtils;

  if (
    errorUtils &&
    typeof errorUtils.setGlobalHandler === 'function' &&
    typeof errorUtils.getGlobalHandler === 'function'
  ) {
    const previousHandler = errorUtils.getGlobalHandler();

    // Preserve React Native's handler; diagnostics must never swallow fatal errors.
    if (typeof previousHandler === 'function') {
      errorUtils.setGlobalHandler((error, isFatal) => {
        recordDebugError(error, 'runtime.global', {
          fatal: Boolean(isFatal),
        });
        previousHandler(error, isFatal);
      });
    }
  }

  if (typeof console !== 'undefined') {
    const originalError = console.error?.bind(console);
    const originalWarn = console.warn?.bind(console);

    if (originalError) {
      console.error = (...args) => {
        recordDebugLog('error', 'console.error', formatConsoleArguments(args));
        originalError(...args);
      };
    }

    if (originalWarn) {
      console.warn = (...args) => {
        recordDebugLog('warning', 'console.warn', formatConsoleArguments(args));
        originalWarn(...args);
      };
    }
  }

  if (typeof runtime.addEventListener === 'function') {
    runtime.addEventListener('unhandledrejection', (event) => {
      recordDebugError(
        event?.reason || event,
        'runtime.unhandled-rejection',
      );
    });
  }

  recordDebugLog('info', 'startup', 'JavaScript diagnostics initialized.');
}
