import {clearAuth, redirectToLogin} from './auth.js';

export async function readErrorText(resp) {
  return await resp.text().catch(() => '');
}

export function handleUnauthorized(resp) {
  if (resp.status === 401) {
    clearAuth();
    redirectToLogin();
    return true;
  }
  return false;
}
