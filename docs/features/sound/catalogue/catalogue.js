'use strict';
{
const STORED = 'jtd-sound-catalogue';
const VERDICTS = ['keep', 'change', 'drop'];
const HEARD = {m: 'many times a second', f: 'every few seconds', n: 'now and then', r: 'rare'};
const GROUPS = {
  boss: 'The boss fight', tower: 'Towers', spell: 'Spells', enemy: 'Enemies', signal: 'Signals', ambience: 'Rain, wind and thunder',
  loop: 'States that last', ui: 'Buttons and building', interface: 'Buttons and building', music: 'Music in one piece'
};
/** What a part of the work takes, listening twice and answering; a comparison's and the tunes' own come from their lengths. */
const MINUTES = {scene: 3, calm: 5, set: 2.5, silent: 0.5, fight: 4, idea: 1, sound: 0.5};
const SITTING = 15;
const MADE = {code: 'written as code', found: 'cut from a recording', score: 'written as notes and played by a program'};
const TOO_LOUD = 'The mix went over full volume, which can crackle: ';
const TRIES = ['boss-health', 'pause-dulled', 'pause-slowed', 'time-back'].map(name => ({id: 'mech.' + name, way: 'tryout', round: 1}));
const SHORT = 2, OFF = -30;
/** The end of the name under which an earlier round's take of a layer runs in step with the new one. */
const EARLIER = '~before';

const $ = id => document.getElementById(id);
function h(tag, props, ...children) {
  const element = document.createElement(tag);
  for (const [name, value] of Object.entries(props || {})) {
    if (name.startsWith('on')) element.addEventListener(name.slice(2), value);
    else if (name in element && name !== 'list') element[name] = value;
    else element.setAttribute(name, value);
  }
  element.append(...children.flat(9).filter(child => child !== null && child !== undefined && child !== false));
  return element;
}
const button = (text, onclick, className = '') => h('button', {type: 'button', onclick, className}, text);
const asId = text => text.replace(/[^A-Za-z0-9_.:-]/g, '-');
const inDb = db => db <= OFF ? 'off' : (db > 0 ? '+' : '') + db + ' dB';
const loud = db => db <= OFF ? 0 : Engine.amp(db);
let sliders = 0;
function slider(name, {min, max, step = 1, value, show = String, change}) {
  const out = h('output', {}, show(value)), id = 'slide-' + ++sliders;
  const input = h('input', {id, type: 'range', min, max, step, value});
  input.addEventListener('input', () => { out.textContent = show(+input.value); change(+input.value); });
  const label = h('label', {className: 'slide', htmlFor: id}, h('span', {}, name), input, out);
  label.show = next => { input.value = next; out.textContent = show(next); };
  return label;
}
const tick = (text, checked, change) => h('label', {className: 'tick'},
  h('input', {type: 'checkbox', checked, onchange: event => change(event.target.checked)}), text);
const say = (text, bad) => { $('said').textContent = text; $('said').className = bad ? 'bad' : 'soft'; };

/*
 * What was answered: one document per path, kept in this browser at once and in the artifact's store as it allows.
 * Nothing is written to the store before it was read: `open` lets the owner answer, `ready` holds the collections that
 * were read, and an answer given to an unread one waits in `unread` with the version it was built on. If the store turns
 * out to hold another version, that one stands and the answer goes `aside` until the owner says which to keep.
 */
const COLLECTIONS = ['ratings', 'comparisons', 'notes'];
const READ_SECONDS = 10, RETRY_SECONDS = 15, WRITE_SECONDS = 20;
const answers = {
  docs: {}, unsent: new Set(), unread: new Map(), aside: {}, db: null, open: false, ready: new Set(), writing: new Set(),
  timers: {}, watchers: new Map(), faults: {read: new Map(), write: new Map()}
};
const collectionOf = path => path.split('/')[0];
const canKeep = (() => {
  try {
    localStorage.setItem(STORED + '-test', '1');
    localStorage.removeItem(STORED + '-test');
    return true;
  } catch {
    return false;
  }
})();
function readKept() {
  try {
    return {docs: {}, unsent: [], unread: [], aside: {}, ...JSON.parse(localStorage.getItem(STORED))};
  } catch {
    return {docs: {}, unsent: [], unread: [], aside: {}};
  }
}
/** Takes over what is newer than what this page knows: from another tab, an earlier visit or the page before an update. */
function takeOver(kept) {
  const unread = new Map(kept.unread || []), taken = [];
  for (const [path, doc] of Object.entries(kept.docs)) {
    const mine = answers.docs[path];
    if (mine && mine.saved_at >= doc.saved_at) continue;
    if (unread.has(path) && answers.ready.has(collectionOf(path)) && unread.get(path) !== (mine?.saved_at || '')) {
      if (!saysTheSame(mine, doc)) answers.aside[path] = doc;
      continue;
    }
    answers.docs[path] = doc;
    taken.push(path);
    if (kept.unsent.includes(path)) answers.unsent.add(path);
    else answers.unsent.delete(path);
    if (unread.has(path)) answers.unread.set(path, unread.get(path));
    else answers.unread.delete(path);
  }
  return taken;
}
let written = null;
/** Only another tab's words are taken over: this page's own earlier ones may have just given way to the store's. */
function takeOverTabs() {
  if (canKeep && localStorage.getItem(STORED) !== written) tell(takeOver(readKept()));
}
function remember() {
  if (!canKeep) return;
  takeOverTabs();
  try {
    written = JSON.stringify({docs: answers.docs, unsent: [...answers.unsent], unread: [...answers.unread], aside: answers.aside});
    localStorage.setItem(STORED, written);
  } catch (fault) {
    answers.faults.write.set('this browser', fault.message);
  }
}
function watch(path, show) {
  answers.watchers.set(path, [...(answers.watchers.get(path) || []), show]);
}
const tell = paths => {
  paths.forEach(path => (answers.watchers.get(path) || []).forEach(show => show()));
  if (paths.includes('notes/general')) showGeneral();
};
/** A control that answers: closed until the saved answers were read, or could not be. */
function answering(element) {
  element.classList.add('answering');
  element.inert = !answers.open;
  return element;
}
function openAnswers() {
  answers.open = true;
  document.querySelectorAll('.answering').forEach(element => { element.inert = false; });
  showSaving();
}
function answer(path, change, wait = 0) {
  if (!answers.open) return;
  if (!answers.ready.has(collectionOf(path)) && !answers.unread.has(path)) answers.unread.set(path, answers.docs[path]?.saved_at || '');
  answers.docs[path] = {...answers.docs[path], ...change, listening_on: $('ears').value, saved_at: new Date().toISOString()};
  answers.unsent.add(path);
  remember();
  showPlan();
  clearTimeout(answers.timers[path]);
  answers.timers[path] = setTimeout(() => send(path), wait);
  showSaving();
}
const within = (seconds, promise) => Promise.race([promise, new Promise((_, fail) =>
  setTimeout(() => fail(new Error('no reply in ' + seconds + ' seconds')), seconds * 1000))]);
async function send(path) {
  if (!answers.db || !answers.ready.has(collectionOf(path)) || answers.writing.has(path) || !answers.unsent.has(path)) return;
  answers.writing.add(path);
  const sent = answers.docs[path];
  try {
    await within(WRITE_SECONDS, answers.db.doc(path).set(sent));
    if (answers.docs[path] === sent) answers.unsent.delete(path);
    answers.faults.write.delete(path);
  } catch (fault) {
    answers.faults.write.set(path, fault.message || fault.code || 'unknown fault');
  }
  answers.writing.delete(path);
  remember();
  showSaving();
  if (!answers.faults.write.has(path)) send(path);
}
const sendAll = () => [...answers.unsent].forEach(send);
function showSaving() {
  const {read, write} = answers.faults, count = answers.unsent.size, left = count === 1 ? '1 answer is' : count + ' answers are';
  const where = (canKeep ? 'What you answer stays in this browser.' : 'This browser keeps nothing: what you answer is lost when this page closes.')
    + ' To be safe, copy all answers as text at the end of the page and paste them to Claude.';
  const unread = COLLECTIONS.some(collection => !answers.ready.has(collection));
  const [text, bad] = write.size ? [left + ' not saved (' + [...write.values()][0] + '). The page tries again every ' + RETRY_SECONDS + ' seconds. ' + where, true]
    : answers.db === false ? ['This view cannot save. ' + where, true]
    : read.size ? ['Your saved answers cannot be read (' + [...read.values()][0] + '). The page tries again. Nothing saved is written over. ' + where, true]
    : unread && answers.open ? ['Your saved answers could not be read yet, so some may be missing here. Nothing saved is written over. ' + where, true]
    : unread ? ['Reading your saved answers. You can listen meanwhile; answering opens in a moment.', false]
    : [count ? 'Saving.' : 'All answers are saved. Claude can read them.', false];
  $('saving').textContent = text;
  $('saving').className = bad ? 'bad' : '';
  const aside = Object.keys(answers.aside).length;
  $('trouble').hidden = !bad && !aside && answers.open;
  $('trouble').className = bad || aside ? 'bad' : '';
  $('trouble').replaceChildren(...[
    (bad || !answers.open) && h('p', {}, text),
    aside > 0 && h('div', {className: 'row'}, h('p', {}, aside + (aside === 1 ? ' answer' : ' answers')
      + ' you gave before the saved ones could be read differ from what was saved. The saved ones stand unless you say otherwise.'),
      button('Use my newer ones', () => settleAside(true)), button('Keep the saved ones', () => settleAside(false)))
  ].filter(Boolean));
}
function settleAside(newer) {
  const aside = answers.aside;
  answers.aside = {};
  if (newer) for (const [path, doc] of Object.entries(aside)) {
    answers.docs[path] = {...doc, saved_at: new Date().toISOString()};
    answers.unsent.add(path);
  }
  remember();
  tell(Object.keys(aside));
  showPlan();
  showSaving();
  sendAll();
}
function showGeneral() {
  const known = answers.docs['notes/general'] || {};
  if (document.activeElement !== $('general')) $('general').value = known.note || '';
  if (known.listening_on && document.activeElement !== $('ears')) $('ears').value = known.listening_on;
}
const saysTheSame = (a, b) => {
  const plain = doc => JSON.stringify(Object.entries({...doc, saved_at: 0, listening_on: 0}).sort(([x], [y]) => x < y ? -1 : 1));
  return plain(a) === plain(b);
};
function arrived(collection, snapshot) {
  const fresh = !snapshot.metadata.fromCache, news = [];
  takeOverTabs();
  for (const found of snapshot.docs) {
    const path = collection + '/' + found.id, theirs = found.data(), mine = answers.docs[path];
    if (answers.unread.has(path)) {
      if (!fresh || answers.unread.get(path) === theirs.saved_at) continue;
      if (!saysTheSame(mine, theirs)) answers.aside[path] = mine;
    } else if (mine && mine.saved_at >= theirs.saved_at) continue;
    answers.docs[path] = theirs;
    answers.unsent.delete(path);
    answers.unread.delete(path);
    news.push(path);
  }
  if (fresh) {
    answers.ready.add(collection);
    answers.faults.read.delete(collection);
    [...answers.unread.keys()].filter(path => collectionOf(path) === collection).forEach(path => answers.unread.delete(path));
  }
  if (news.length) {
    remember();
    tell(news);
    showPlan();
    if (!stage && !single && !$('view').contains(document.activeElement)) render();
  }
  if (!answers.open && COLLECTIONS.every(each => answers.ready.has(each))) openAnswers();
  showSaving();
  if (fresh) sendAll();
}
function subscribe(collection) {
  let leave = null;
  leave = answers.db.collection(collection).onSnapshot(snapshot => arrived(collection, snapshot), fault => {
    leave?.();
    answers.faults.read.set(collection, fault.message || fault.code || 'unknown fault');
    showSaving();
    setTimeout(() => subscribe(collection), RETRY_SECONDS * 1000);
  });
}
async function connect() {
  showSaving();
  setTimeout(() => { if (!answers.open) openAnswers(); }, READ_SECONDS * 1000);
  setInterval(sendAll, RETRY_SECONDS * 1000);
  document.addEventListener('visibilitychange', () => { if (document.hidden) sendAll(); });
  addEventListener('storage', event => {
    if (event.key !== STORED) return;
    takeOverTabs();
    showPlan();
    showSaving();
  });
  answers.db = await window.claude?.use?.('db').catch(() => null) || false;
  if (answers.db) COLLECTIONS.forEach(subscribe);
  else openAnswers();
}

/* The catalogue: takes (one sound made one way), music sets, and comparisons of takes that share an id. */
/** The films of the bosses' fights, each with its one player: a view that is drawn anew keeps it where it stood. */
let fights = [];
let takes = [], tunes = [], composerOrder = [], references = [], unmade = [], sets = [], comparisons = [], machines = [], world = null, scene = null;
const pathOf = subject => 'ratings/' + asId([subject.id, subject.way, 'r' + subject.round].join('_'));
const rating = subject => answers.docs[pathOf(subject)] || {};
const gainOf = subject => rating(subject).gain_db || 0;
const group = (list, key) => {
  const groups = new Map();
  for (const item of list) groups.set(key(item), [...(groups.get(key(item)) || []), item]);
  return groups;
};
/** A fixed order of its own for every sound, so that one reveal says nothing of the next comparison. */
function shuffled(ways, taken) {
  const seed = [...ways[0].id].reduce((sum, letter) => Math.imul(sum ^ letter.charCodeAt(0), 16777619), 2166136261);
  const random = Engine.seeded(seed), named = order => order.map(way => way.way).join('|');
  let order = [];
  // A few draws find an order no other sound shows; two sounds share one only where the orders run out.
  for (let draw = 0; draw < 20 && (!order.length || taken.has(named(order))); draw++) {
    const left = ways.toSorted((a, b) => a.way < b.way ? -1 : 1);
    order = [];
    while (left.length) order.push(...left.splice(Math.floor(random() * left.length), 1));
  }
  taken.add(named(order));
  return order;
}
function arrange(records) {
  tunes = records.filter(record => record.category === 'sketch' || /\.sketch\.\d+$/.test(record.id))
    .sort((a, b) => a.id.localeCompare(b.id, 'en', {numeric: true}));
  const told = machines.map(machine => machine.sketches).find(sketches => tunes.length && sketches?.round === tuneRound());
  if (told) tunes.sort((a, b) => told.shown.indexOf(a.id) - told.shown.indexOf(b.id));
  composerOrder = (told?.composer || []).filter(id => tunes.some(tune => tune.id === id));
  references = records.filter(record => record.category === 'reference');
  const stems = records.filter(record => record.stem && !tunes.includes(record));
  takes = records.filter(record => ![...stems, ...tunes, ...references].includes(record));
  sets = [...group(stems, stem => stem.set + '|' + stem.way).values()].map(setOf);
  sets.push(...machines.filter(machine => machine.without_stems).map(({sets: [id]}) => ({id, way: 'none', stems: [], round: 1})));
  sets.forEach(set => {
    set.table = machines.find(machine => machine.sets.includes(set.id)) || {
      start: 'all', free: true, about: {}, short: {}, states: {all: {label: 'All layers', stems: set.stems.map(stem => stem.stem)}}
    };
    if (set.earlier) set.earlier.table = {...set.table, ...set.table.earlier, short: {[set.id]: set.table.earlier?.short || shortName(set)}, health: null};
    const order = Object.values(set.table.states).flatMap(state => [...state.once || [], ...state.stems]);
    set.stems.sort((a, b) => order.indexOf(a.stem) - order.indexOf(b.stem));
    set.others = sets.filter(other => other.id === set.id).length > 1;
  });
  const taken = new Set();
  comparisons = [...group(takes, take => take.id).values()].filter(ways => ways.length > 1).map(ways => {
    const hidden = shuffled(ways, taken);
    return {id: ways[0].id, say: ways[0].say, ways: hidden, path: 'comparisons/' + asId([ways[0].id, ...hidden.map(way => way.way + '-r' + way.round).sort()].join('_'))};
  });
  comparisons.forEach(comparison => comparison.ways.forEach(take => { take.comparison = comparison; }));
  scene = {...world.scenes[0], way: 'scene', round: Math.max(...records.map(record => record.round))};
}
/** A layer made anew at another tempo leaves the older layers behind: they stay together as the set's `earlier` round. */
function setOf(list) {
  const newest = list.reduce((a, b) => b.round > a.round ? b : a), inStep = stem => stem.bpm === newest.bpm;
  const set = {id: newest.set, way: newest.way, stems: list.filter(inStep), round: newest.round, changed: list.some(stem => stem.before)};
  const before = list.map(stem => stem.before ? {...stem, ...stem.before, before: null} : stem);
  if (before.every(inStep)) return set;
  const left = before.filter(stem => !inStep(stem));
  return {...set, stems: set.stems.map(stem => ({...stem, before: null})), earlier: {...set, stems: left, round: Math.max(...left.map(stem => stem.round)), changed: false}};
}
const madeBy = way => {
  const [first, ...rest] = way.split(', ');
  return [MADE[first] || first, ...rest].join(', ');
};
/** Whose recording it is and on what terms, word for word as its maker recorded them; null for what was made for this game. */
function origin(record, what = 'A recording by ') {
  const links = record.links || [];
  if (!links.length) return null;
  return h('p', {className: 'soft'}, what + (record.author || 'an author not named') + '. Licence: ' + (record.licence || 'not named') + '. From ',
    links.map((link, i) => [i > 0 && ', ', h('a', {href: link, target: '_blank', rel: 'noopener'}, new URL(link).hostname)]));
}
const stoodOut = (flags, of = '') => flags.length > 0 && h('details', {className: 'soft'},
  h('summary', {}, 'What stood out in the measurements' + of + ' (' + flags.length + ')'), flags.map(flag => h('p', {}, flag)));
const best = comparison => answers.docs[comparison.path]?.best;
/** Of a sound made in several ways only the one the owner prefers still needs a rating. */
const toRate = take => !take.comparison || best(take.comparison) === take.way;
const rated = subject => Boolean(rating(subject).verdict);
function find(id) {
  const ways = takes.filter(take => take.id === id);
  const take = ways.find(way => way.comparison && best(way.comparison) === way.way) || ways[0];
  return take ? {files: take.files, gain: Engine.amp(gainOf(take))} : null;
}
const groupName = sound => sound.group || GROUPS[sound.category] || sound.category;
function takeGroups() {
  const order = Object.values(GROUPS), groups = group(takes, groupName);
  return [...groups].sort(([a], [b]) => (order.indexOf(a) + 99) % 99 - (order.indexOf(b) + 99) % 99);
}
const tuneRound = () => Math.max(...tunes.map(tune => tune.round));
const rankingPath = () => 'ratings/' + asId('mus.twins.sketch_ranking_r' + tuneRound());
const ranking = () => answers.docs[rankingPath()]?.favourites || [];
const choiceSaved = () => Boolean(answers.docs[rankingPath()]?.saved_choice);
const tuneName = i => 'Tune ' + String.fromCharCode(65 + i);
const tunesJudged = () => choiceSaved() || tunes.every(rated);
const anchor = name => 'sounds-' + name.toLowerCase().replace(/[^a-z]+/g, '-');

/** The whole listening in its order, cut into sittings. Built from what exists and not from what is answered, so a sitting keeps its content. */
function sittings() {
  const levels = sets.filter(set => set.table.free), fights = sets.filter(set => !set.table.free);
  const part = (name, link, minutes, done) => ({name, link, minutes, done});
  const parts = [
    part('The busy wave', 'wave', MINUTES.scene, () => rated(scene)),
    part('The level\'s music gives way', 'calm', MINUTES.calm, () => Boolean(calmSaved().chosen)),
    ...levels.map(set => part('The level\'s music, each choice by itself', 'music', set.stems.length ? MINUTES.set : MINUTES.silent, () => rated(set))),
    ...comparisons.map(comparison => part('Blind comparisons', 'compare', comparisonMinutes(comparison), () => best(comparison))),
    ...(tunes.length ? [part('A tune for the twins', 'music-tunes', tunes.reduce((sum, tune) => sum + tune.files[0].seconds * 1.5 + 8, 0) / 60, tunesJudged)] : []),
    ...fights.map(set => part('The twins\' fight', 'music-fight', MINUTES.fight, () => rated(set))),
    ...TRIES.map(idea => part('Mechanics to try', 'music-tries', MINUTES.idea, () => rated(idea))),
    ...takeGroups().flatMap(([name, list]) => [...group(list, take => take.id).values()].map(ways => part(name, anchor(name), MINUTES.sound, () => settled(ways))))
  ];
  const first = cut(parts, 1)[0], rest = parts.slice(first.length);
  return [first, ...(rest.length ? cut(rest, Math.ceil(minutesOf(rest) / SITTING)) : [])];
}
const minutesOf = parts => parts.reduce((sum, part) => sum + part.minutes, 0);
/** In order, into `count` sittings of about one length; into more only where one would take longer than a sitting may. */
function cut(parts, count) {
  const made = [[]], share = minutesOf(parts) / count;
  for (const next of parts) {
    const spent = minutesOf(made.at(-1)), over = made.length < count && spent + next.minutes / 2 > share;
    if (made.at(-1).length && (over || spent + next.minutes > SITTING)) made.push([]);
    made.at(-1).push(next);
  }
  return made;
}
/** Each way heard one and a half times, a long one for its first twenty seconds, a short one often, and a moment to choose. */
function comparisonMinutes({ways}) {
  const heard = ways.reduce((sum, way) => sum + Math.min(20, Math.max(4, way.files.find(file => !file.part).seconds)), 0);
  return (heard * 1.5 + 20) / 60;
}
const settled = ways => {
  const comparison = ways[0].comparison;
  return comparison ? Boolean(best(comparison)) && ways.filter(toRate).every(rated) : rated(ways[0]);
};
function showPlan() {
  const all = sittings(), left = parts => parts.filter(part => !part.done()), minutes = parts => Math.max(1, Math.round(minutesOf(parts)));
  const at = all.findIndex(parts => left(parts).length);
  const steps = parts => h('ol', {}, [...group(parts, part => part.name)].map(([name, same]) => {
    const open = left(same);
    return h('li', {}, h('a', {href: '#' + same[0].link}, h('span', {}, name),
      h('small', {}, open.length ? open.length + (open.length < same.length ? ' of ' + same.length : '') + ' to answer, about ' + minutes(open) + ' min' : 'done'),
      h('i', {}, h('b', {style: 'width:' + 100 * (same.length - open.length) / same.length + '%'}))));
  }));
  if (at < 0) {
    $('plan').replaceChildren(h('p', {}, 'Everything is answered. Thank you.'));
    return;
  }
  const begun = left(all[at]).length < all[at].length;
  $('plan').replaceChildren(
    h('h2', {}, (at === 0 && !begun ? 'Your first sitting: about ' : 'Sitting ' + (at + 1) + ' of ' + all.length + ': about ') + minutes(left(all[at])) + ' min' + (begun ? ' left' : '')),
    h('p', {}, 'Go through these in order.'), steps(all[at]),
    ...all.slice(at + 1).map((parts, i) => h('details', {}, h('summary', {}, 'Later, sitting ' + (at + i + 2) + ' of ' + all.length + ': about ' + minutes(left(parts)) + ' min'), steps(parts))));
}

/* One long thing plays at a time (a loop, a row of eight, a set, the wave); a single sound plays over it. */
let stage = null, single = null, turn = 0, asked = 0;
function clearStage() {
  turn++;
  asked++;
  stage?.stop();
  stage = null;
}
/** `what` names the sound if it fails, never its file, which could tell a blind pair's sides apart; `over` runs if it never starts. */
async function perform(files, begin, owner, {what = owner?.say || owner?.id || 'This', over} = {}) {
  clearStage();
  endSingle();
  const mine = turn;
  pauseFilms();
  // Loading counts as playing: whatever switches or stops what plays finds it here.
  stage = {owner, level() {}, stop: () => over?.()};
  try {
    await Engine.open(takes[0]?.files[0].rate || sets[0]?.stems[0].files[0].rate || 44100);
    say('Loading.');
    const loaded = await Engine.loadAll(files, (done, all) => { if (all > 3 && mine === turn) say('Loading, ' + done + ' of ' + all + ' files.'); });
    if (mine !== turn) return;
    say('');
    stage = {owner, ...begin(loaded)};
  } catch (fault) {
    if (mine !== turn) return;
    clearStage();
    say(what + ' did not play: ' + fault.message, true);
  }
}
function endSingle() {
  single?.stop();
  single?.over?.();
  single = null;
}
async function playOnce(file, gain, note = '', owner = null, over = null, what = owner?.say || owner?.id || 'This') {
  const mine = ++asked;
  pauseFilms();
  say('Loading.');
  try {
    await Engine.open(file.rate);
    const buffer = await Engine.load(file);
    if (mine !== asked) return null;
    endSingle();
    single = Object.assign(Engine.voice(buffer, {gain}), {owner, over});
    say(note);
    return single;
  } catch (fault) {
    if (mine === asked) say(what + ' did not play: ' + fault.message, true);
  }
}
let refreshTries = null;
setInterval(() => {
  stage?.tick?.();
  if (single && single.ends < Engine.now()) {
    endSingle();
    say('');
  }
  refreshTries?.();
}, 100);
function pauseFilms(kept) {
  Object.values(filmOf).filter(film => film !== kept).forEach(film => film.pause());
}
function silenceAll() {
  silenceFor(null);
}
/** All is silent but this film. */
function silenceFor(film) {
  pauseFilms(film);
  clearStage();
  endSingle();
  Engine.silence();
  say('');
}

/* Views */
function rateBlock(subject, gainChanged, circumstances = () => ({})) {
  const path = pathOf(subject), field = asId(path);
  const save = (change, wait) => answer(path, {
    id: subject.id, way: subject.way, round: subject.round, verdict: '', gain_db: 0, note: '', ...answers.docs[path], ...change
  }, wait);
  const buttons = VERDICTS.map(verdict => button(verdict, () => {
    save({verdict: rating(subject).verdict === verdict ? '' : verdict, ...circumstances()});
    show();
  }));
  const gain = gainChanged && slider('Louder or softer', {min: -18, max: 12, value: gainOf(subject), show: inDb, change: db => {
    level = db;
    save({gain_db: db}, 600);
    gainChanged(Engine.amp(db));
  }});
  const note = h('textarea', {id: 'note-' + field, rows: 2, placeholder: 'What to change, in your own words', 'aria-label': 'Note on ' + subject.id});
  note.addEventListener('input', () => save({note: note.value}, 900));
  const withMusic = h('p', {className: 'soft'});
  let level = gainOf(subject);
  function show() {
    const known = rating(subject);
    if (gain && level !== gainOf(subject)) {
      level = gainOf(subject);
      gainChanged(Engine.amp(level));
    }
    withMusic.textContent = known.verdict && known.music ? 'Judged with the music: ' + shortName(sets.find(set => set.id === known.music.id) || known.music) : '';
    buttons.forEach((b, i) => b.setAttribute('aria-pressed', known.verdict === VERDICTS[i]));
    if (gain) gain.show(known.gain_db || 0);
    if (document.activeElement !== note) note.value = known.note || '';
  }
  show();
  watch(path, show);
  return answering(h('div', {className: 'rate'}, gain, h('div', {className: 'row'}, buttons), withMusic, note));
}
function lastTime(subject, round) {
  const said = rating({...subject, round});
  return said.verdict || said.note
    ? h('p', {}, 'Last time you said: ' + [said.verdict, said.note].filter(Boolean).join(', ') + (said.gain_db ? ' (' + inDb(said.gain_db) + ')' : '')) : null;
}

function loopButtons(files, gain, name, take) {
  const body = files.find(file => !file.part), parts = files.length > 1 && files.some(file => file.part);
  let held = null;
  const begin = (offset, note, after) => perform(files, loaded => {
    const used = offset ? [body] : files;
    held = Engine.hold(used, loaded, {gain: gain(), offset});
    const joins = held.begins + body.seconds - offset;
    say(note);
    return {
      level: value => held.level(value),
      stop: () => held.stop(),
      tick: () => after?.(joins - Engine.now())
    };
  }, take);
  return [
    button('Loop ' + name, () => begin(0, 'Looping.'), 'go'),
    button(parts ? 'Let it die away' : 'Stop', () => { if (stage?.owner === take) clearStage(); say(''); }),
    button('Hear the join', () => begin(Math.max(0, body.seconds - 2), 'The join comes in two seconds.', left => {
      if (left < -3) silenceAll();
      else say(left > 0 ? 'The join comes in ' + left.toFixed(1) + ' seconds.' : 'That was the join.');
    }))
  ];
}
let spread = true;
function shotButtons(files, gain, take) {
  const state = {last: -1, gap: {m: 160, f: 500}[take.heard] || 800};
  const next = () => state.last = Engine.pick(files.length, state.last);
  const ordered = take.order === 'sequence';
  const variants = files.map((file, i) => button(ordered ? String(i + 1) : files.length > 1 ? 'Variant ' + (i + 1) : 'Play', () => {
    state.last = i;
    playOnce(file, gain(), '', take);
  }));
  const rows = [h('div', {className: 'row'}, variants, files.length > 1 && !ordered && button('Any variant', () => playOnce(files[next()], gain(), 'Variant ' + (state.last + 1) + '.', take)))];
  if (ordered) {
    rows.push(h('div', {className: 'row'}, button('All in order, one a second', () => perform(files, loaded => {
      const out = Engine.bus(gain()), start = Engine.now() + 0.05;
      const voices = files.map((file, i) => Engine.voice(loaded.get(file.src), {when: start + i, to: out}));
      return {level: value => Engine.glide(out, value), stop: () => voices.forEach(voice => voice.stop())};
    }, take))));
    return rows;
  }
  if (files[0].seconds > SHORT) return rows;
  rows.push(h('div', {className: 'row'},
    button('Eight in a row', () => perform(files, loaded => {
      const out = Engine.bus(gain()), start = Engine.now() + 0.05;
      const voices = Array.from({length: 8}, (_, i) => Engine.voice(loaded.get(files[next()].src), {
        when: start + i * state.gap / 1000, rate: spread ? Math.pow(2, (Math.random() * 2 - 1) * 40 / 1200) : 1, to: out
      }));
      return {level: value => Engine.glide(out, value), stop: () => voices.forEach(voice => voice.stop())};
    }, take)),
    tick('Pitch varies a little', spread, on => { spread = on; })),
  slider('Time between', {min: 50, max: 1500, step: 10, value: state.gap, show: ms => (ms / 1000).toFixed(2) + ' s', change: ms => { state.gap = ms; }}));
  return rows;
}
function soundCard(take) {
  const gain = () => Engine.amp(gainOf(take)), loops = take.kind === 'loop';
  const play = (files, name) => loops ? [h('div', {className: 'row'}, loopButtons(files, gain, name, take))] : shotButtons(files, gain, take);
  const level = value => { if (stage?.owner === take) stage.level(value); if (single?.owner === take) Engine.glide(single.level, value); };
  return h('article', {},
    h('h3', {}, take.say || take.id),
    h('p', {className: 'soft'}, [take.id, 'heard: ' + (HEARD[take.heard] || take.heard), take.files.find(f => !f.part)?.seconds.toFixed(2) + ' s', 'round ' + take.round,
      madeBy(take.way)].filter(Boolean).join(' · ')),
    take.listen_for && h('p', {}, 'Listen for: ' + take.listen_for),
    take.second_way_coming && h('p', {className: 'soft'}, 'A second way of making this is coming, to compare with this one.'),
    origin(take),
    stoodOut(take.flags),
    take.before && [lastTime(take, take.before.round), h('p', {className: 'soft'}, 'Before, round ' + take.before.round + ':'),
      ...(loops ? play(take.before.files, 'the old one') : [h('div', {className: 'row'}, take.before.files.map((file, i) => button('Old ' + (i + 1), () => playOnce(file, gain(), '', take))))]),
      h('p', {className: 'soft'}, 'Now, round ' + take.round + ':')],
    play(take.files, take.before ? 'the new one' : 'it'),
    inFight(take),
    rateBlock(take, level));
}
const fightOf = boss => fights.find(fight => fight.bosses.includes(boss));
/** One film a group: two bosses of one fight have the same one twice, since an element stands in one place only. */
const filmOf = {};
/** The boss's fight as the game would play it, over the sounds of it. */
function fightFilm(boss) {
  const fight = fightOf(boss);
  if (!fight) return null;
  const film = filmOf[boss] ||= h('video', {src: fight.src, controls: true, preload: 'none', playsInline: true, className: 'fight', onplay: event => silenceFor(event.target), 'aria-label': 'The fight of ' + fight.bosses.join(' and ')});
  return [h('p', {className: 'soft'}, 'The fight in the game\'s own mix, brought about by hand so that every moment comes.'), film];
}
/** Where the fight first holds the sound, a second and a half before it. */
function inFight(take) {
  const fight = fightOf(take.group), line = fight?.lines.find(([, id]) => id === take.id);
  return line && h('div', {className: 'row'}, button('Watch it in the fight, at ' + Math.floor(line[0]) + ' s', () => {
    const film = filmOf[take.group];
    film.currentTime = Math.max(0, line[0] - 1.5);
    film.scrollIntoView({block: 'center'});
    film.play();
  }));
}
let filter = 'left';
function soundsView() {
  const tests = {left: take => toRate(take) && !rated(take), changed: take => take.before, all: () => true};
  const names = {left: 'Still to rate', changed: 'Only what changed', all: 'All'};
  if (filter === 'changed' && !takes.some(tests.changed)) filter = 'left';
  const pickers = Object.keys(tests).filter(key => key !== 'changed' || takes.some(tests.changed)).map(key => {
    const choice = button(names[key], () => { filter = key; render(); });
    choice.setAttribute('aria-pressed', filter === key);
    return choice;
  });
  const waiting = group(unmade.filter(sound => sound.id), groupName);
  const made = takeGroups(), all = [...made, ...[...waiting.keys()].filter(name => !made.some(([known]) => known === name)).map(name => [name, []])];
  let count = 0;
  const index = [];
  const groups = all.map(([name, list]) => {
    const blind = [...new Set(list.map(take => take.comparison))].filter(comparison => comparison && !best(comparison)
      && (filter !== 'changed' || comparison.ways.some(tests.changed)));
    const cards = list.filter(take => !blind.includes(take.comparison) && tests[filter](take)).map(soundCard);
    cards.push(...blind.map(comparison => h('article', {}, h('h3', {}, comparison.say || comparison.id),
      h('p', {}, 'Made in ' + comparison.ways.length + ' ways. '), h('a', {href: '#compare'}, 'Hear them side by side first'))));
    count += cards.length;
    const rows = filter === 'changed' ? [] : (waiting.get(name) || []).map(sound => h('li', {},
      sound.id + ', not made yet, round ' + parseInt(sound.first_round) + ': ' + sound.say));
    if (cards.length) index.push(h('a', {href: '#' + anchor(name)}, name + ' (' + cards.length + ')'));
    return cards.length + rows.length ? h('section', {id: anchor(name)}, h('h2', {}, name), cards.length > 0 && fightFilm(name),
      cards.length > 0 && h('div', {className: 'cards'}, cards), rows.length > 0 && h('ul', {className: 'unmade'}, rows)) : null;
  });
  return [h('div', {className: 'row'}, pickers), !count && h('p', {}, 'Nothing here is left to rate. Choose All to hear everything again.'), h('div', {className: 'row index'}, index), ...groups];
}

const shortName = set => (set.table?.short?.[set.id] || set.id) + (set.others ? ', ' + madeBy(set.way) : '');
/** The set's table with one more state, in which a boss's health brings the layers in, if the set has layers enough. */
function tableOf(set, states = set.table.states) {
  const health = set.table.health, has = name => set.stems.some(stem => stem.stem === name);
  const enough = health && health.steps.flatMap(step => step.stems).filter(has).length >= 3;
  return {...set.table, states: enough
    ? {...states, health: {label: 'The boss\'s health drives the music', ...health, stems: health.steps[0].stems}} : states};
}
/** The table with each layer's earlier take beside the new one, and a state for each layer that is only ever heard alone. */
function withEarlier(set, table) {
  const changed = new Set(set.stems.filter(stem => stem.before).map(stem => stem.stem));
  const both = names => names?.flatMap(name => changed.has(name) ? [name, name + EARLIER] : [name]);
  const states = Object.fromEntries(Object.entries(table.states).map(([name, state]) => {
    const quieter = Object.entries(state.quieter_db || {}).flatMap(([stem, db]) => both([stem]).map(each => [each, db]));
    return [name, {...state, stems: both(state.stems), once: both(state.once), quieter_db: Object.fromEntries(quieter),
      steps: state.steps?.map(step => ({...step, stems: both(step.stems)}))}];
  }));
  const once = new Set(Object.values(table.states).flatMap(state => state.once || []));
  if (table.states.layers) for (const {stem} of set.stems.filter(({stem}) => !table.states.layers.stems.includes(stem))) {
    states['only-' + stem] = {label: 'One layer', stems: once.has(stem) ? [] : both([stem]), once: once.has(stem) ? both([stem]) : [],
      enter: 'now', fade_bars: 0, silence: ['amb.thunder.far']};
  }
  return {...table, states};
}
const pausedNow = () => {
  if (stage?.deck?.paused) say('This is paused: play on first.');
  return Boolean(stage?.deck?.paused);
};
function musicPanel(set) {
  const about = set.table.about[set.id] || set.id, first = set.stems[0], path = pathOf(set);
  const now = h('p', {className: 'now'}, 'Stopped'), coming = h('p', {className: 'soft', role: 'status'});
  const choices = h('div', {className: 'row'});
  let machine = null, wanted = null, old = false, ambience = set.table.ambience_on, drawn = null, alone = null;
  const playing = () => old && set.earlier || set, soloed = [];
  const beds = () => ambience && !alone ? 1 : 0;
  const levels = to => playing().stems.forEach(({stem, before}) => {
    const level = alone && alone !== stem ? 0 : loud(heard(stem).gain_db);
    to?.volume(stem, before && old ? 0 : level);
    if (before) to?.volume(stem + EARLIER, old ? level : 0);
  });
  const heard = stem => rating(set).stems?.[stem] || {gain_db: 0, verdict: ''};
  const saveStem = (stem, change, wait) => answer(path, {
    id: set.id, way: set.way, round: set.round, verdict: '', gain_db: 0, note: '', ...answers.docs[path],
    stems: {...rating(set).stems, [stem]: {...heard(stem), ...change}}
  }, wait);

  /** `layer` is the one that is heard alone. */
  function begin(name, layer = null) {
    const played = playing(), seconds = ({bars, bpm, files: [file]}) => bars && bpm ? bars * 240 / bpm : file.seconds;
    const stems = Object.fromEntries(played.stems.flatMap(stem => [[stem.stem, {file: stem.files[0], seconds: seconds(stem)}],
      ...(stem.before ? [[stem.stem + EARLIER, {file: stem.before.files[0], seconds: seconds({...stem, ...stem.before})}]] : [])]));
    const starting = new Engine.Machine({table: withEarlier(played, tableOf(played)), stems, ambience: world.ambience, bpm: played.stems[0]?.bpm, find});
    perform(starting.files(), loaded => {
      machine = starting;
      wanted = null;
      machine.start(loaded, name, {music: Engine.amp(gainOf(set)), beds: beds()});
      levels(machine);
      const deck = new Engine.Deck({music: machine, numbers: world.mechanics});
      show();
      return {
        deck,
        level: value => Engine.glide(machine.music, value),
        tick() {
          deck.tick();
          show();
          if (Engine.peak() >= 1) say(TOO_LOUD + 'turn this music down.', true);
        },
        stop: () => { machine = null; alone = null; Engine.silence(); show(); }
      };
    }, null, {what: shortName(set), over: () => { wanted = null; alone = null; show(); }});
    wanted = name;
    alone = layer;
    show();
  }
  /** One layer by itself: in the fight as it stands where that plays it, else from the start of all layers. */
  function solo(stem) {
    if (pausedNow()) return;
    const state = machine?.table.states[machine.status().name], next = alone === stem ? null : stem;
    if (!next && !machine) return;
    if (next && !state?.stems.includes(stem)) {
      begin(set.table.states.layers.stems.includes(stem) ? 'layers' : 'only-' + stem, stem);
      return;
    }
    alone = next;
    levels(machine);
    Engine.glide(machine.beds, beds());
    show();
  }
  function hearOld(on) {
    old = on;
    drawn = null;
    if (set.earlier && (machine || wanted)) begin(set.table.start);
    else if (machine) levels(machine);
    show();
  }
  function show() {
    const status = machine?.status(), state = status && machine.table.states[status.name];
    soloed.forEach(([stem, b]) => b.setAttribute('aria-pressed', alone === stem));
    now.textContent = state ? (alone ? 'Only the layer ' + alone + (old && playing().stems.some(({stem, before}) => stem === alone && before) ? ', the earlier round' : '') : state.label) + (stage?.deck?.paused ? ', paused' : '') : wanted ? 'Loading' : 'Stopped';
    coming.textContent = !status ? '' : status.pending ? 'Next: ' + machine.table.states[status.pending].label + ', in ' + status.lands.toFixed(1) + ' s'
      : state.count ? Math.ceil(status.left) + ' seconds until the fallen twin returns' : '';
    const key = status ? status.name + '|' + status.pending : 'stopped';
    if (key === drawn) return;
    drawn = key;
    if (set.table.free) {
      choices.replaceChildren(...Object.entries(playing().table.states).map(([name, {label}]) => {
        const choice = button(label, () => { if (pausedNow()) return; if (machine) { machine.choose(name); show(); } else begin(name); });
        choice.setAttribute('aria-pressed', Boolean(status) && (status.pending || status.name) === name);
        return choice;
      }));
    } else {
      choices.replaceChildren(...(!status || status.pending ? [] : [
        ...(state.choices || []).map(({label, go}) => button(label, () => { if (pausedNow()) return; machine.choose(go); show(); }, 'go')),
        ...(state.count ? [tick('Hold the count, as a Freeze or a Silence on the standing twin does', false, on => machine.holdCount(on))] : [])
      ]));
    }
  }
  show();

  const silentShots = [...Engine.shotIds(set.table), ...(first ? [] : world.ambience.loops)].filter(id => !takes.some(take => take.id === id));
  const element = h('article', {className: 'wide'},
    h('h3', {}, about),
    h('p', {className: 'soft'}, [set.id, first && 'round ' + set.round, first?.key, first?.bpm && first.bpm + ' beats a minute', set.others && madeBy(set.way), first && ['by', 'licence:'].map((word, i) => word + ' ' + [...new Set(set.stems.map(stem => i ? stem.licence : stem.author))].join('; ')).join(', ')].filter(Boolean).join(' · ')),
    set.changed && lastTime(set, set.round - 1),
    h('div', {className: 'row'}, button(set.table.states.layers ? 'Start the fight' : 'Start', () => begin(set.table.start), 'go'), button('Stop', silenceAll),
      tick('Rain and wind under it', ambience, on => { ambience = on; if (machine) Engine.glide(machine.beds, beds()); }),
      set.changed && tick('Play the earlier round', false, hearOld)),
    now, coming, choices,
    set.table.states.layers && [h('h4', {}, 'Hear one layer by itself'),
      h('div', {className: 'row'}, set.stems.map(({stem, before}) => {
        const b = button(stem + (before ? ' (changed)' : ''), () => solo(stem));
        soloed.push([stem, b]);
        return b;
      }), button('All four together', () => begin('layers'))),
      h('p', {className: 'soft'}, 'Press a layer to hear only that one, and again to bring the others back.'
        + (set.changed && !set.earlier ? ' The tick "Play the earlier round" swaps the changed layer while it plays, also when it is alone.' : ''))],
    set.table.free && first && h('p', {className: 'soft'}, 'A change lands on the next bar line and takes one bar to fade.'),
    silentShots.length > 0 && h('p', {className: 'soft'}, 'Not made yet, so silent here: ' + silentShots.join(', ') + '.'),
    set.stems.map(stem => {
      const mark = h('select', {id: 'stem-' + asId(set.id + '-' + set.way + '-' + stem.stem), 'aria-label': 'Remark on the layer ' + stem.stem},
        ['', 'too fast', 'change', 'drop'].map(value => h('option', {value}, value || 'no remark')));
      mark.addEventListener('change', () => saveStem(stem.stem, {verdict: mark.value}));
      const gain = slider(stem.stem, {min: OFF, max: 6, value: heard(stem.stem).gain_db, show: inDb, change: db => {
        saveStem(stem.stem, {gain_db: db}, 600);
        levels(machine);
      }});
      const known = () => {
        const {gain_db: db, verdict} = heard(stem.stem);
        gain.show(db);
        mark.value = verdict;
        levels(machine);
      };
      known();
      watch(path, known);
      return h('div', {className: 'stem'},
        h('p', {className: 'soft'}, [stem.say, stem.listen_for && 'Listen for: ' + stem.listen_for].filter(Boolean).join('. ')),
        answering(gain), answering(mark));
    }),
    stoodOut(set.stems.flatMap(stem => stem.flags.map(flag => stem.stem + ': ' + flag))),
    unmadeStems(set.id),
    rateBlock(set, first && (value => machine && Engine.glide(machine.music, value))));
  return {element, begin, set, state: () => machine?.status().name || wanted};
}
function unmadeStems(id) {
  const rows = unmade.filter(stem => stem.set === id).map(stem => h('li', {}, 'Layer ' + stem.stem + ', not made yet: ' + stem.say));
  return rows.length > 0 && h('ul', {className: 'unmade'}, rows);
}
/** The level's music as one panel with its directions side by side: a change while it plays goes on in the same state. */
function directions(options) {
  const place = h('div', {}), known = options.map(set => set.id);
  const absent = machines.filter(machine => machine.free).flatMap(machine => machine.sets.filter(id => !known.includes(id)).map(id => ({id, table: machine})));
  let panel = null, asked = null;
  const buttons = options.map(set => button(shortName(set), () => {
    const playing = panel.state();
    asked = playing && playing in (options.find(option => option.stems.length)?.table.states || {}) ? playing : asked;
    choose(set);
    if (playing) panel.begin(playing === 'health' && tableOf(set).states.health ? 'health' : asked in set.table.states ? asked : set.table.start);
  }));
  function choose(set) {
    panel = musicPanel(set);
    place.replaceChildren(panel.element);
    buttons.forEach((b, i) => b.setAttribute('aria-pressed', options[i] === set));
  }
  choose(options.find(set => set.changed) || options[0]);
  const starters = () => options.filter(set => tableOf(set).states.health).map(set => ({label: shortName(set), start: () => { choose(set); panel.begin('health'); }}));
  return {starters, elements: [h('h3', {}, 'Which direction for the level?'),
    h('div', {className: 'row'}, buttons, absent.map(set => { const b = button(shortName(set) + ', not made yet'); b.disabled = true; return b; })), place]};
}
/** Three ways the whole sound could follow the game, tried on whatever plays. `starters` start a set in its health state. */
function triesPanel(view, starters) {
  const {dulled, slowed, back} = world.mechanics, deck = () => stage?.deck, name = id => TRIES.find(idea => idea.id === 'mech.' + id);
  let value = 100, stays = true, form = 'dulled';
  const follow = () => {
    const music = deck()?.music;
    if (!music?.table.states.health || pausedNow()) return;
    music.followHealth(value, stays);
  };
  const layers = h('p', {className: 'soft'}), standing = h('p', {className: 'soft'});
  const health = slider('Boss health', {min: 0, max: 100, value, show: percent => percent + ' %', change: percent => { value = percent; follow(); }});
  const input = health.querySelector('input'), startButtons = starters.map(({label, start}) => button('Start ' + label, () => {
    value = 100;
    health.show(value);
    start();
  }));
  const leave = button('Back to the game\'s own layers', () => {
    if (!pausedNow()) deck().music.choose(deck().music.table.states.health.back_to);
  });
  const forms = h('select', {id: 'pause-form', 'aria-label': 'How a pause sounds', onchange: event => { form = event.target.value; }},
    h('option', {value: 'dulled'}, 'Dulled, as under water'), h('option', {value: 'slowed'}, 'Slowed, as a tape that stops'));
  const pause = button('Pause', () => {
    if (deck()?.paused) deck().resume();
    else deck()?.pause(form);
    refreshTries();
  }, 'go');
  const turn = button('Turn time back ' + back.seconds + ' s', () => { deck()?.turnBack(); refreshTries(); }, 'go');
  refreshTries = () => {
    const now = deck(), music = now?.music, able = Boolean(music?.table.states.health), driven = able && music.steps.at(-1).name === 'health';
    input.disabled = !able;
    leave.hidden = !driven;
    layers.textContent = driven ? 'Layers in: ' + music.table.states.health.stems.filter(stem => !stem.endsWith(EARLIER)).join(', ') + '.'
      : able ? 'Move the slider: the health then takes over the layers.' : 'This needs music with three layers or more that is playing.';
    pause.textContent = now?.paused ? 'Play on' : 'Pause';
    pause.disabled = !now || now.busy();
    forms.disabled = Boolean(now?.paused);
    turn.disabled = !now?.canTurnBack();
    standing.textContent = !now ? 'Start something first.' : turn.disabled && !now.paused ? 'Ready once ' + back.seconds + ' seconds have been heard.' : '';
  };
  refreshTries();
  return h('section', {id: view + '-tries'}, h('h2', {}, 'Mechanics to try'),
    h('p', {}, 'Three ideas for how the sound could follow the game, one of them in two forms. Start something ' + (starters.length ? 'above' : 'in this view') + ', then try them on it. The verdict is on the idea, not on the sounds.'),
    h('div', {className: 'tries'},
      h('article', {}, h('h3', {}, 'A boss\'s health drives the music'),
        h('p', {}, 'As the health falls, layers join, each over one bar. Move it down, then up again as if the boss healed, with the switch on and off.'),
        startButtons.length > 0 && h('div', {className: 'row'}, startButtons), health,
        tick('A layer that joined stays (off: layers follow the health both ways)', stays, on => { stays = on; if (deck()?.music.steps.at(-1).name === 'health') follow(); }),
        layers, leave, rateBlock(name('boss-health'), null, () => ({layers_stay: stays}))),
      h('article', {}, h('h3', {}, 'Pause calms the sound'),
        h('p', {}, 'Dulled: everything loses its brightness in a third of a second and gets quieter, and the effects stop. Slowed: everything sinks to a stop in ' + slowed.seconds + ' seconds, and climbs back as you play on.'),
        h('div', {className: 'row'}, forms, pause),
        h('h4', {}, 'The dulled pause'), rateBlock(name('pause-dulled')), h('h4', {}, 'The slowed pause'), rateBlock(name('pause-slowed'))),
      h('article', {}, h('h3', {}, 'Time turned back'),
        h('p', {}, 'The last ' + back.seconds + ' seconds you heard run backwards in ' + back.plays + ' seconds. Then all goes on from where it was ' + back.seconds + ' seconds before.'),
        h('div', {className: 'row'}, turn), standing, rateBlock(name('time-back')))));
}
/** The sketches in a fixed order that is not their composer's, whose own ranking shows once the owner has saved a choice. */
function tunesPanel() {
  const places = ['First', 'Second', 'Third'], shows = [], players = [], PAUSE = 1;
  const mark = i => players.forEach((b, at) => b.classList.toggle('on', at === i));
  const play = async (tune, i) => {
    clearStage();
    const played = await playOnce(tune.files[0], Engine.amp(gainOf(tune)), tuneName(i) + ' is playing.', tune, () => mark(-1));
    if (played) mark(i);
  };
  const playAll = () => perform(tunes.map(tune => tune.files[0]), loaded => {
    let when = Engine.now() + 0.05;
    const voices = tunes.map(tune => {
      const voice = Engine.voice(loaded.get(tune.files[0].src), {when, gain: Engine.amp(gainOf(tune))});
      when = voice.ends + PAUSE;
      return voice;
    });
    let heard = null;
    return {
      tick() {
        const at = voices.findLastIndex(voice => voice.starts <= Engine.now());
        if (Engine.now() > voices.at(-1).ends) silenceAll();
        else if (at >= 0 && at !== heard) {
          heard = at;
          mark(at);
          say(tuneName(at) + ' is playing.');
        }
      },
      stop() { voices.forEach(voice => voice.stop()); mark(-1); }
    };
  });
  const save = change => {
    answer(rankingPath(), {id: 'mus.twins.sketch', way: 'ranking', round: tuneRound(), favourites: ranking(), ...change});
    shows.forEach(show => show());
  };
  const rank = (id, at) => {
    const favourites = places.map((_, i) => ranking()[i] || ''), had = favourites[at] === id;
    save({favourites: favourites.map((other, i) => i === at ? (had ? '' : id) : other === id ? '' : other)});
  };
  const cards = tunes.map((tune, i) => {
    const marks = places.map((name, at) => button(name, () => rank(tune.id, at))), id = h('p', {className: 'soft'});
    shows.push(() => {
      marks.forEach((b, at) => b.setAttribute('aria-pressed', ranking()[at] === tune.id));
      id.textContent = 'round ' + tune.round + (choiceSaved() ? ' · ' + tune.id : '');
    });
    return h('article', {}, h('h3', {}, tuneName(i)), id,
      tune.listen_for && h('p', {}, 'Listen for: ' + tune.listen_for),
      stoodOut(tune.flags),
      answering(h('div', {className: 'row'}, 'Your choice:', marks)),
      rateBlock(tune, value => { if (single?.owner === tune) Engine.glide(single.level, value); }));
  });
  players.push(...tunes.map((tune, i) => button(tuneName(i), () => play(tune, i))));
  // What was chosen before the composer's order was seen is kept, whatever changes after.
  const settle = button('Save my choice', () => save({saved_choice: ranking()}), 'go'), verdict = h('p', {role: 'status'});
  shows.push(() => {
    settle.hidden = choiceSaved();
    settle.disabled = !ranking()[0];
    verdict.textContent = !choiceSaved() ? 'Name a first choice, then save it. The composer has an order too: it shows only after you save, so that it does not lead you.'
      : 'Your choice is saved.' + (composerOrder.length ? ' The composer, who cannot hear either, put them in this order: '
        + composerOrder.map(id => tuneName(tunes.findIndex(tune => tune.id === id))).join(', ') + '. The twins\' fight below is built on the first of these.' : '');
  });
  shows.forEach(show => show());
  watch(rankingPath(), () => shows.forEach(show => show()));
  return h('section', {id: 'music-tunes'}, h('h2', {}, 'Which tune for the twins?'),
    h('p', {}, 'Short sketches on plain instruments, in no order of merit: judge the tune, not the sound. Name your first choice, and a second and third if you have them. A verdict on each is welcome, not needed.'),
    h('div', {className: 'row'}, players), h('div', {className: 'row'}, button('Play all, one after another', playAll)),
    h('div', {className: 'cards'}, cards), answering(h('div', {className: 'row'}, settle)), verdict);
}
/** Music by people, to hold the game's own against. It is no candidate, so nothing here asks for a verdict. */
function referencesPanel() {
  return h('section', {id: 'music-reference'}, h('h2', {}, 'For reference: a boss piece by a human composer'),
    h('p', {}, 'Not made for this game and not a candidate for it, so there is nothing to rate. It shows what a finished piece of this kind is, to hold the game\'s own music against.'),
    references.map(piece => h('article', {className: 'wide'}, h('h3', {}, 'By ' + (piece.author || 'an author not named')),
      h('p', {className: 'soft'}, piece.id + ' · ' + piece.files[0].seconds.toFixed(0) + ' s'),
      piece.listen_for && h('p', {}, 'Listen for: ' + piece.listen_for), origin(piece, 'A piece by '), stoodOut(piece.flags),
      h('div', {className: 'row'}, loopButtons(piece.files, () => 1, 'it', piece)))));
}
function musicView() {
  const level = directions(sets.filter(set => set.table.free)), fights = sets.filter(set => !set.table.free).map(musicPanel);
  return [h('h2', {}, 'The music, as the game would switch it'),
  h('p', {}, 'All layers of a piece run together from its start; the game only turns them up and down.'),
  level.elements,
  tunes.length > 0 && tunesPanel(),
  sets.some(set => !set.table.free) && h('h2', {id: 'music-fight'}, 'The twins\' fight'),
  fights.map(panel => panel.element),
  references.length > 0 && referencesPanel(),
  triesPanel('music', [...level.starters(), ...fights.filter(({set}) => tableOf(set).states.health).map(({set, begin}) => ({label: shortName(set), start: () => begin('health')}))]),
  [...new Set(unmade.filter(stem => stem.set && !sets.some(set => set.id === stem.set)).map(stem => stem.set))].map(id =>
    h('section', {}, h('h3', {}, id + ', not made yet'), unmadeStems(id)))];
}

function waveView() {
  const mixPath = 'notes/scene-mix', mix = {all: 0, music: 0, ambience: 0, effects: 0, ...answers.docs[mixPath]?.mix};
  const levels = sets.filter(set => scene.music.sets.includes(set.id)).map(set => set.earlier || set)
    .sort((a, b) => scene.music.sets.indexOf(a.id) - scene.music.sets.indexOf(b.id));
  let chosen = levels[0], heard = null, limited = true, running = null, loading = false, over = 0;
  const now = h('p', {className: 'now'}, 'Stopped'), counts = h('p', {className: 'soft'});
  const needs = [...new Set([...world.ambience.loops, ...world.ambience.sometimes.map(rule => rule.id), ...scene.effects.flatMap(rule => [rule.id, ...(rule.then || []).map(next => next.id)])])];
  const made = id => takes.some(take => take.id === id), missing = needs.filter(id => !made(id));
  const saying = id => unmade.find(sound => sound.id === id)?.say || id;
  const stoodFor = scene.effects.filter(rule => rule.stand_in && !made(rule.id) && made(rule.stand_in));
  const unsettled = comparisons.filter(comparison => needs.includes(comparison.id) && !best(comparison));

  function begin() {
    const set = chosen;
    const stems = Object.fromEntries((set?.stems || []).map(stem => [stem.stem, {file: stem.files[0], seconds: stem.files[0].seconds}]));
    const state = set?.table.states[scene.music.state] || {stems: []};
    const machine = new Engine.Machine({table: set ? tableOf(set, {[scene.music.state]: state}) : {states: {[scene.music.state]: state}}, stems, ambience: world.ambience, bpm: set?.stems[0]?.bpm, find});
    const effects = new Engine.Effects({scene, limits: world.limits, find});
    perform([...machine.files(), ...effects.files()], loaded => {
      const all = Engine.bus(loud(mix.all)), music = Engine.bus(loud(mix.music), all), ambience = Engine.bus(loud(mix.ambience), all);
      effects.limited = limited;
      machine.start(loaded, scene.music.state, {music: set ? Engine.amp(gainOf(set)) : 1, to: music, bedsTo: ambience});
      set?.stems.forEach(stem => machine.volume(stem.stem, loud(rating(set).stems?.[stem.stem]?.gain_db || 0)));
      effects.start(loaded, {volume: loud(mix.effects), to: all});
      over = 0;
      heard = set && {id: set.id, way: set.way, round: set.round};
      loading = false;
      running = {all, music, ambience, effects: effects.out, script: effects};
      const deck = new Engine.Deck({music: machine, effects, numbers: world.mechanics});
      let second = 0;
      return {
        deck,
        tick() {
          deck.tick();
          if (Engine.peak() >= 1) over++;
          if (!deck.paused) second = Math.max(0, Math.floor(Engine.now() - effects.base));
          now.textContent = 'Second ' + second + ' of ' + scene.seconds + (deck.paused ? ', paused' : '');
          counts.textContent = effects.played + ' effects played, ' + effects.refused + ' held back by the limits.'
            + (over ? ' ' + TOO_LOUD + 'turn All down.' : '');
        },
        stop() { running = null; Engine.silence(); now.textContent = 'Stopped'; }
      };
    }, null, {what: scene.name, over: () => { loading = false; now.textContent = 'Stopped'; }});
    loading = true;
    now.textContent = 'Loading';
  }
  const names = {all: 'All', music: 'Music', ambience: 'Rain, wind, thunder', effects: 'Effects'};
  const mixer = Object.entries(names).map(([part, name]) => [part, slider(name, {min: OFF, max: 6, value: mix[part], show: inDb, change: db => {
    mix[part] = db;
    if (running) Engine.glide(running[part], loud(db));
    answer(mixPath, {mix: {...mix}}, 600);
  }})]);
  watch(mixPath, () => {
    Object.assign(mix, answers.docs[mixPath]?.mix);
    for (const [part, gain] of mixer) {
      gain.show(mix[part]);
      if (running) Engine.glide(running[part], loud(mix[part]));
    }
  });
  return [h('h2', {}, scene.name + ', with everything at once'),
    h('p', {}, 'Set your computer\'s volume once so that this is comfortable, and leave it there for the whole sitting. The wave lasts ' + scene.seconds + ' seconds and starts again with the same effects; only the far thunder comes at random.'),
    h('p', {className: 'soft'}, 'Every sound on this page plays ' + -Engine.HEADROOM_DB + ' dB under its file\'s level, all by the same amount, so that nothing distorts when everything sounds at once.'),
    levels.length > 1 && h('p', {}, 'You decided that a wave has no level music, so it starts without. The earlier choices are still here to hold against it. The verdict here is on the whole mix.'),
    h('article', {className: 'wide'},
      h('div', {className: 'row'}, button('Play the wave', begin, 'go'), button('Stop', silenceAll),
        levels.length > 1 && h('select', {id: 'wave-music', 'aria-label': 'Which music', onchange: event => { chosen = levels[event.target.value]; if (running || loading) begin(); }},
          levels.map((set, i) => h('option', {value: i}, 'Music: ' + shortName(set))))),
      now, counts,
      tick('Limits as in a game: at most ' + world.limits.voices + ' of one sound at once, ' + world.limits.gap_ms + ' thousandths of a second between two starts, softer the more of it plays', limited, on => {
        limited = on;
        if (running) running.script.limited = on;
      }),
      mixer.map(([, gain]) => answering(gain)),
      unsettled.length > 0 && h('p', {className: 'soft'}, unsettled.length + ' of its sounds are made in several ways. The wave plays one of them until you choose under Compare, then the one you chose.'),
      missing.length > 0 && h('details', {}, h('summary', {}, missing.length + ' sounds that a later round will add to this wave'),
        stoodFor.length > 0 && h('p', {}, 'Until then the sound of ' + [...new Set(stoodFor.map(rule => rule.stand_in))].join(', ') + ' plays in place of ' + stoodFor.map(rule => rule.id).join(', ') + '. The others are silent.'),
        h('ul', {className: 'unmade'}, missing.map(id => h('li', {}, id + ': ' + saying(id))))),
      lastTime(scene, scene.round - 1),
      rateBlock(scene, null, () => ({music: heard}))),
    triesPanel('wave', [])];
}

function comparePanel(comparison) {
  const letters = comparison.ways.map((_, i) => String.fromCharCode(65 + i)), matched = file => Engine.amp(file.match_db || 0);
  const last = comparison.ways.map(() => -1), names = h('div', {});
  const mark = i => players.forEach((b, at) => b.classList.toggle('on', at === i));
  const named = i => (comparison.say || comparison.id) + ', ' + letters[i] + ',';
  const play = async i => {
    const way = comparison.ways[i];
    if (way.kind === 'loop') {
      return perform(way.files, loaded => {
        const held = Engine.hold(way.files, loaded, {gain: matched(way.files.find(file => !file.part))});
        say(letters[i] + ' is looping.');
        mark(i);
        return {stop: () => { held.stop(); mark(-1); }};
      }, null, {what: named(i)});
    }
    clearStage();
    last[i] = Engine.pick(way.files.length, last[i]);
    const played = await playOnce(way.files[last[i]], matched(way.files[last[i]]), letters[i] + ' is playing.', way, () => mark(-1), named(i));
    if (played) mark(i);
  };
  const players = letters.map((letter, i) => button('Play ' + letter, () => play(i), 'go'));
  const turnedDown = way => {
    const by = way.files.filter(file => !file.part).map(file => -file.match_db), low = Math.min(...by).toFixed(1), high = Math.max(...by).toFixed(1);
    return high === '0.0' ? 'Not turned down here.' : 'Turned down here by ' + (low === high ? low : low === '0.0' ? 'up to ' + high : low + ' to ' + high) + ' dB, to match the quietest.';
  };
  const save = (change, wait) => answer(comparison.path, {
    id: comparison.id, ways: comparison.ways.map(({way, round}, i) => ({shown_as: letters[i], way, round})), best: '', note: '', ...answers.docs[comparison.path], ...change
  }, wait);
  const options = [...comparison.ways.map(({way}, i) => [letters[i] + ' is best', way]), ['No difference that matters', 'no difference'], ['None of them', 'none']];
  const buttons = options.map(([text, value]) => button(text, () => {
    const known = answers.docs[comparison.path] || {};
    save({best: value, blind_best: known.blind_best || known.best || value});
    show();
  }));
  const note = h('textarea', {id: 'note-' + asId(comparison.path), rows: 2, placeholder: 'Why, in your own words', 'aria-label': 'Note on this comparison'});
  note.addEventListener('input', () => save({note: note.value}, 900));
  function show() {
    const known = answers.docs[comparison.path] || {};
    buttons.forEach((b, i) => b.setAttribute('aria-pressed', known.best === options[i][1]));
    if (document.activeElement !== note) note.value = known.note || '';
    names.replaceChildren(...(known.best ? [h('p', {}, 'You have seen how each was made. Your blind choice stays on record: '
      + options.find(([, value]) => value === (known.blind_best || known.best))?.[0] + '.'), ...comparison.ways.map((way, i) => h('div', {}, h('p', {}, h('strong', {}, letters[i] + ' was ' + madeBy(way.way) + '. '), way.listen_for || ''), origin(way), h('p', {className: 'soft'}, turnedDown(way)))),
      comparison.ways.some(({way}) => way === known.best) && h('a', {href: '#sounds'}, 'Rate the one you chose under Sounds')].filter(Boolean) : []));
  }
  show();
  watch(comparison.path, show);
  return h('article', {}, h('h3', {}, comparison.say || comparison.id), h('p', {className: 'soft'}, comparison.id),
    h('div', {className: 'row'}, players),
    comparison.ways.some(way => way.files.length > 1) && h('p', {className: 'soft'}, 'Each has several variants: press again to hear another.'),
    answering(h('div', {className: 'rate'}, h('div', {className: 'row'}, buttons), note)), names);
}
const compareView = () => [h('h2', {}, 'The same sound, made in different ways'),
  h('p', {}, 'You do not see which is which: how each was made appears after you choose. They play at matched loudness, brought down to the quietest one, so that none wins by being louder: rain and wind by their loudness over the whole loop, a sound that is played once by its loudest 0.4 seconds. Under Sounds each keeps the level its maker gave it against the others.'),
  comparisons.length ? h('div', {className: 'cards'}, comparisons.map(comparePanel)) : h('p', {}, 'Nothing has been made in more than one way yet.')];

/*
 * How the level's music gives way to a fight. The settings in use and those the owner settled on are one document,
 * notes/calm-moments; a verdict on each way is a rating like those of the other try-outs.
 */
const CALM = 'notes/calm-moments';
const CALM_START = {way: 'quiet', leaves_s: 1, returns_s: 4, back_db: -18, measure: 'wave', calm_for_s: 3, anew: false, music_db: 0};
const calmSaved = () => answers.docs[CALM] || {};
const WAYS = {
  quiet: ['Goes quiet', 'It plays on, far in the background, and comes nearer again.'],
  slows: ['Slows down', 'It sinks to half its speed and an octave lower, far in the background, and climbs back.'],
  stops: ['Stops', 'It fades to nothing and starts again when it is calm.']
};
const MEASURES = {
  wave: ['The wave itself', 'It steps back as the wave is called, and returns once the wave is over.'],
  noise: ['The noise', 'It steps back at the first shot, blast or death, and may return in a lull.']
};
const inSeconds = seconds => seconds.toFixed(1) + ' s';
const inWords = ({way, leaves_s: leaves, returns_s: returns, back_db: back, measure, calm_for_s: wait, anew, music_db: level}) => [
  WAYS[way][0].toLowerCase() + (way === 'stops' ? anew ? ', then begins anew' : ', then goes on where it was' : ' at ' + inDb(back)),
  'leaves over ' + inSeconds(leaves), 'returns over ' + inSeconds(returns), 'follows ' + MEASURES[measure][0].toLowerCase(),
  'waits for ' + inSeconds(wait) + ' of calm', 'music at ' + inDb(level)].join('; ') + '.';
function calmView() {
  const told = world.scenes.find(({id}) => id === 'scene.calm-moments'), set = sets.find(({id}) => id === told.music.set);
  const stem = set?.stems.find(each => each.stem === told.music.stem);
  if (!stem) return [h('p', {}, 'The level\'s music for this is not made yet.')];
  let settings = {...CALM_START, ...calmSaved().settings}, calm = null;
  const now = h('p', {className: 'now'}, 'Stopped'), music = h('p', {className: 'soft'}), shows = [];
  const level = () => Engine.amp(gainOf(set)) * Engine.amp(settings.music_db);
  const show = () => shows.forEach(each => each());
  function use(changed) {
    settings = changed;
    calm?.change(settings);
    if (calm) Engine.glide(calm.level, level());
    show();
  }
  function change(part) {
    use({...settings, ...part});
    answer(CALM, {settings}, 600);
  }
  function begin(from) {
    const starting = new Engine.CalmMoments({scene: told, file: stem.files[0], bar: 240 / stem.bpm, ambience: world.ambience, limits: world.limits, find, settings});
    perform(starting.files(), loaded => {
      calm = starting;
      calm.change(settings);
      calm.start(loaded, {music: level(), from});
      return {
        tick() {
          calm.tick();
          const second = calm.second() % told.seconds, [start, end] = told.wave, [quiet, loud] = told.lull;
          now.textContent = (second < start ? 'Calm, you build' : second >= end ? 'Calm again' : second >= quiet && second < loud ? 'The wave, a lull' : 'The wave')
            + ', second ' + Math.floor(second) + ' of ' + told.seconds;
          music.textContent = 'The music ' + (calm.music.way ? 'has stepped back.' : 'is near.');
          if (Engine.peak() >= 1) say(TOO_LOUD + 'turn the music down.', true);
        },
        stop() { calm = null; Engine.silence(); now.textContent = 'Stopped'; music.textContent = ''; }
      };
    }, null, {what: told.name, over: () => { now.textContent = 'Stopped'; }});
    now.textContent = 'Loading';
  }
  const pick = (name, options) => {
    const about = h('p', {className: 'soft'}), buttons = Object.entries(options).map(([value, [text]]) => [value, button(text, () => change({[name]: value}))]);
    shows.push(() => {
      buttons.forEach(([value, b]) => b.setAttribute('aria-pressed', settings[name] === value));
      about.textContent = options[settings[name]][1];
    });
    return [answering(h('div', {className: 'row'}, buttons.map(([, b]) => b))), about];
  };
  const slide = (name, text, range) => {
    const made = slider(text, {...range, value: settings[name], change: value => change({[name]: value})});
    shows.push(() => made.show(settings[name]));
    return answering(made);
  };
  const back = slide('back_db', 'How far back', {min: -36, max: -6, show: inDb});
  const anew = answering(tick('It begins from its start each time (off: it goes on at the bar where it stopped)', settings.anew, on => change({anew: on})));
  const verdicts = Object.keys(WAYS).map(way => [way, h('div', {}, h('h4', {}, 'Your verdict on: ' + WAYS[way][0].toLowerCase()),
    rateBlock({id: 'mech.calm-' + way, way: 'tryout', round: 2}, null, () => ({settings: {...settings}})))]);
  const chosen = h('p', {role: 'status'});
  shows.push(() => {
    back.hidden = settings.way === 'stops';
    anew.hidden = !back.hidden;
    anew.querySelector('input').checked = settings.anew;
    verdicts.forEach(([way, block]) => { block.hidden = way !== settings.way; });
    const saved = calmSaved().chosen;
    chosen.textContent = saved ? 'You chose: ' + inWords(saved) : 'Nothing chosen yet. In use now: ' + inWords(settings);
  });
  const slides = [slide('leaves_s', 'Leaves over', {min: 0.2, max: 8, step: 0.2, show: inSeconds}), slide('returns_s', 'Returns over', {min: 0.2, max: 12, step: 0.2, show: inSeconds})];
  const wait = slide('calm_for_s', 'Waits for calm', {min: 0, max: 10, step: 0.5, show: inSeconds});
  const near = slide('music_db', 'The music', {min: -18, max: 6, show: inDb});
  const measures = pick('measure', MEASURES), ways = pick('way', WAYS);
  watch(CALM, () => use({...CALM_START, ...calmSaved().settings}));
  show();
  return [h('h2', {}, 'The level\'s music in calm moments'),
    h('p', {}, 'You wanted music that steps back as soon as towers and units make noise, and returns when it is calm. This plays by itself: a pause in which you build, a wave with a lull in its middle, and a pause again, ' + told.seconds + ' seconds in all, then from the start. Change anything while it plays.'),
    h('article', {className: 'wide'},
      h('div', {className: 'row'}, button('Play from the start', () => begin(0), 'go'), button('Play from just before the wave', () => begin(told.before_wave)), button('Stop', silenceAll)),
      now, music,
      h('h4', {}, 'How does the music step back?'), ways, slides, back, anew,
      h('h4', {}, 'What makes it step back?'), measures, wait,
      h('h4', {}, 'How loud is it when it is near?'), near,
      h('h4', {}, 'Your choice'), h('p', {className: 'soft'}, 'When one setting is right, save it. You can save another later; the last one counts.'),
      answering(h('div', {className: 'row'}, button('This is how it should be', () => {
        answer(CALM, {settings, chosen: {...settings}});
        show();
      }, 'go'))), chosen,
      verdicts.map(([, block]) => block))];
}

const VIEWS = {calm: calmView, wave: waveView, music: musicView, sounds: soundsView, compare: compareView};
function firstView() {
  return (sittings().flat().find(part => !part.done()) || {link: 'wave'}).link.split('-')[0];
}
let opened = null;
function render() {
  const hash = location.hash.slice(1), name = hash.split('-')[0], view = VIEWS[name] ? name : opened || firstView();
  opened = view;
  silenceAll();
  refreshTries = null;
  answers.watchers.clear();
  $('view').replaceChildren(...VIEWS[view]().flat(9).filter(Boolean));
  document.querySelectorAll('nav a').forEach(link => link.setAttribute('aria-current', link.hash === '#' + view ? 'page' : 'false'));
  showPlan();
}
function route(event) {
  render();
  const section = document.getElementById(location.hash.slice(1));
  if (section || event) (section || document.querySelector('main')).scrollIntoView();
}

async function boot(kept) {
  if (canKeep) {
    const own = readKept();
    written = localStorage.getItem(STORED);
    takeOver(own);
    answers.aside = own.aside;
  }
  if (kept?.answers) {
    takeOver(kept.answers);
    Object.assign(answers.aside, kept.answers.aside);
  }
  if (kept?.filter) filter = kept.filter;
  showGeneral();
  if (kept?.ears) $('ears').value = kept.ears;
  [$('general'), $('ears')].forEach(answering);
  $('general').addEventListener('input', () => answer('notes/general', {note: $('general').value}, 900));
  $('ears').addEventListener('change', () => answer('notes/general', {note: $('general').value}));
  $('stop').addEventListener('click', silenceAll);
  $('copy').addEventListener('click', async () => {
    const text = '[\n' + Object.entries(answers.docs).map(([path, doc]) => JSON.stringify({path, ...doc})).concat(
      Object.entries(answers.aside).map(([path, doc]) => JSON.stringify({path, set_aside: true, ...doc}))).join(',\n') + '\n]';
    $('copied').value = text;
    $('copied').hidden = false;
    try {
      await navigator.clipboard.writeText(text);
      say('');
      $('copy').textContent = 'Copied';
    } catch {
      $('copied').select();
      $('copy').textContent = 'Copy the marked text yourself';
    }
  });
  try {
    const read = async path => {
      const reply = await fetch(path);
      if (!reply.ok) throw new Error(path + ' did not load (' + reply.status + ')');
      return reply.json();
    };
    const [records, waiting, films, music, scenes] = await Promise.all(
      ['data/catalogue.json', 'data/unmade.json', 'data/fights.json', 'data/music.json', 'data/scenes.json'].map(read));
    if (!records.length) throw new Error('no sound has been delivered');
    machines = music;
    unmade = waiting;
    fights = films;
    world = scenes;
    arrange(records);
    $('fixture').hidden = !records.some(record => record.package === 'fixture');
  } catch (fault) {
    $('view').replaceChildren(h('p', {className: 'bad'}, 'The catalogue did not load: ' + fault.message));
    return;
  }
  addEventListener('hashchange', route);
  route();
  connect();
}
const hot = window.claude?.hot;
hot?.snapshot(() => ({
  answers: {docs: answers.docs, unsent: [...answers.unsent], unread: [...answers.unread], aside: answers.aside}, filter, ears: $('ears').value
}));
if (hot?.ready) hot.ready(boot); else boot(hot?.data);
}
