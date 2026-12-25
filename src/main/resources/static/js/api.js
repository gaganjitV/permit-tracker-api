/**
 * The only file that talks to the Spring API. Every request goes through send(), which
 * adds the login and tells the request log what happened.
 */

let login = null;          // kept in memory only, so a page refresh signs you out
const listeners = [];

export const onRequest = listener => listeners.push(listener);

export function setLogin(email, password) {
  const bytes = new TextEncoder().encode(`${email}:${password}`);
  login = 'Basic ' + btoa(String.fromCharCode(...bytes));
}

export function clearLogin() {
  login = null;
}

/** Sends one request. Gives back { ok, status, data } and never throws for a 4xx or 5xx. */
export async function send(method, path, body) {
  const url = new URL(path, location.origin);
  if (url.origin !== location.origin) throw new Error('Only addresses in this app are allowed.');

  const headers = { Accept: 'application/json' };
  if (login) headers.Authorization = login;
  if (body !== undefined) headers['Content-Type'] = 'application/json';

  const entry = { method, path: url.pathname + url.search, body, at: new Date() };
  const start = performance.now();
  try {
    const response = await fetch(url, {
      method,
      headers,
      body: body === undefined ? undefined : typeof body === 'string' ? body : JSON.stringify(body),
      credentials: 'omit',   // stops the browser's own login box from popping up on a 401
    });
    const text = await response.text();
    entry.status = response.status;
    entry.data = parse(text);
  } catch {
    entry.status = 0;
    entry.data = { detail: 'No answer from the server. Is the app still running?' };
  }
  entry.ms = Math.round(performance.now() - start);
  entry.ok = entry.status >= 200 && entry.status < 300;
  listeners.forEach(listener => listener(entry));
  return entry;
}

function parse(text) {
  if (!text) return null;
  try { return JSON.parse(text); } catch { return text; }
}

/** Like send(), but gives back only the data and throws an Error with the API's message. */
async function call(method, path, body) {
  const { ok, status, data } = await send(method, path, body);
  if (ok) return data;
  const fields = data?.errors && Object.entries(data.errors).map(([field, problem]) => `${field} ${problem}`).join(', ');
  const error = new Error(fields || data?.detail || `The server answered ${status}.`);
  error.status = status;
  throw error;
}

export const api = {
  me: () => call('GET', '/me'),
  mine: () => call('GET', '/applications/mine'),
  all: () => call('GET', '/applications'),
  waiting: () => call('GET', '/applications/waiting'),
  one: id => call('GET', `/applications/${id}`),
  history: id => call('GET', `/applications/${id}/history`),
  notes: id => call('GET', `/applications/${id}/notes`),
  moves: id => call('GET', `/applications/${id}/moves`),
  create: (applicantName, type) => call('POST', '/applications', { applicantName, type }),
  move: (id, status) => call('PATCH', `/applications/${id}/status`, { status }),
  addNote: (id, text) => call('POST', `/applications/${id}/notes`, { text }),
  remove: id => call('DELETE', `/applications/${id}`),
  report: name => call('GET', `/reports/${name}`),
};

