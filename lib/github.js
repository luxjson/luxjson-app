import { getItem, setItem } from './storage';
import { recordDebugError } from './debugLog';

export const DEFAULT_GITHUB_USER = 'luxjson';
const REQUEST_TIMEOUT_MS = 8000;

export async function fetchGithubProfile(
  username = DEFAULT_GITHUB_USER,
  { includeRepos = true, signal: externalSignal, timeoutMs = REQUEST_TIMEOUT_MS } = {},
) {
  const clean = String(username || DEFAULT_GITHUB_USER).trim();
  const headers = { Accept: 'application/vnd.github+json' };
  const controller = new AbortController();
  const abortFromCaller = () => controller.abort();
  let timedOut = false;

  if (externalSignal?.aborted) {
    controller.abort();
  } else {
    externalSignal?.addEventListener('abort', abortFromCaller, { once: true });
  }

  const timer = setTimeout(() => {
    timedOut = true;
    controller.abort();
  }, timeoutMs);

  try {
    const profileRequest = fetch(
      `https://api.github.com/users/${encodeURIComponent(clean)}`,
      { headers, signal: controller.signal },
    );
    const reposRequest = includeRepos
      ? fetch(
          `https://api.github.com/users/${encodeURIComponent(clean)}/repos?per_page=100&sort=pushed`,
          { headers, signal: controller.signal },
        )
      : Promise.resolve(null);

    const [profileResponse, reposResponse] = await Promise.all([
      profileRequest,
      reposRequest,
    ]);

    if (!profileResponse.ok) {
      throw new Error(`GitHub profile request failed with status ${profileResponse.status}`);
    }

    const profile = await profileResponse.json();
    if (!includeRepos) return { profile, repos: [] };

    if (!reposResponse?.ok) {
      throw new Error(`GitHub repositories request failed with status ${reposResponse?.status ?? 'unknown'}`);
    }

    return { profile, repos: await reposResponse.json() };
  } catch (error) {
    if (timedOut || !controller.signal.aborted) {
      recordDebugError(
        timedOut ? new Error('GitHub request timed out.') : error,
        'github.profile-request',
      );
    }
    if (timedOut) throw new Error('GitHub request timed out.');
    throw error;
  } finally {
    clearTimeout(timer);
    externalSignal?.removeEventListener('abort', abortFromCaller);
  }
}

export async function saveGithubConnection(username) {
  const clean = String(username || DEFAULT_GITHUB_USER).trim().replace(/^@/, '');
  await setItem('github-username', clean || DEFAULT_GITHUB_USER);
  return clean || DEFAULT_GITHUB_USER;
}

export async function getGithubConnection() {
  return (await getItem('github-username')) || DEFAULT_GITHUB_USER;
}
