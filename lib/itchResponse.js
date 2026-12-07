export function normalizeItchGames(payload) {
  return Array.isArray(payload?.games) ? payload.games : [];
}

export function normalizeItchOwnedKeys(payload) {
  const owned = payload?.owned_keys ?? payload?.games ?? payload?.owned ?? payload?.owned_games;
  return Array.isArray(owned) ? owned : [];
}

export function normalizeItchProfile(payload) {
  return payload?.user && typeof payload.user === 'object' ? payload.user : null;
}
