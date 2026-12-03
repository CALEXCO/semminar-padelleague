import { collection } from './api.js';
import {
  formatDate, formatEnum, hasRepeatedPlayers, isoToLocalInput, matchPayload, scoreAllowed, teamNames, userPayload,
} from './format.js';

const $ = (selector, root = document) => root.querySelector(selector);
const usersApi = collection('users');
const matchesApi = collection('matches');
let users = [];
let matches = [];
let latestLoad = 0;

// --- Messages. Text is always set with textContent, never parsed as HTML.

function showError(box, error) {
  const lines = [error.message, ...(error.details ?? [])];
  box.replaceChildren(...lines.map((line) => element('p', line)));
}

function clearMessages() {
  $('#error').replaceChildren();
  $('#status').textContent = '';
}

function element(tag, text, className) {
  const node = document.createElement(tag);
  node.textContent = text;
  if (className) {
    node.className = className;
  }
  return node;
}

// --- Lists

async function reload() {
  const load = ++latestLoad;
  try {
    const [newUsers, newMatches] = await Promise.all([usersApi.list(), matchesApi.list()]);
    if (load === latestLoad) {
      users = newUsers;
      matches = newMatches;
      render();
    }
  } catch (error) {
    if (load === latestLoad) {
      showError($('#error'), error);
    }
  }
}

function render() {
  $('#users').replaceChildren(...users.map((user) => row(
    [element('strong', user.name), element('span', formatEnum(user.level))],
    user.name,
    () => openUser(user.id),
    () => confirmDelete(`Delete the user "${user.name}"?`, usersApi, user.id, 'User deleted.', '#add-user'),
  )));
  $('#users-empty').hidden = users.length > 0;

  $('#matches').replaceChildren(...matches.map((match) => {
    const teams = `${teamNames(match.team1, users)} vs ${teamNames(match.team2, users)}`;
    const when = formatDate(match.scheduledAt);
    const details = [element('strong', teams), element('span', when), element('span', match.location),
      element('span', formatEnum(match.status))];
    if (match.score) {
      details.push(element('span', `Score: ${match.score}`));
    }
    const label = `match ${teams}, ${when}`;
    return row(details, label, () => openMatch(match.id),
      () => confirmDelete(`Delete the ${label}?`, matchesApi, match.id, 'Match deleted.', '#add-match'));
  }));
  $('#matches-empty').hidden = matches.length > 0;
  $('#matches-need-users').hidden = users.length >= 4;
  $('#add-match').disabled = users.length < 4;
}

function row(details, label, onEdit, onDelete) {
  const item = document.createElement('li');
  const text = element('div', '', 'details');
  text.append(...details);
  const actions = element('div', '', 'actions');
  for (const [name, className, handler] of [['Edit', 'secondary', onEdit], ['Delete', 'danger', onDelete]]) {
    const button = element('button', name, className);
    button.type = 'button';
    button.setAttribute('aria-label', `${name} ${label}`);
    button.addEventListener('click', handler);
    actions.append(button);
  }
  item.append(text, actions);
  return item;
}

// --- Dialogs

/** Connects a dialog's form to a submit action that cannot run twice at the same time. */
function setUpDialog(dialog) {
  const form = $('form', dialog);
  const errorBox = $('.error', dialog);
  let submit;
  let focusAfter;
  let busy = false;

  function setBusy(value) {
    busy = value;
    for (const button of dialog.querySelectorAll('.actions button')) {
      button.disabled = value;
    }
  }

  $('.cancel', dialog).addEventListener('click', () => dialog.close());
  dialog.addEventListener('cancel', (event) => {
    if (busy) {
      event.preventDefault();
    }
  });
  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    if (busy) {
      return;
    }
    setBusy(true);
    errorBox.replaceChildren();
    try {
      const message = await submit(Object.fromEntries(new FormData(form)));
      dialog.close();
      $('#status').textContent = message;
      await reload();
      // The row that opened the dialog was redrawn, so give focus a stable place.
      const target = $(focusAfter);
      (target.disabled ? $('#add-user') : target).focus();
    } catch (error) {
      showError(errorBox, error);
      if (error.status === 404) {
        reload();
      }
    } finally {
      setBusy(false);
    }
  });

  return {
    isOpen: () => dialog.open,
    open(onSubmit, focusSelector) {
      submit = onSubmit;
      focusAfter = focusSelector;
      errorBox.replaceChildren();
      dialog.showModal();
    },
  };
}

const userDialog = setUpDialog($('#user-dialog'));
const matchDialog = setUpDialog($('#match-dialog'));
const deleteDialog = setUpDialog($('#delete-dialog'));
const anyDialogOpen = () => userDialog.isOpen() || matchDialog.isOpen() || deleteDialog.isOpen();

/** Loads the stored record for editing; undefined means that it could not be loaded. */
async function load(api, id) {
  clearMessages();
  try {
    return await api.get(id);
  } catch (error) {
    showError($('#error'), error);
    if (error.status === 404) {
      reload();
    }
    return undefined;
  }
}

async function openUser(id) {
  const user = id ? await load(usersApi, id) : { name: '', level: 'BEGINNER' };
  if (!user || anyDialogOpen()) {
    return;
  }
  clearMessages();
  const form = $('#user-dialog form');
  $('#user-dialog-title').textContent = id ? 'Edit user' : 'Add user';
  form.elements.name.value = user.name;
  form.elements.level.value = user.level;
  userDialog.open(async (fields) => {
    await usersApi.save(id, userPayload(fields));
    return 'User saved.';
  }, '#add-user');
}

async function openMatch(id) {
  const match = id ? await load(matchesApi, id) : undefined;
  if ((id && !match) || anyDialogOpen()) {
    return;
  }
  clearMessages();
  const form = $('#match-dialog form');
  $('#match-dialog-title').textContent = id ? 'Edit match' : 'Add match';
  const players = match ? [...match.team1, ...match.team2] : [];
  document.querySelectorAll('#match-dialog .player').forEach((select, index) => fillPlayers(select, players[index]));
  form.elements.scheduledAt.value = match ? isoToLocalInput(match.scheduledAt) : '';
  form.elements.location.value = match?.location ?? '';
  form.elements.status.value = match?.status ?? 'SCHEDULED';
  form.elements.score.value = match?.score ?? '';
  updateScore();
  matchDialog.open(async (fields) => {
    const payload = matchPayload(fields, match);
    if (hasRepeatedPlayers(payload)) {
      throw new Error('A match needs four different users.');
    }
    await matchesApi.save(id, payload);
    return 'Match saved.';
  }, '#add-match');
}

function fillPlayers(select, selectedId) {
  const options = [new Option('Choose a user', '')];
  for (const user of users) {
    options.push(new Option(`${user.name} (#${user.id})`, user.id));
  }
  if (selectedId && !users.some((user) => user.id === selectedId)) {
    options.push(new Option(`User #${selectedId}`, selectedId));
  }
  select.replaceChildren(...options);
  select.value = selectedId ?? '';
}

function updateScore() {
  const { status, score } = $('#match-dialog form').elements;
  score.disabled = !scoreAllowed(status.value);
}

function confirmDelete(question, api, id, message, focusSelector) {
  if (anyDialogOpen()) {
    return;
  }
  clearMessages();
  $('#delete-question').textContent = question;
  deleteDialog.open(async () => {
    await api.remove(id);
    return message;
  }, focusSelector);
}

$('#match-dialog form').elements.status.addEventListener('change', updateScore);
$('#add-user').addEventListener('click', () => openUser());
$('#add-match').addEventListener('click', () => openMatch());
reload();
