export function getToken() {
  return localStorage.getItem('token');
}

export function getAuthHeader() {
  const token = getToken();
  if (!token) return null;
  return { Authorization: 'Bearer ' + token };
}

export function saveAuth(data) {
  localStorage.setItem('token', data.token || '');
  localStorage.setItem('tokenType', data.tokenType || 'Bearer');
  localStorage.setItem('personId', String(data.personId ?? ''));
  localStorage.setItem('username', data.username ?? data.name ?? '');
  localStorage.setItem('style', String(data.style ?? ''));
  localStorage.setItem('roles', JSON.stringify(Array.isArray(data.roles) ? data.roles : []));
}

export function clearAuth() {
  localStorage.removeItem('token');
  localStorage.removeItem('tokenType');
  localStorage.removeItem('personId');
  localStorage.removeItem('username');
  localStorage.removeItem('name');
  localStorage.removeItem('style');
  localStorage.removeItem('roles');
}

export function getRoles() {
  try {
    const raw = localStorage.getItem('roles');
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed : [];
  } catch (e) {
    return [];
  }
}

export function buildAuthedUrl(path) {
  const token = getToken();
  if (!token) return path;
  const hasQuery = String(path).includes('?');
  return path + (hasQuery ? '&' : '?') + 'access_token=' + encodeURIComponent(token);
}

export function redirectToLogin() {
  window.location.href = '/login.html';
}

export function redirectToStudents() {
  window.location.href = '/students.html';
}

export function ensureAuthed() {
  if (!getToken()) {
    redirectToLogin();
    return false;
  }
  return true;
}
