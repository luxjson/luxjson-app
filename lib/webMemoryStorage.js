const memory = new Map();

export function getMemoryValue(key) {
  return memory.has(key) ? memory.get(key) : null;
}

export function setMemoryValue(key, value) {
  memory.set(key, String(value ?? ''));
}

export function removeMemoryValue(key) {
  memory.delete(key);
}
