import { getItem, setItem } from './storage';

export const DEFAULT_GITHUB_USER = 'luxjson';

export async function fetchGithubProfile(username = DEFAULT_GITHUB_USER, { includeRepos = true } = {}) {
  const clean = String(username || DEFAULT_GITHUB_USER).trim();
  const headers = { Accept: 'application/vnd.github+json' };
  const profileResponse = await fetch(
    `https://api.github.com/users/${encodeURIComponent(clean)}`,
    { headers },
  );

  if (!profileResponse.ok) throw new Error('GitHub profile could not be loaded');

  const profile = await profileResponse.json();
  if (!includeRepos) return { profile, repos: [] };

  const reposResponse = await fetch(
    `https://api.github.com/users/${encodeURIComponent(clean)}/repos?per_page=100&sort=pushed`,
    { headers },
  );
  if (!reposResponse.ok) throw new Error('GitHub repositories could not be loaded');

  return { profile, repos: await reposResponse.json() };
}

export async function saveGithubConnection(username) {
  const clean = String(username || DEFAULT_GITHUB_USER).trim().replace(/^@/, '');
  await setItem('github-username', clean || DEFAULT_GITHUB_USER);
  return clean || DEFAULT_GITHUB_USER;
}

export async function getGithubConnection() {
  return (await getItem('github-username')) || DEFAULT_GITHUB_USER;
}

