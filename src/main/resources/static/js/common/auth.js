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
  localStorage.setItem('name', data.name ?? '');
  localStorage.setItem('style', String(data.style ?? ''));
}

export function clearAuth() {
  localStorage.removeItem('token');
  localStorage.removeItem('tokenType');
  localStorage.removeItem('personId');
  localStorage.removeItem('name');
  localStorage.removeItem('style');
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
