/** Runs the page: login, the lists, the details panel and the reports. */
import { api, clearLogin, send, setLogin } from './api.js';
import { startConsole, addSuggestions } from './console.js';
import { $, calm, countUp, el, slide } from './dom.js';

const STATUS = {
  DRAFT: 'Draft', SUBMITTED: 'Waiting for review', IN_REVIEW: 'In review', NEEDS_INFO: 'Needs info',
  APPROVED: 'Approved', DENIED: 'Denied', WITHDRAWN: 'Withdrawn',
};
const TYPE = { BUILDING_PERMIT: 'Building permit', BUSINESS_LICENSE: 'Business license', EVENT_PERMIT: 'Event permit' };
const MOVE = {
  SUBMITTED: 'Submit for review', IN_REVIEW: 'Start review', NEEDS_INFO: 'Ask for more info',
  APPROVED: 'Approve', DENIED: 'Deny', WITHDRAWN: 'Withdraw',
};
const NO_WAY_BACK = ['DENIED', 'WITHDRAWN'];
const VIEWS = {
  waiting: { tab: 'Waiting', staff: true },
  all: { tab: 'All applications', staff: true },
  reports: { tab: 'Reports', staff: true },
  mine: { tab: 'My applications', staff: false },
};

const state = { user: null, view: null, list: [], everything: [], filter: '', open: null };
let city = null;

// ---------- Small helpers ----------

