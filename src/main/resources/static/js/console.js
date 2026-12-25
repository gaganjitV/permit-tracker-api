/** The bar at the bottom: shows every request the page sends, and lets you send your own. */
import { onRequest } from './api.js';
import { $, el } from './dom.js';

const MEANING = {
  0: 'No answer', 200: 'OK', 201: 'Created', 400: 'Bad request', 401: 'Not logged in', 403: 'Not allowed',
  404: 'Not found', 405: 'Wrong method', 409: 'Conflict', 500: 'Server error',
};
const EXAMPLES = {
  POST: ['/applications', '{\n  "applicantName": "Your name",\n  "type": "BUILDING_PERMIT"\n}'],
  PATCH: ['/applications/{id}/status', '{\n  "status": "SUBMITTED"\n}'],
};
let openId = null, count = 0;

export function startConsole({ send, onChange }) {
  const bar = $('#console-bar');
  bar.append(el('b', {}, 'Requests'), el('span.latest', {}), el('span.hint', {}, 'Open'));
  bar.addEventListener('click', () => {
    const open = $('#console').classList.toggle('open');
    bar.setAttribute('aria-expanded', open);
    bar.lastChild.textContent = open ? 'Close' : 'Open';
  });

  onRequest(entry => {
    count++;
    bar.firstChild.textContent = `Requests (${count})`;
    bar.children[1].replaceChildren(...summary(entry));
    const log = $('#log');
    log.prepend(el('details', {}, el('summary', {}, ...summary(entry), el('time', {}, entry.at.toLocaleTimeString())),
      entry.body === undefined ? '' : el('div', {}, el('h4', {}, 'You sent'), json(entry.body)),
      el('div', {}, el('h4', {}, 'The API answered'), json(entry.data))));
    while (log.children.length > 80) log.lastChild.remove();
  });

  const method = $('#send-method'), path = $('#send-path'), body = $('#send-body'), hint = $('#send-hint');
  const withId = text => text.replace('{id}', openId ?? '{id}');
  method.addEventListener('change', () => {
    const [address, example] = EXAMPLES[method.value] ?? ['/applications/mine', ''];
    path.value = withId(address);
    body.value = example;
    body.disabled = method.value === 'GET';
    hint.textContent = path.value.includes('{id}') ? 'Open an application first and its number goes in here.' : '';
  });
  body.disabled = true;

  $('#send').addEventListener('submit', async event => {
    event.preventDefault();
    hint.textContent = '';
    try {
      const sent = method.value === 'GET' ? undefined : body.value;
      const entry = await send(method.value, path.value.trim(), sent);
      $('#log').firstChild.open = true;
      $('#log').scrollTop = 0;
      if (method.value !== 'GET' && entry.ok) await onChange();
    } catch (problem) { hint.textContent = problem.message; }
  });
  addSuggestions();
}

/** Fills the address suggestions, using the application that is open. */
export function addSuggestions(id) {
  openId = id ?? openId;
  const one = openId ? [`/applications/${openId}`, `/applications/${openId}/status`, `/applications/${openId}/history`, `/applications/${openId}/notes`, `/applications/${openId}/moves`] : [];
  $('#paths').replaceChildren(...['/me', '/applications', '/applications/mine', '/applications/waiting', '/applications?status=SUBMITTED',
    ...one, '/reports/by-status', '/reports/by-type', '/reports/by-clerk', '/reports/processing-time'].map(value => el('option', { value })));
  if ($('#send-path').value.includes('{id}') && openId) {
    $('#send-path').value = $('#send-path').value.replace('{id}', openId);
    $('#send-hint').textContent = '';
  }
}

function summary({ method, path, status, ms, ok }) {
  return [el('b.method', { data: { method } }, method), el('code', {}, path),
    el(ok ? 'b.good' : 'b.bad', {}, `${status || ''} ${MEANING[status] ?? ''}`.trim()), el('small', {}, `${ms} ms`)];
}

/** Colors the keys and values of some JSON. */
function json(value) {
  let text = value;
  if (typeof value === 'string') { try { text = JSON.stringify(JSON.parse(value), null, 2); } catch { /* not JSON: show it as it is */ } }
  else text = JSON.stringify(value, null, 2);
  const box = el('pre', {});
  let last = 0;
  for (const match of (text ?? 'Nothing').matchAll(/("(?:\\.|[^"\\])*")(\s*:)?|\b(?:true|false|null)\b|-?\d+(?:\.\d+)?/g)) {
    box.append(text.slice(last, match.index), el(match[2] ? 'span.key' : match[1] ? 'span.text' : 'span.value', {}, match[1] ?? match[0]));
    last = match.index + (match[1] ?? match[0]).length;
  }
  box.append((text ?? 'Nothing').slice(last));
  return box;
}
