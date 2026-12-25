'use strict';
{
const STORED = 'jtd-sound-review', COLLECTIONS = ['moments', 'marks', 'sounds', 'checks', 'missing', 'notes'];
const READ_SECONDS = 10, RETRY_SECONDS = 15, TYPING_MS = 700;
/** How far back a mark looks for what was heard: the ear is slower than the list. */
const JUST_NOW = 2.5;
const GROUPS = {signal: 'Signals', boss: 'The boss fight', tower: 'Towers', loop: 'States that last', spell: 'Spells', enemy: 'Enemies',
  ui: 'Buttons and building', ambience: 'Rain, wind and thunder', music: 'Music'};
const HEARD = {m: 'many times a second', f: 'every few seconds', n: 'now and then', r: 'rare'};
const VERDICTS = {fine: 'Fine', uplift: 'Needs an uplift', remove: 'Take it out'};
const CHECKED = {fine: 'Fine', trouble: 'Something is wrong'};
const WANTED = {want: 'I want this', later: 'Can wait', silent: 'Leave it silent'};
const PROBLEMS = ['too loud', 'too soft', 'unpleasant', 'heard too often', 'does not fit', 'wrong moment', 'something is missing', 'crackle or click', 'I like this'];

const $ = id => document.getElementById(id);
function h(tag, props, ...children) {
  const element = document.createElement(tag);
  for (const [name, value] of Object.entries(props || {})) {
    if (name.startsWith('on')) element.addEventListener(name.slice(2), value);
    else if (name in element) element[name] = value;
    else element.setAttribute(name, value);
  }
  element.append(...children.flat(9).filter(child => child !== null && child !== undefined && child !== false && child !== ''));
  return element;
}
const button = (text, onclick, className = '') => h('button', {type: 'button', onclick, className}, text);
const say = (text, bad) => { $('said').textContent = text; $('said').className = bad ? 'bad' : 'soft'; };
const clock = seconds => Math.floor(seconds / 60) + ':' + String(Math.floor(seconds % 60)).padStart(2, '0');
const signed = db => (db > 0 ? '+' : '') + db + ' dB';
/** "tw.sniper.shot" as "Sniper shot"; the id itself is in the card, for Claude. */
const nameOf = id => {
  const words = id.split('.').slice(1).join(' ');
  return words[0].toUpperCase() + words.slice(1);
};
const parentOf = id => sounds.some(sound => sound.id === id) ? id : id.replace(/\.(start|end)$/, '');

/* Answers: one document a path, in this browser at once, in the page's store as soon as that was read. The newer of two wins. */
const docs = {}, unsent = new Set(), ready = new Set(), sending = new Set(), timers = {}, watchers = new Map(), faults = new Map();
let store = null;
try {
  const kept = JSON.parse(localStorage.getItem(STORED)) || {};
  Object.assign(docs, kept.docs);
  (kept.unsent || []).forEach(path => unsent.add(path));
} catch { /* A browser that keeps nothing still has the store. */ }
const collectionOf = path => path.split('/')[0];
function remember() {
  try {
    localStorage.setItem(STORED, JSON.stringify({docs, unsent: [...unsent]}));
  } catch { /* As above. */ }
}
function answer(path, change, wait = 0) {
  docs[path] = {...docs[path], ...change, listening_on: $('ears').value, saved_at: new Date().toISOString()};
  unsent.add(path);
  remember();
  clearTimeout(timers[path]);
  timers[path] = setTimeout(() => send(path), wait);
  showProgress();
  showSaving();
}
async function send(path) {
  if (!store || !ready.has(collectionOf(path)) || sending.has(path) || !unsent.has(path)) return;
  sending.add(path);
  const sent = docs[path];
  try {
    await store.doc(path).set(sent);
    if (docs[path] === sent) unsent.delete(path);
    faults.delete(path);
  } catch (fault) {
    faults.set(path, fault.message || fault.code || 'unknown fault');
  }
  sending.delete(path);
  remember();
  showSaving();
  if (!faults.has(path)) send(path);
}
const sendAll = () => [...unsent].forEach(send);
function arrived(collection, snapshot) {
  const news = [];
  for (const found of snapshot.docs) {
    const path = collection + '/' + found.id, theirs = found.data();
    if (docs[path] && docs[path].saved_at >= theirs.saved_at) continue;
    docs[path] = theirs;
    unsent.delete(path);
    news.push(path);
  }
  if (!snapshot.metadata.fromCache) {
    ready.add(collection);
    faults.delete(collection);
    sendAll();
  }
  if (news.length) {
    remember();
    news.forEach(path => (watchers.get(path) || []).forEach(show => show()));
    if (collection === 'marks') document.querySelectorAll('[data-marks]').forEach(list => list.show());
    showGeneral();
    showProgress();
  }
  showSaving();
}
function subscribe(collection) {
  let leave = null;
  leave = store.collection(collection).onSnapshot(snapshot => arrived(collection, snapshot), fault => {
    leave?.();
    faults.set(collection, fault.message || fault.code || 'unknown fault');
    showSaving();
    setTimeout(() => subscribe(collection), RETRY_SECONDS * 1000);
  });
}
async function connect() {
  setInterval(sendAll, RETRY_SECONDS * 1000);
  document.addEventListener('visibilitychange', () => { if (document.hidden) sendAll(); });
  setTimeout(() => { if (ready.size < COLLECTIONS.length) faults.set('store', 'no reply yet'); showSaving(); }, READ_SECONDS * 1000);
  store = await window.claude?.use?.('db').catch(() => null) || false;
  if (store) COLLECTIONS.forEach(subscribe);
  showSaving();
}
function showSaving() {
  if (ready.size === COLLECTIONS.length) faults.delete('store');
  const safe = ' Your answers stay in this browser. To be safe, copy them as text below and paste them to Claude.';
  const text = store === false ? 'This view cannot save.' + safe
    : faults.size ? 'Not saved yet (' + [...faults.values()][0] + '). The page tries again.' + safe
    : ready.size < COLLECTIONS.length ? 'Reading your saved answers.' : unsent.size ? 'Saving.' : 'All answers are saved. Claude can read them.';
  $('saving').textContent = text;
  $('trouble').textContent = text;
  $('trouble').hidden = store !== false && !faults.size;
}

/* Sound: one moment or one sound at a time. */
let moments = [], sounds = [], checks = [], missing = [], context = null, voices = [], playing = null, asked = 0;
const buffers = new Map(), packs = new Map();
function silence() {
  asked++;
  voices.forEach(voice => { try { voice.stop(); } catch { /* It had ended. */ } });
  voices = [];
  document.querySelectorAll('audio, video').forEach(each => each.pause());
  document.querySelectorAll('button.on').forEach(each => each.classList.remove('on'));
  playing = null;
}
const got = async src => {
  const reply = await fetch(src);
  if (!reply.ok) throw new Error('its file did not load (' + reply.status + ')');
  return reply;
};
/** The files of a group come together, the first time one of them is asked for. */
function packOf(group) {
  if (!packs.has(group)) packs.set(group, got('data/audio-' + group + '.json').then(reply => reply.json())
    .then(files => new Map(files.map(file => [file.src, file.data]))).catch(fault => { packs.delete(group); throw fault; }));
  return packs.get(group);
}
async function load(sound, {src}) {
  if (!buffers.has(src)) {
    const bytes = sound.pack ? Uint8Array.from(atob((await packOf(sound.group)).get(src)), letter => letter.charCodeAt(0)).buffer
      : await (await got('audio/' + src)).arrayBuffer();
    buffers.set(src, await context.decodeAudioData(bytes));
  }
  return buffers.get(src);
}
/** As loud as the game plays it, and by `wish` decibels louder, so that a wish can be heard before it is made. */
async function play(sound, file, pressed) {
  const again = playing === file.src;
  silence();
  if (again) return;
  const turn = asked;
  try {
    context ||= new AudioContext({sampleRate: 44100});
    await context.resume();
    say('Loading ' + nameOf(sound.id) + '.');
    const buffer = await load(sound, file);
    if (turn !== asked) return;
    const source = context.createBufferSource(), level = context.createGain();
    source.buffer = buffer;
    source.loop = sound.loop && !file.part;
    level.gain.value = 10 ** ((sound.master + sound.level + (docs['sounds/' + sound.id]?.gain_db || 0)) / 20);
    source.connect(level).connect(context.destination);
    source.onended = () => { if (turn === asked) silence(); };
    source.start();
    voices = [source];
    playing = file.src;
    pressed.classList.add('on');
    say((source.loop ? 'Playing round and round: ' : 'Playing: ') + nameOf(sound.id));
  } catch (fault) {
    say(nameOf(sound.id) + ' did not play: ' + fault.message, true);
  }
}

/* Controls that answer. */
function watch(path, show) {
  watchers.set(path, [...(watchers.get(path) || []), show]);
  show();
}
function choice(path, options, version) {
  const buttons = Object.entries(options).map(([verdict, text]) => {
    const each = button(text, () => {
      answer(path, {verdict: docs[path]?.verdict === verdict ? '' : verdict, version});
      show();
    });
    each.verdict = verdict;
    return each;
  });
  const stale = h('p', {className: 'soft', hidden: true}, 'It has changed since you judged it. Please listen again.');
  const show = () => {
    const known = docs[path] || {};
    buttons.forEach(each => each.setAttribute('aria-pressed', known.verdict === each.verdict));
    stale.hidden = !known.verdict || !version || known.version === version;
  };
  watch(path, show);
  return [h('div', {className: 'row'}, buttons), stale];
}
function noteFor(path, label) {
  const field = h('textarea', {rows: 2, placeholder: label});
  field.setAttribute('aria-label', label);
  field.addEventListener('input', () => answer(path, {note: field.value}, TYPING_MS));
  watch(path, () => { if (document.activeElement !== field) field.value = docs[path]?.note || ''; });
  return field;
}

/* In play: a moment, what is heard at each second of it, and marks. */
function heardAt(moment, time, back = JUST_NOW) {
  const now = new Map(), loops = new Map();
  for (const [at, name, begins] of moment.lines) {
    if (at > time) break;
    const id = parentOf(name), sound = sounds.find(each => each.id === id);
    if (!sound) continue;
    if (sound.loop && name === id) begins ? loops.set(id, 1) : loops.delete(id);
    else if (begins && at > time - back) now.set(id, (now.get(id) || 0) + 1);
  }
  return [...now, ...loops];
}
/** A player whose file is loaded when it is first started; a video shows only from then on. */
function player(kind, src, name) {
  const media = h(kind, {controls: true, preload: 'none', hidden: kind === 'video', playsInline: true});
  media.setAttribute('aria-label', name);
  let source = null;
  media.start = async at => {
    if (media.paused) silence();
    const turn = asked;
    try {
      say('Loading ' + name + '.');
      source ||= got(src).then(reply => reply.blob()).then(blob => { media.src = URL.createObjectURL(blob); });
      await source;
      if (turn !== asked) return;
      media.hidden = false;
      if (at !== undefined) media.currentTime = at;
      await media.play();
      say('Playing: ' + name);
    } catch (fault) {
      source = media.src ? source : null;
      say(name + ' did not play: ' + fault.message, true);
    }
  };
  media.addEventListener('play', () => document.querySelectorAll('audio, video').forEach(other => { if (other !== media) other.pause(); }));
  return media;
}
function momentCard(moment) {
  const path = 'moments/' + moment.id, heard = h('div', {className: 'now'});
  const audio = player('audio', moment.src, moment.name), video = moment.film && player('video', moment.film, moment.name);
  // The one played last: the list, the marks and the ways here from elsewhere follow it.
  let shown = '', used = video || audio;
  const start = at => used.start(at);
  const show = () => {
    const list = heardAt(moment, used.currentTime), key = list.join();
    if (key === shown) return;
    shown = key;
    heard.replaceChildren(...list.map(([id, times]) => button(nameOf(id) + (times > 1 ? ' ×' + times : ''), () => openSound(id), 'chip')));
  };
  const mark = () => {
    const at = Math.round(used.currentTime * 10) / 10, id = Date.now().toString(36) + Math.random().toString(36).slice(2, 6);
    answer('marks/' + id, {moment: moment.id, at, version: moment.version, heard: heardAt(moment, at).map(([each]) => each), about: [], problems: [], note: ''});
    list.show();
  };
  for (const each of [audio, video].filter(Boolean)) {
    each.mark = mark;
    each.addEventListener('play', () => { used = each; });
    each.addEventListener('timeupdate', () => { if (used === each) show(); });
  }
  const list = h('div', {'data-marks': moment.id});
  const cards = new Map();
  list.show = () => {
    const marks = marksOf(moment.id);
    for (const [markPath] of marks) if (!cards.has(markPath)) cards.set(markPath, markCard(markPath, start, list));
    list.replaceChildren(...marks.map(([markPath]) => cards.get(markPath)));
  };
  list.show();
  const card = h('article', {id: 'moment-' + moment.id}, h('h3', {}, moment.name),
    h('p', {}, moment.shows), h('p', {}, h('strong', {}, moment.ask)),
    h('div', {className: 'row'}, video && button('Watch, ' + clock(moment.seconds), () => video.start(), 'go'),
      button('Listen, ' + clock(moment.seconds), () => audio.start(), video ? '' : 'go'), button('Mark this moment', mark)), video, audio,
    h('p', {className: 'soft'}, 'Heard just now, press one to judge it alone:'), heard, list,
    h('div', {className: 'rate'}, choice(path, {fine: VERDICTS.fine, uplift: VERDICTS.uplift}, moment.version), noteFor(path, 'What works, what does not')));
  card.start = start;
  return card;
}
const marksOf = moment => Object.entries(docs).filter(([path, doc]) => path.startsWith('marks/') && doc.moment === moment && !doc.gone)
  .sort(([, a], [, b]) => a.at - b.at);
function markCard(path, start, list) {
  const doc = docs[path], toggles = (field, values, text) => h('div', {className: 'row'}, values.map(value => {
    const each = button(text(value), () => {
      const now = docs[path][field] || [];
      answer(path, {[field]: now.includes(value) ? now.filter(other => other !== value) : [...now, value]});
      show();
    }, 'chip');
    const show = () => each.setAttribute('aria-pressed', (docs[path][field] || []).includes(value));
    show();
    return each;
  }));
  return h('div', {className: 'mark'},
    h('div', {className: 'row'}, button('Hear ' + clock(doc.at) + ' again', () => start(Math.max(0, doc.at - 3))),
      button('Remove this mark', () => { answer(path, {gone: true}); list.show(); })),
    doc.heard.length > 0 && h('p', {className: 'soft'}, 'Which sound?'), toggles('about', doc.heard, nameOf),
    h('p', {className: 'soft'}, 'What about it?'), toggles('problems', PROBLEMS, value => value), noteFor(path, 'In your words'));
}
function showMoments() {
  const groups = [...new Set(moments.map(moment => moment.group))];
  return [h('p', {}, '“Watch” shows the board as the game paints it, in time with its sound; “Listen” is the sound alone. Only what has a sound is in these plays. What the game does in silence is listed under ', h('a', {href: '#missing'}, 'Not made yet'), '.'),
    h('p', {}, 'Press “Mark this moment”, or the key M, as soon as you hear something off. The page notes the second and what sounded.'),
    groups.map(name => [h('h2', {}, name), h('div', {className: 'cards plays'}, moments.filter(moment => moment.group === name).map(momentCard))])];
}

/* Every sound, at its level in the game. */
const filter = {group: '', state: '', words: ''};
const isStale = sound => docs['sounds/' + sound.id]?.verdict && docs['sounds/' + sound.id].version !== sound.version;
const STATES = {'': 'all', open: 'not judged here yet', uplift: 'needs an uplift', stale: 'changed since you judged', doubt: 'the measuring has a doubt', changed: 'the game changed since it was made'};
function fits(sound) {
  const verdict = docs['sounds/' + sound.id]?.verdict;
  const state = {'': true, open: !verdict, uplift: verdict === 'uplift' || verdict === 'remove', stale: isStale(sound), doubt: Boolean(sound.doubt), changed: Boolean(sound.changed)}[filter.state];
  return state && (!filter.group || sound.group === filter.group)
    && (sound.id + ' ' + nameOf(sound.id) + ' ' + sound.say).toLowerCase().includes(filter.words.toLowerCase());
}
function soundCard(sound) {
  const path = 'sounds/' + sound.id, takes = sound.files.filter(file => !file.part);
  const clip = sound.clip && player('video', sound.clip.src, nameOf(sound.id) + ' as it happens');
  const slide = h('input', {type: 'range', min: -12, max: 12, step: 1}), wish = h('output');
  slide.addEventListener('input', () => { answer(path, {gain_db: +slide.value, version: sound.version}, TYPING_MS); show(); });
  const show = () => {
    const db = docs[path]?.gain_db || 0;
    slide.value = db;
    wish.textContent = db ? signed(db) : 'as it is';
  };
  watch(path, show);
  const label = file => file.part ? 'Its ' + file.part : takes.length > 1 ? 'Take ' + (takes.indexOf(file) + 1) : 'Play';
  const places = moments.map(moment => [moment, moment.lines.find(([, name, begins]) => begins && parentOf(name) === sound.id)]).filter(([, line]) => line);
  return h('article', {id: 'sound-' + sound.id}, h('h3', {}, nameOf(sound.id)), h('p', {className: 'soft'}, sound.id
      + (sound.loop ? ', plays round and round' : HEARD[sound.heard] ? ', ' + HEARD[sound.heard] : '')
      + (sound.music ? '; its loudness changes with the fight, so judge that in play' : ', ' + (sound.level ? signed(sound.level) + ' in the game' : 'as loud as its file'))),
    h('p', {}, sound.say), sound.when && h('p', {className: 'soft'}, 'Played: ' + sound.when), sound.doubt && h('p', {className: 'doubt'}, sound.doubt),
    sound.changed && h('p', {className: 'doubt'}, h('strong', {}, 'The game changed since: '), sound.changed),
    h('div', {className: 'row'}, sound.files.map(file => {
      const each = button(label(file), () => play(sound, file, each), file === sound.files[0] ? 'go' : '');
      return each;
    }), clip && button('Watch it happen', () => clip.start(0))), clip,
    clip && h('p', {className: 'soft'}, 'In the picture it begins after ' + sound.clip.at.toFixed(1) + ' s, in the game’s mix. From “' + moments.find(each => each.id === sound.clip.moment).name + '”.'),
    places.length > 0 && h('details', {}, h('summary', {}, 'Hear it in play (' + places.length + ')'), h('div', {className: 'row'}, places.map(([moment, [at]]) =>
      button(moment.name + ', ' + clock(at), () => openMoment(moment.id, Math.max(0, at - 1.5)), 'chip')))),
    sound.said.length > 0 && h('details', {}, h('summary', {}, 'What you said in the rounds'),
      sound.said.map(each => h('p', {}, 'Round ' + each.round + ', ' + each.verdict + ': “' + each.note + '”'))),
    h('div', {className: 'rate'}, choice(path, VERDICTS, sound.version),
      h('label', {className: 'slide'}, h('span', {}, 'Louder or softer'), slide, wish), noteFor(path, 'What should change')));
}
function showSounds() {
  const cards = h('div', {className: 'cards'}), count = h('p', {className: 'soft', role: 'status'});
  const fill = () => {
    const found = sounds.filter(fits);
    count.textContent = found.length + ' of ' + sounds.length + ' sounds';
    cards.replaceChildren(...found.map(soundCard));
  };
  const pick = (label, field, options) => {
    const select = h('select', {id: 'filter-' + field}, Object.entries(options).map(([value, text]) => h('option', {value}, text)));
    select.value = filter[field];
    select.addEventListener('change', () => { filter[field] = select.value; fill(); });
    return h('label', {}, label, select);
  };
  const words = h('input', {type: 'search', id: 'filter-words', value: filter.words});
  words.addEventListener('input', () => { filter.words = words.value; fill(); });
  fill();
  return [h('p', {}, 'Every sound the game ships, as loud as the game plays it with both volumes full.'),
    h('div', {className: 'tools'}, h('label', {}, 'Find', words), pick('Kind', 'group', {'': 'all', ...GROUPS}), pick('Show', 'state', STATES)), count, cards];
}

function showChecks() {
  return [h('p', {}, 'What no page can play. Do these in the running game and say here what happened. There, the dev panel’s “Sound row” (Alt+Shift+O) also plays any sound by name.'),
    h('div', {className: 'cards'}, checks.map(check => h('article', {}, h('h3', {}, check.name), h('p', {}, check.how), h('p', {}, h('strong', {}, check.ask)),
      h('div', {className: 'rate'}, choice('checks/' + check.id, CHECKED), noteFor('checks/' + check.id, 'What happened')))))];
}

/* What the game does in silence, by when it is planned. */
function showMissing() {
  const groups = [...new Set(missing.map(each => each.group))];
  return [h('p', {}, 'The game shows each of these and has no sound of its own for it. None of them is a fault of the mix, so no need to mark them in the plays. Say which matter to you.'),
    groups.map(name => [h('h2', {}, name), h('div', {className: 'cards'}, missing.filter(each => each.group === name).map(each =>
      h('article', {id: 'missing-' + each.id}, h('h3', {}, each.name), h('p', {}, each.shows), h('p', {className: 'silent'}, h('strong', {}, 'Heard today: '), each.now),
        h('div', {className: 'rate'}, choice('missing/' + each.id, WANTED), noteFor('missing/' + each.id, 'What it should say, or be like')))))])];
}

/* What was answered, as a list and as text. */
function collected() {
  const line = (head, doc, more = []) => head + [...more, doc.gain_db ? signed(doc.gain_db) : '', doc.note].filter(Boolean).map(text => '; ' + text).join('');
  const wants = doc => doc && (doc.verdict || doc.note?.trim() || doc.gain_db);
  const moved = doc => doc.verdict !== 'fine' || doc.note?.trim() || doc.gain_db;
  const rows = [];
  for (const moment of moments) {
    const doc = docs['moments/' + moment.id];
    if (wants(doc)) rows.push({open: moved(doc), text: line(moment.name + ' (' + moment.id + '): ' + (VERDICTS[doc.verdict] || 'no verdict'), doc), go: () => openMoment(moment.id)});
    for (const [, mark] of marksOf(moment.id)) rows.push({open: true, go: () => openMoment(moment.id, Math.max(0, mark.at - 3), true),
      text: line(moment.name + ' (' + moment.id + ') at ' + clock(mark.at) + ': ' + ((mark.about.length ? mark.about : ['no sound named']).join(', ')), mark, mark.problems)});
  }
  for (const sound of sounds) {
    const doc = docs['sounds/' + sound.id];
    if (wants(doc)) rows.push({open: moved(doc), text: line(nameOf(sound.id) + ' (' + sound.id + '): ' + (VERDICTS[doc.verdict] || 'no verdict'), doc), go: () => openSound(sound.id)});
  }
  for (const check of checks) {
    const doc = docs['checks/' + check.id];
    if (wants(doc)) rows.push({open: moved(doc), text: line(check.name + ': ' + (CHECKED[doc.verdict] || 'no verdict'), doc), go: () => { location.hash = 'game'; }});
  }
  for (const each of missing) {
    const doc = docs['missing/' + each.id];
    if (wants(doc)) rows.push({open: doc.verdict === 'want' || Boolean(doc.note?.trim()), text: line('Not made yet, ' + each.name + ' (' + each.id + '): ' + (WANTED[doc.verdict] || 'no answer'), doc),
      go: () => { go('missing'); $('missing-' + each.id)?.scrollIntoView({block: 'start'}); }});
  }
  return rows;
}
function showList() {
  const open = collected().filter(row => row.open);
  return [h('h2', {}, 'What you want changed or remarked on'), open.length
    ? h('ul', {className: 'list'}, open.map(row => h('li', {}, row.text + ' ', button('Open', row.go, 'chip'))))
    : h('p', {}, 'Nothing yet. Marks, notes and everything that needs an uplift gather here.')];
}

/* The page. */
const VIEWS = {moments: showMoments, sounds: showSounds, game: showChecks, missing: showMissing, uplift: showList};
function render() {
  silence();
  watchers.clear();
  const name = location.hash.slice(1) in VIEWS ? location.hash.slice(1) : 'moments';
  document.querySelectorAll('nav a').forEach(link => link.hash === '#' + name ? link.setAttribute('aria-current', 'page') : link.removeAttribute('aria-current'));
  $('view').replaceChildren(...VIEWS[name]().flat(9));
}
/** Goes to a view at once, and not only when the browser tells of the new hash. */
function go(name) {
  if (location.hash !== '#' + name) history.replaceState(null, '', '#' + name);
  render();
}
function openSound(id) {
  Object.assign(filter, {group: '', state: '', words: ''});
  go('sounds');
  $('sound-' + id)?.scrollIntoView({block: 'start'});
}
function openMoment(id, at, quiet) {
  go('moments');
  const card = $('moment-' + id);
  card.scrollIntoView({block: 'start'});
  if (at !== undefined && !quiet) card.start(at);
}
function showProgress() {
  const part = (name, prefix, list) => {
    const done = list.filter(each => docs[prefix + each.id]?.verdict).length;
    return h('p', {}, name + ': ' + done + ' of ' + list.length, h('i', {}, h('b', {style: 'width:' + 100 * done / (list.length || 1) + '%'})));
  };
  $('progress').replaceChildren(part('Moments judged', 'moments/', moments), part('Sounds judged', 'sounds/', sounds), part('Checks in the game', 'checks/', checks),
    part('Not made yet, answered', 'missing/', missing));
}
function showGeneral() {
  const known = docs['notes/general'] || {};
  if (document.activeElement !== $('general')) $('general').value = known.note || '';
  if (known.listening_on && document.activeElement !== $('ears')) $('ears').value = known.listening_on;
}
async function begin() {
  const read = async name => {
    return (await got('data/' + name + '.json')).json();
  };
  $('stop').addEventListener('click', () => { silence(); say(''); });
  $('general').addEventListener('input', () => answer('notes/general', {note: $('general').value}, TYPING_MS));
  $('ears').addEventListener('change', () => answer('notes/general', {}));
  $('copy').addEventListener('click', async () => {
    const text = [...collected().map(row => '- ' + row.text), '- The whole: ' + ($('general').value || 'no note') + ' (on ' + ($('ears').value || 'not said') + ')'].join('\n');
    $('copied').value = text;
    $('copied').hidden = false;
    try {
      await navigator.clipboard.writeText(text);
      say('Copied.');
    } catch {
      $('copied').select();
      say('Copy it from the field below.');
    }
  });
  addEventListener('hashchange', render);
  addEventListener('keydown', event => {
    if (event.key.toLowerCase() !== 'm' || event.ctrlKey || event.metaKey || event.altKey || event.target.closest?.('textarea, select, input')) return;
    const audio = [...document.querySelectorAll('audio, video')].find(each => each.mark && !each.paused);
    if (audio) audio.mark();
  });
  try {
    [moments, sounds, checks, missing] = await Promise.all(['moments', 'sounds', 'checks', 'missing'].map(read));
  } catch (fault) {
    $('view').replaceChildren(h('p', {className: 'bad'}, 'The list of sounds did not load: ' + fault.message));
    return;
  }
  showGeneral();
  showProgress();
  render();
  connect();
}
begin();
}