const day = 86_400_000;
const date = iso => new Date(iso).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' });
const dateTime = iso => new Date(iso).toLocaleString(undefined, { month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit' });

function howLong(ms) {
  if (ms < 60_000) return 'less than a minute';
  const [n, unit] = ms < 3_600_000 ? [ms / 60_000, 'minute'] : ms < day ? [ms / 3_600_000, 'hour'] : [ms / day, 'day'];
  const whole = Math.floor(n);
  return `${whole} ${unit}${whole === 1 ? '' : 's'}`;
}

let toastTimer;
function toast(text, bad = false) {
  const box = $('#toast');
  box.textContent = text;
  box.className = bad ? 'show bad' : 'show';
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { box.className = ''; }, bad ? 6000 : 3200);
}

const button = (label, onclick, kind = '') => el(`button.button${kind && '.' + kind}`, { type: 'button', onclick }, el('span', {}, label));
const chip = status => el('span.chip', { data: { status } }, STATUS[status]);
const find = id => state.list.find(a => a.id === id) ?? state.everything.find(a => a.id === id);

// ---------- The 3D blueprint ----------

const SAMPLE = [
  ['BUILDING_PERMIT', 'APPROVED'], ['EVENT_PERMIT', 'SUBMITTED'], ['BUILDING_PERMIT', 'IN_REVIEW'],
  ['BUSINESS_LICENSE', 'APPROVED'], ['BUILDING_PERMIT', 'DRAFT'], ['BUILDING_PERMIT', 'APPROVED'],
  ['BUILDING_PERMIT', 'SUBMITTED'], ['BUSINESS_LICENSE', 'IN_REVIEW'], ['EVENT_PERMIT', 'APPROVED'],
  ['BUILDING_PERMIT', 'NEEDS_INFO'], ['BUILDING_PERMIT', 'IN_REVIEW'], ['BUSINESS_LICENSE', 'DRAFT'],
].map(([type, status], i) => ({ id: `sample-${i * 37}`, type, status }));

async function startCity() {
  try {
    const { City } = await import('./city.js');
    city = new City($('#city'), { onHover: hoverBuilding, onPick: id => state.user && openDetail(id) });
  } catch (problem) {
    document.body.classList.add('no-3d');   // no WebGL here: everything else still works
    console.warn('The 3D view is off:', problem);
    return;
  }
  window.addEventListener('resize', frameCity);
  frameCity();
  if (state.user) showCity(); else playSample();
}

/** Leaves room for the text that sits on top of the blueprint. */
function frameCity() {
  if (!city) return;
  const small = innerWidth < 900;
  city.wide = Boolean(state.user) && !small;
  city.turning = !state.user;
  if (!state.user) city.pad = small ? { top: 24, right: 20, bottom: 24, left: 20 } : { top: 60, right: 60, bottom: 230, left: 60 };
  else city.pad = small ? { top: 104, right: 16, bottom: 18, left: 16 } : { top: 22, right: 40, bottom: 20, left: 350 };
}

/** On the login screen, one building at a time moves to its next step. */
function playSample() {
  const next = { DRAFT: 'SUBMITTED', SUBMITTED: 'IN_REVIEW', IN_REVIEW: 'APPROVED', NEEDS_INFO: 'IN_REVIEW', APPROVED: 'DRAFT' };
  city.show(SAMPLE);
  let turn = 0;
  const timer = setInterval(() => {
    if (state.user) { clearInterval(timer); return; }
    if (calm.matches || document.hidden) return;
    const building = SAMPLE[(turn++ * 5) % SAMPLE.length];
    building.status = next[building.status];
    city.show(SAMPLE);
    if (building.status === 'APPROVED') city.celebrate(building.id);
  }, 1900);
}

function showCity() {
  if (!city || !state.user) return;
  city.yaw = 0;
  frameCity();
  city.show(state.everything);
  city.pick(state.open);
}

function hoverBuilding(id, event) {
  const tip = $('#city-tip');
  const application = id && state.user && find(id);
  document.querySelectorAll('.row').forEach(row => row.classList.toggle('lit', row.dataset.key === id));
  tip.hidden = !application;
  if (!application) return;
  tip.replaceChildren(el('b', {}, application.applicantName), el('span', {}, `${TYPE[application.type]}, ${STATUS[application.status].toLowerCase()}`));
  const area = $('#blueprint').getBoundingClientRect();
  tip.style.left = `${Math.min(event.clientX - area.left + 16, area.width - tip.offsetWidth - 12)}px`;
  tip.style.top = `${Math.max(8, Math.min(event.clientY - area.top - 12, area.height - tip.offsetHeight - 8))}px`;
}

// ---------- Login ----------

$('#login-form').addEventListener('submit', async event => {
  event.preventDefault();
  const submit = event.submitter ?? $('#login-form button[type=submit]');
  $('#login-error').textContent = '';
  submit.disabled = true;
  setLogin($('#email').value.trim(), $('#password').value);
  try {
    state.user = await api.me();
    $('#password').value = '';
    enterApp();
  } catch (problem) {
    clearLogin();
    $('#login-error').textContent = problem.status === 401 ? 'That email and password don\'t match. Try again.' : problem.message;
    $('#password').select();
  } finally {
    submit.disabled = false;
  }
});

document.querySelectorAll('.demo').forEach(demo => demo.addEventListener('click', () => {
  $('#email').value = demo.dataset.email;
  $('#password').focus();
}));

function enterApp() {
  document.body.dataset.screen = 'app';
  $('#login').hidden = true;
  for (const part of ['#topbar', '#app', '#console']) $(part).hidden = false;
  $('#who').replaceChildren(
    el('span', {}, el('b', {}, state.user.email), state.user.staff ? 'Staff' : 'Applicant'),
    button('Sign out', signOut, 'small'));
  $('#tabs').replaceChildren(...Object.entries(VIEWS)
    .filter(([, view]) => view.staff === state.user.staff)
    .map(([name, view]) => el('button', { type: 'button', data: { view: name }, onclick: () => show(name) }, view.tab)));
  scrollTo(0, 0);
  show(state.user.staff ? 'waiting' : 'mine');
}

function signOut() {
  clearLogin();
  location.reload();    // the simplest way to be sure nothing of theirs is left on the page
}

// ---------- Views ----------

async function show(view) {
  state.view = view;
  document.querySelectorAll('#tabs button').forEach(tab => {
    if (tab.dataset.view === view) tab.setAttribute('aria-current', 'page'); else tab.removeAttribute('aria-current');
  });
  closeDetail();
  $('#view').replaceChildren();
  document.body.classList.toggle('reports', view === 'reports');
  if (view === 'reports') await Promise.all([showReports(), refreshCity()]);
  else await refresh();
}

async function refreshCity() {
  try {
    state.everything = state.user.staff ? await api.all() : state.list;
    showCity();
    drawHeadline();
  } catch (problem) { toast(problem.message, true); }
}

/** Loads the current list again and redraws it. */
async function refresh() {
  const view = state.view;
  try {
    if (view === 'waiting') state.list = await api.waiting();
    if (view === 'mine') state.list = await api.mine();
    if (view === 'reports') return void await Promise.all([showReports(), refreshCity()]);
    await refreshCity();
    if (view === 'all') state.list = state.everything;
  } catch (problem) { toast(problem.message, true); return; }
  if (state.view === view) drawList();
}

/** The big text on top of the blueprint. */
function drawHeadline() {
  const everything = state.everything;
  const waiting = everything.filter(a => a.status === 'SUBMITTED');
  const longest = waiting.map(a => a.submittedAt).sort()[0];
  let number, title, line;
  if (state.view === 'waiting') {
    number = waiting.length;
    title = 'waiting for review';
    line = longest ? `The longest has waited ${howLong(Date.now() - new Date(longest))}.` : 'Nothing new right now.';
  } else if (state.view === 'mine') {
    number = everything.filter(a => ['SUBMITTED', 'IN_REVIEW', 'NEEDS_INFO'].includes(a.status)).length;
    title = 'with the permit office';
    line = `${everything.filter(a => a.status === 'APPROVED').length} approved so far.`;
  } else if (state.view === 'reports') {
    number = everything.filter(a => ['APPROVED', 'DENIED'].includes(a.status)).length;
    title = 'decided';
    line = `Out of ${everything.length} applications.`;
  } else {
    number = everything.length;
    title = number === 1 ? 'application' : 'applications';
    line = `${everything.filter(a => a.status === 'APPROVED').length} approved.`;
  }
  const big = el('strong', {});
  $('#city-text').replaceChildren(big, el('h1', {}, title), el('p', {}, line),
    state.user.staff ? '' : button('New application', openNewDialog, 'primary'));
  countUp(big, number);
}

function drawList() {
  slide($('#view'), () => {
    const parts = [];
    if (state.view === 'waiting') {
      const groups = [
        ['SUBMITTED', 'Waiting for review', 'New applications that nobody has picked up. The longest wait is first.'],
        ['IN_REVIEW', 'In review', ''],
        ['NEEDS_INFO', 'Waiting on the applicant', ''],
      ];
      for (const [status, title, hint] of groups) {
        const rows = state.list.filter(a => a.status === status);
        if (!rows.length && status !== 'SUBMITTED') continue;
        parts.push(el('section', {}, el('h2', {}, title, el('small', {}, rows.length)), hint && el('p.hint', {}, hint),
          rows.length ? el('div.rows', {}, rows.map(row)) : el('p.empty', {}, 'All caught up. New applications show up here when someone submits one.')));
      }
    } else {
      const used = Object.keys(STATUS).filter(s => state.list.some(a => a.status === s));
      if (state.filter && !used.includes(state.filter)) state.filter = '';
      const rows = state.filter ? state.list.filter(a => a.status === state.filter) : state.list;
      const pill = (value, label, count) => el('button.pill', {
        type: 'button', 'aria-pressed': state.filter === value, onclick: () => { state.filter = value; drawList(); },
      }, label, el('small', {}, count));
      if (used.length > 1) {
        parts.push(el('div.pills', { role: 'group', 'aria-label': 'Filter by status' }, pill('', 'All', state.list.length),
          used.map(s => pill(s, STATUS[s], state.list.filter(a => a.status === s).length))));
      }
      parts.push(rows.length ? el('div.rows', {}, rows.map(row)) : el('p.empty', {}, state.view === 'mine'
        ? 'You have no applications yet. Choose New application to start one.' : 'No applications yet.'));
    }
    $('#view').replaceChildren(...parts);
  });
}

function row(application) {
  const { id, applicantName, type, status, submittedAt, decidedAt } = application;
  const mine = state.view === 'mine';
  const open = ['SUBMITTED', 'IN_REVIEW', 'NEEDS_INFO'].includes(status);
  const when = open ? el('span', {}, el('b', {}, howLong(Date.now() - new Date(submittedAt))), 'since submitted')
    : decidedAt ? el('span', {}, el('b', {}, date(decidedAt)), status === 'APPROVED' ? 'approved' : 'denied')
      : submittedAt ? el('span', {}, el('b', {}, date(submittedAt)), 'submitted')
        : el('span', {}, el('b', {}, 'Not sent yet'), 'only you can submit it');
  if (!mine && !submittedAt) when.lastChild.textContent = 'still a draft';
  return el('button.row', {
    type: 'button',
    data: { key: id, status },
    'aria-pressed': state.open === id,
    onclick: () => openDetail(id),
    onpointerenter: () => city?.light(id),
    onpointerleave: () => city?.light(null),
    onpointermove: followPointer,
  },
  el('span.main', {}, el('b', {}, mine ? TYPE[type] : applicantName), mine ? `No. ${id.slice(0, 8)}` : TYPE[type]),
  chip(status), when);
}

/** Tells the CSS where the mouse is, so the glow can follow it. */
function followPointer(event) {
  const box = event.currentTarget.getBoundingClientRect();
  event.currentTarget.style.setProperty('--x', `${event.clientX - box.left}px`);
  event.currentTarget.style.setProperty('--y', `${event.clientY - box.top}px`);
}

// ---------- Details panel ----------

async function openDetail(id) {
  state.open = id;
  city?.pick(id);
  document.querySelectorAll('.row').forEach(r => r.setAttribute('aria-pressed', r.dataset.key === id));
  await drawDetail(id);
}

function closeDetail() {
  state.open = null;
  city?.pick(null);
  document.body.classList.remove('detail-open');
  document.querySelectorAll('.row').forEach(r => r.setAttribute('aria-pressed', false));
  $('#detail').replaceChildren(el('div.nothing', {}, el('b', {}, 'No application open'), 'Choose one from the list, or click its building.'));
}

async function drawDetail(id, justMoved = false) {
  let application, history, notes, moves;
  try {
    [application, history, notes, moves] = await Promise.all([api.one(id), api.history(id), api.notes(id), api.moves(id)]);
  } catch (problem) { toast(problem.message, true); return; }
  if (state.open !== id) return;     // they clicked another one while this was loading

  const { applicantName, applicantEmail, type, status } = application;
  const final = ['APPROVED', 'DENIED', 'WITHDRAWN'].includes(status);
  const steps = ['Submitted', 'In review', 'Decision'];
  const reached = { DRAFT: 0, SUBMITTED: 1, IN_REVIEW: 2, NEEDS_INFO: 2, APPROVED: 3, DENIED: 3 }[status]
    ?? (history.some(h => h.to === 'IN_REVIEW') ? 2 : history.some(h => h.to === 'SUBMITTED') ? 1 : 0);

  const panel = el('article', {},
    el('header', {},
      el('div', {}, el('h2', {}, applicantName), el('p', {}, `${TYPE[type]}. ${applicantEmail}`)),
      el('button.close', { type: 'button', 'aria-label': 'Close details', onclick: closeDetail }, '\u00d7')),
    el('div.state', {}, final
      ? el('p.stamp', { data: { status }, className: justMoved ? 'stamp fresh' : 'stamp' }, STATUS[status])
      : chip(status)),
    el('ol.steps', { data: { status } }, steps.map((step, i) => el('li', { className: i < reached ? 'done' : '' }, step))),
    moves.length ? el('div.actions', {}, moves.map(next => moveButton(application, next))) : '',
      status === 'DRAFT' && !state.user.staff ? el('div.actions', {}, deleteButton(id)) : '',
    el('section', {}, el('h3', {}, 'Notes from staff'),
      notes.length ? el('ul.notes', {}, notes.map(note => el('li', {}, el('p', {}, note.text), el('small', {}, `${note.author}, ${dateTime(note.writtenAt)}`))))
        : el('p.hint', {}, 'No notes yet.'),
      state.user.staff ? noteForm(id) : ''),
    el('section', {}, el('h3', {}, 'History'),
      history.length ? el('ol.history', {}, [...history].reverse().map(change => el('li', { data: { status: change.to } },
        el('b', {}, STATUS[change.to]), el('small', {}, `${change.changedBy}, ${dateTime(change.changedAt)}`))))
        : el('p.hint', {}, 'Nothing has happened yet. Submitting it is the first step.')),
    el('footer', {}, 'Application number', el('button.copy', {
      type: 'button', title: 'Copy', onclick: () => navigator.clipboard.writeText(id).then(() => toast('Number copied'), () => toast('Your browser blocked copying', true)),
    }, id)));
  const changed = $('#detail').dataset.id !== id || !$('#detail article');
  $('#detail').dataset.id = id;
  $('#detail').replaceChildren(panel);
  document.body.classList.add('detail-open');
  addSuggestions(id);
  if (changed) {
    $('#detail').scrollTop = 0;
    if (!calm.matches) panel.animate([{ opacity: 0, transform: 'translateX(18px)' }, { opacity: 1, transform: 'none' }], { duration: 320, easing: 'cubic-bezier(.2,.8,.2,1)' });
  }
}

function moveButton({ id, status }, next) {
  const label = next === 'IN_REVIEW' && status === 'NEEDS_INFO' ? 'Resume review' : MOVE[next];
  const good = ['SUBMITTED', 'IN_REVIEW', 'APPROVED'].includes(next);
  const node = button(label, async () => {
    // Denying and withdrawing can't be undone, so those ask once more.
    if (NO_WAY_BACK.includes(next) && !node.classList.contains('sure')) {
      node.classList.add('sure');
      node.firstChild.textContent = `Yes, ${label.toLowerCase()} it`;
      setTimeout(() => { node.classList.remove('sure'); node.firstChild.textContent = label; }, 4000);
      return;
    }
    node.disabled = true;
    try {
      await api.move(id, next);
      toast(`Now ${STATUS[next].toLowerCase()}`);
      await Promise.all([refresh(), drawDetail(id, true)]);
      if (next === 'APPROVED') city?.celebrate(id);
    } catch (problem) {
      toast(problem.message, true);
      await Promise.all([refresh(), drawDetail(id)]);
    }
  }, good ? 'primary' : NO_WAY_BACK.includes(next) ? 'danger' : '');
  return node;
}

function deleteButton(id) {
  return button('Delete draft', async () => {
    if (!confirm('Delete this draft?')) return;
    try {
      await api.remove(id);
      toast('Draft deleted');
      closeDetail();
      await refresh();
    } catch (problem) { toast(problem.message, true); }
  }, 'danger');
}

function noteForm(id) {
  const text = el('textarea', { rows: 2, maxLength: 2000, required: true, placeholder: 'What should the applicant know?', 'aria-label': 'New note' });
  return el('form.note-form', {
    onsubmit: async event => {
      event.preventDefault();
      try {
        await api.addNote(id, text.value);
        toast('Note added');
        await drawDetail(id);
      } catch (problem) { toast(problem.message, true); }
    },
  }, text, el('button.button.small', { type: 'submit' }, el('span', {}, 'Add note')));
}

// ---------- New application ----------

function openNewDialog() {
  const name = $('#new-name'), known = state.everything[0]?.applicantName;
  name.value = known ?? '';
  name.readOnly = Boolean(known);     // the API keeps the name from someone's first application
  $('#new-name-hint').textContent = known ? 'Taken from your first application.' : '';
  $('#new-error').textContent = '';
  $('#new-dialog').showModal();
}

$('#new-cancel').addEventListener('click', () => $('#new-dialog').close());
$('#new-form').addEventListener('submit', async event => {
  event.preventDefault();
  try {
    const created = await api.create($('#new-name').value, new FormData(event.target).get('type'));
    $('#new-dialog').close();
    state.filter = '';
    toast('Draft created. Submit it when you are ready.');
    await refresh();
    await openDetail(created.id);
  } catch (problem) { $('#new-error').textContent = problem.message; }
});

// ---------- Reports ----------

async function showReports() {
  let byStatus, byType, byClerk, time;
  try {
    [byStatus, byType, byClerk, time] = await Promise.all(
      ['by-status', 'by-type', 'by-clerk', 'processing-time'].map(api.report));
  } catch (problem) { toast(problem.message, true); return; }
  if (state.view !== 'reports') return;

  const bars = (counts, names) => {
    const most = Math.max(1, ...Object.values(counts));
    const used = Object.keys(names).filter(name => counts[name]);
    return used.length ? el('ul.bars', {}, used.map((name, i) => el('li', { data: { status: name }, style: { '--share': counts[name] / most, '--i': i } },
      el('span', {}, names[name]), el('i', {}), el('b', {}, counts[name])))) : el('p.hint', {}, 'Nothing to count yet.');
  };
  const average = el('strong', {});
  $('#view').replaceChildren(el('div.reports', {},
    el('section.time', {}, el('h2', {}, 'Average time to a decision'), average, el('p.hint', {}, 'From submitted to approved or denied.')),
    el('section', {}, el('h2', {}, 'By status'), bars(byStatus, STATUS)),
    el('section', {}, el('h2', {}, 'By type'), bars(byType, TYPE)),
    el('section', {}, el('h2', {}, 'By clerk'), byClerk.length ? el('table', {},
      el('thead', {}, el('tr', {}, ['Clerk', 'Decisions', 'Average time'].map(t => el('th', {}, t)))),
      el('tbody', {}, byClerk.map(c => el('tr', {}, el('td', {}, c.clerk), el('td', {}, c.decisions), el('td', {}, howLong(c.averageSeconds * 1000))))))
      : el('p.hint', {}, 'No decisions yet.'))));
  if (time.averageSeconds === null) average.textContent = 'None yet';
  else countUp(average, time.averageSeconds * 1000, howLong);
}

// ---------- Start ----------

startConsole({
  // After you send your own request, the lists reload so the page stays right.
  onChange: async () => {
    if (!state.user) return;
    await refresh();
    if (state.open) await drawDetail(state.open);
  },
  send,
});
closeDetail();
startCity();
