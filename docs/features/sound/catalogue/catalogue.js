'use strict';
{
const STORED = 'jtd-sound-catalogue';
const VERDICTS = ['keep', 'change', 'drop'];
const HEARD = {m: 'many times a second', f: 'every few seconds', n: 'now and then', r: 'rare'};
const GROUPS = {
  boss: 'The boss fight', tower: 'Towers', spell: 'Spells', enemy: 'Enemies', signal: 'Signals', ambience: 'Rain, wind and thunder',
  ui: 'Buttons and building', interface: 'Buttons and building', music: 'Music in one piece'
};
const MINUTES = {scene: 2, set: 3, tunes: 3, idea: 1, comparison: 0.7, sound: 0.4};
const TRIES = ['boss-health', 'pause', 'time-back'].map(name => ({id: 'mech.' + name, way: 'tryout', round: 1}));
const SHORT = 2, OFF = -30;

const $ = id => document.getElementById(id);
function h(tag, props, ...children) {
  const element = document.createElement(tag);
  for (const [name, value] of Object.entries(props || {})) {
    if (name.startsWith('on')) element.addEventListener(name.slice(2), value);
    else if (name in element && name !== 'list') element[name] = value;
    else element.setAttribute(name, value);
  }
  element.append(...children.flat().filter(child => child !== null && child !== undefined && child !== false));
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

/* What was answered: one document per path, written to this browser at once and to the artifact's store as it allows. */
const answers = {docs: {}, unsent: new Set(), db: null, ready: new Set(), writing: new Set(), timers: {}, watchers: new Map()};
const COLLECTIONS = ['ratings', 'comparisons', 'notes'];
function remember() {
  try { localStorage.setItem(STORED, JSON.stringify({docs: answers.docs, unsent: [...answers.unsent]})); } catch { /* the store still has them */ }
}
function recall(kept) {
  try {
    const own = JSON.parse(localStorage.getItem(STORED)) || {docs: {}, unsent: []};
    Object.assign(answers.docs, own.docs);
    own.unsent.forEach(path => answers.unsent.add(path));
  } catch { /* a first visit, or a browser that keeps nothing */ }
  for (const path of kept?.unsent || []) {
    answers.docs[path] = kept.docs[path];
    answers.unsent.add(path);
  }
}
function answer(path, change, wait = 0) {
  answers.docs[path] = {...answers.docs[path], ...change, listening_on: $('ears').value, saved_at: new Date().toISOString()};
  answers.unsent.add(path);
  remember();
  showLeft();
  clearTimeout(answers.timers[path]);
  answers.timers[path] = setTimeout(() => send(path), wait);
  showSaving();
}
async function send(path) {
  if (!answers.ready.has(path.split('/')[0]) || answers.writing.has(path) || !answers.unsent.has(path)) return;
  answers.writing.add(path);
  const sent = answers.docs[path];
  try {
    const write = () => answers.db.doc(path).set(sent);
    await write().catch(async fault => {
      if (fault.code !== 'unavailable') throw fault;
      await new Promise(done => setTimeout(done, 800 + Math.random() * 800));
      await write();
    });
    if (answers.docs[path] === sent) answers.unsent.delete(path);
    if (answers.fault) [...answers.unsent].forEach(other => setTimeout(() => send(other)));
    answers.fault = null;
  } catch (fault) {
    answers.fault = fault.message || fault.code;
  }
  answers.writing.delete(path);
  remember();
  showSaving();
  if (!answers.fault && answers.unsent.has(path)) send(path);
}
function showSaving() {
  const waiting = answers.unsent.size, line = $('saving');
  line.className = answers.fault || answers.db === false ? 'bad' : '';
  if (answers.fault) line.textContent = waiting + ' answers are not saved (' + answers.fault + '). They stay in this browser: copy them as text and paste them to Claude.';
  else if (answers.db === false) line.textContent = 'This view cannot save. Your answers stay in this browser: copy them as text and paste them to Claude.';
  else if (!answers.db || !answers.ready.size) line.textContent = 'Looking for the place where answers are kept. Until then they stay in this browser.';
  else line.textContent = waiting ? 'Saving.' : 'All answers are saved. Claude can read them.';
}
function showGeneral() {
  if (document.activeElement !== $('general')) $('general').value = answers.docs['notes/general']?.note || '';
}
async function connect() {
  answers.db = await window.claude?.use?.('db').catch(() => null) || false;
  showSaving();
  if (!answers.db) return;
  for (const collection of COLLECTIONS) {
    answers.db.collection(collection).onSnapshot(snapshot => {
      let news = false;
      for (const found of snapshot.docs) {
        const path = collection + '/' + found.id, theirs = found.data(), mine = answers.docs[path];
        if (mine && mine.saved_at >= theirs.saved_at) continue;
        answers.docs[path] = theirs;
        answers.unsent.delete(path);
        answers.watchers.get(path)?.();
        news = true;
      }
      if (news) {
        remember();
        showGeneral();
        showLeft();
        if (!stage && !$('view').contains(document.activeElement)) render();
      }
      if (snapshot.metadata.fromCache) return;
      answers.ready.add(collection);
      [...answers.unsent].filter(path => path.startsWith(collection + '/')).forEach(send);
      showSaving();
    }, fault => { answers.fault = fault.message || fault.code; showSaving(); });
  }
}

/* The catalogue: takes (one sound made one way), music sets, and comparisons of takes that share an id. */
let takes = [], tunes = [], unmade = [], sets = [], comparisons = [], machines = [], world = null, scene = null;
const pathOf = subject => 'ratings/' + asId([subject.id, subject.way, 'r' + subject.round].join('_'));
const rating = subject => answers.docs[pathOf(subject)] || {};
const gainOf = subject => rating(subject).gain_db || 0;
const group = (list, key) => {
  const groups = new Map();
  for (const item of list) groups.set(key(item), [...(groups.get(key(item)) || []), item]);
  return groups;
};
function shuffled(ways) {
  const hash = text => [...text].reduce((sum, letter) => Math.imul(sum ^ letter.charCodeAt(0), 16777619), 2166136261) >>> 0;
  return ways.toSorted((a, b) => hash(a.id + a.way + a.round) - hash(b.id + b.way + b.round));
}
function arrange(records) {
  const stems = records.filter(record => record.stem);
  tunes = records.filter(record => record.category === 'sketch')
    .sort((a, b) => a.id.localeCompare(b.id, 'en', {numeric: true}));
  takes = records.filter(record => !record.stem && !tunes.includes(record));
  sets = [...group(stems, stem => stem.set + '|' + stem.way).values()].map(list => ({
    id: list[0].set, way: list[0].way, stems: list, round: Math.max(...list.map(stem => stem.round)),
    changed: list.some(stem => stem.before)
  }));
  sets.push(...machines.filter(machine => machine.without_stems).map(({sets: [id]}) => ({id, way: 'none', stems: [], round: 1})));
  sets.forEach(set => {
    set.table = machines.find(machine => machine.sets.includes(set.id)) || {
      start: 'all', free: true, about: {}, short: {}, states: {all: {label: 'All layers', stems: set.stems.map(stem => stem.stem)}}
    };
    set.others = sets.filter(other => other.id === set.id).length > 1;
  });
  comparisons = [...group(takes, take => take.id).values()].filter(ways => ways.length > 1).map(ways => {
    const hidden = shuffled(ways);
    return {id: ways[0].id, say: ways[0].say, ways: hidden, path: 'comparisons/' + asId([ways[0].id, ...hidden.map(way => way.way + '-r' + way.round).sort()].join('_'))};
  });
  comparisons.forEach(comparison => comparison.ways.forEach(take => { take.comparison = comparison; }));
  scene = {...world.scenes[0], way: 'scene', round: Math.max(...records.map(record => record.round))};
}
const best = comparison => answers.docs[comparison.path]?.best;
/** Of a sound made in several ways only the one the owner prefers still needs a rating. */
const toRate = take => !take.comparison || best(take.comparison) === take.way;
const rated = subject => Boolean(rating(subject).verdict);
function find(id) {
  const ways = takes.filter(take => take.id === id);
  const take = ways.find(way => way.comparison && best(way.comparison) === way.way) || ways[0];
  return take ? {files: take.files, gain: Engine.amp(gainOf(take))} : null;
}
const groupName = category => GROUPS[category] || category;
function takeGroups() {
  const order = Object.values(GROUPS), groups = group(takes, take => groupName(take.category));
  return [...groups].sort(([a], [b]) => (order.indexOf(a) + 99) % 99 - (order.indexOf(b) + 99) % 99);
}
const tuneRound = () => Math.max(...tunes.map(tune => tune.round));
const rankingPath = () => 'ratings/' + asId('mus.twins.sketch_ranking_r' + tuneRound());
const ranking = () => answers.docs[rankingPath()]?.favourites || [];
const tunesJudged = () => Boolean(ranking()[0]) || tunes.every(rated);
const anchor = name => 'sounds-' + name.toLowerCase().replace(/[^a-z]+/g, '-');

function showLeft() {
  const first = sets.filter(set => set.table.free), later = sets.filter(set => !set.table.free);
  const parts = [
    ['Busy wave', 'wave', [scene], MINUTES.scene, rated], ['The level\'s music', 'music', first, MINUTES.set, rated],
    ['The boss\'s music', 'music', later, MINUTES.set, rated],
    ['A tune for the twins', 'music-tunes', tunes.length ? [tunes] : [], MINUTES.tunes, tunesJudged],
    ['Mechanics to try', 'music-tries', TRIES, MINUTES.idea, rated], ['Made in several ways', 'compare', comparisons, MINUTES.comparison, best],
    ...takeGroups().map(([name, list]) => [name, anchor(name), list.filter(toRate), MINUTES.sound, rated])
  ].filter(([, , list]) => list.length);
  let minutes = 0, count = 0;
  const bars = parts.map(([name, link, list, each, done]) => {
    const left = list.filter(item => !done(item)).length;
    minutes += left * each;
    count += left;
    return h('a', {href: '#' + link}, h('span', {}, name + ': ' + (left ? left + ' left' : 'done')),
      h('i', {}, h('b', {style: 'width:' + 100 * (list.length - left) / list.length + '%'})));
  });
  const sittings = Math.ceil(minutes / 15);
  $('left').replaceChildren(h('p', {}, !count ? 'Everything is rated. Thank you.' : count + ' left to rate, about ' + Math.ceil(minutes) + ' minutes'
    + (sittings > 1 ? ', in ' + sittings + ' sittings.' : '.') + (rated(scene) ? '' : ' Begin with the busy wave and the level\'s music.')), ...bars);
}

/* One long thing plays at a time (a loop, a row of eight, a set, the wave); a single sound plays over it. */
let stage = null, single = null, turn = 0;
function clearStage() {
  turn++;
  stage?.stop();
  stage = null;
}
async function perform(files, begin, owner) {
  clearStage();
  const mine = turn;
  try {
    await Engine.open(takes[0]?.files[0].rate || sets[0]?.stems[0].files[0].rate || 44100);
    say('Loading.');
    const loaded = await Engine.loadAll(files, (done, all) => { if (all > 3 && mine === turn) say('Loading, ' + done + ' of ' + all + ' files.'); });
    if (mine !== turn) return;
    say('');
    stage = {owner, ...begin(loaded)};
  } catch (fault) {
    if (mine === turn) say('That did not play: ' + fault.message, true);
  }
}
async function playOnce(file, gain, note = '', owner = null) {
  try {
    await Engine.open(file.rate);
    const buffer = await Engine.load(file);
    single?.stop();
    single = Object.assign(Engine.voice(buffer, {gain}), {owner});
    say(note);
    return single;
  } catch (fault) {
    say('That did not play: ' + fault.message, true);
  }
}
let refreshTries = null;
setInterval(() => {
  stage?.tick?.();
  refreshTries?.();
}, 100);
function silenceAll() {
  clearStage();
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
    save({gain_db: db}, 600);
    gainChanged(Engine.amp(db));
  }});
  const note = h('textarea', {id: 'note-' + field, rows: 2, placeholder: 'What to change, in your own words', 'aria-label': 'Note on ' + subject.id});
  note.addEventListener('input', () => save({note: note.value}, 900));
  const withMusic = h('p', {className: 'soft'});
  function show() {
    const known = rating(subject);
    withMusic.textContent = known.verdict && known.music ? 'Judged with the music: ' + shortName(sets.find(set => set.id === known.music.id) || known.music) : '';
    buttons.forEach((b, i) => b.setAttribute('aria-pressed', known.verdict === VERDICTS[i]));
    if (gain) gain.show(known.gain_db || 0);
    if (document.activeElement !== note) note.value = known.note || '';
  }
  show();
  answers.watchers.set(path, show);
  return h('div', {className: 'rate'}, gain, h('div', {className: 'row'}, buttons), withMusic, note);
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
      take.comparison && 'made by: ' + take.way].filter(Boolean).join(' · ')),
    take.listen_for && h('p', {}, 'Listen for: ' + take.listen_for),
    take.second_way_coming && h('p', {className: 'soft'}, 'A second way of making this is coming, to compare with this one.'),
    take.flags.map(flag => h('p', {className: 'soft'}, 'A measurement stood out: ' + flag)),
    take.before && [lastTime(take, take.before.round), h('p', {className: 'soft'}, 'Before, round ' + take.before.round + ':'),
      ...(loops ? play(take.before.files, 'the old one') : [h('div', {className: 'row'}, take.before.files.map((file, i) => button('Old ' + (i + 1), () => playOnce(file, gain(), '', take))))]),
      h('p', {className: 'soft'}, 'Now, round ' + take.round + ':')],
    play(take.files, take.before ? 'the new one' : 'it'),
    rateBlock(take, level));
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
  const waiting = group(unmade.filter(sound => sound.id), sound => groupName(sound.category));
  const made = takeGroups(), all = [...made, ...[...waiting.keys()].filter(name => !made.some(([known]) => known === name)).map(name => [name, []])];
  let count = 0;
  const groups = all.map(([name, list]) => {
    const blind = [...new Set(list.map(take => take.comparison))].filter(comparison => comparison && !best(comparison)
      && (filter !== 'changed' || comparison.ways.some(tests.changed)));
    const cards = list.filter(take => !blind.includes(take.comparison) && tests[filter](take)).map(soundCard);
    cards.push(...blind.map(comparison => h('article', {}, h('h3', {}, comparison.say || comparison.id),
      h('p', {}, 'Made in ' + comparison.ways.length + ' ways. '), h('a', {href: '#compare'}, 'Hear them side by side first'))));
    count += cards.length;
    const rows = filter === 'changed' ? [] : (waiting.get(name) || []).map(sound => h('li', {},
      sound.id + ', not made yet, round ' + parseInt(sound.first_round) + ': ' + sound.say));
    return cards.length + rows.length ? h('section', {id: anchor(name)}, h('h2', {}, name),
      cards.length > 0 && h('div', {className: 'cards'}, cards), rows.length > 0 && h('ul', {className: 'unmade'}, rows)) : null;
  });
  return [h('div', {className: 'row'}, pickers), !count && h('p', {}, 'Nothing here is left to rate. Choose All to hear everything again.'), ...groups];
}

const shortName = set => (set.table?.short?.[set.id] || set.id) + (set.others ? ', ' + set.way : '');
/** The set's table with one more state, in which a boss's health brings the layers in, if the set has layers enough. */
function tableOf(set, states = set.table.states) {
  const health = set.table.health, has = name => set.stems.some(stem => stem.stem === name);
  const enough = health && health.steps.flatMap(step => step.stems).filter(has).length >= 3;
  return {...set.table, states: enough
    ? {...states, health: {label: 'The boss\'s health drives the music', ...health, stems: health.steps[0].stems}} : states};
}
const pausedNow = () => {
  if (stage?.deck?.paused) say('This is paused: play on first.');
  return Boolean(stage?.deck?.paused);
};
function musicPanel(set) {
  const about = set.table.about[set.id] || set.id, first = set.stems[0], path = pathOf(set);
  const now = h('p', {className: 'now'}, 'Stopped'), coming = h('p', {className: 'soft', role: 'status'});
  const choices = h('div', {className: 'row'});
  let machine = null, old = false, ambience = set.table.ambience_on, drawn = null;
  const heard = stem => rating(set).stems?.[stem] || {gain_db: 0, verdict: ''};
  const saveStem = (stem, change, wait) => answer(path, {
    id: set.id, way: set.way, round: set.round, verdict: '', gain_db: 0, note: '', ...answers.docs[path],
    stems: {...rating(set).stems, [stem]: {...heard(stem), ...change}}
  }, wait);

  function begin(name) {
    const stems = Object.fromEntries(set.stems.map(stem => {
      const file = (old && stem.before || stem).files[0];
      return [stem.stem, {file, seconds: stem.bars && stem.bpm ? stem.bars * 240 / stem.bpm : file.seconds}];
    }));
    const starting = new Engine.Machine({table: tableOf(set), stems, ambience: world.ambience, bpm: first?.bpm, find});
    perform(starting.files(), loaded => {
      machine = starting;
      machine.start(loaded, name, {music: Engine.amp(gainOf(set)), beds: ambience ? 1 : 0});
      set.stems.forEach(stem => machine.volume(stem.stem, loud(heard(stem.stem).gain_db)));
      const deck = new Engine.Deck({music: machine, numbers: world.mechanics});
      return {
        deck,
        level: value => Engine.glide(machine.music, value),
        tick: () => { deck.tick(); show(); },
        stop: () => { machine = null; Engine.silence(); show(); }
      };
    });
  }
  function show() {
    const status = machine?.status(), state = status && machine.table.states[status.name];
    now.textContent = state ? state.label + (stage?.deck?.paused ? ', paused' : '') : 'Stopped';
    coming.textContent = !status ? '' : status.pending ? 'Next: ' + machine.table.states[status.pending].label + ', in ' + status.lands.toFixed(1) + ' s'
      : state.count ? Math.ceil(status.left) + ' seconds until the fallen twin returns' : '';
    const key = status ? status.name + '|' + status.pending : 'stopped';
    if (key === drawn) return;
    drawn = key;
    if (set.table.free) {
      choices.replaceChildren(...Object.entries(set.table.states).map(([name, {label}]) => {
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
    h('p', {className: 'soft'}, [set.id, first && 'round ' + set.round, first?.key, first?.bpm && first.bpm + ' beats a minute', set.others && 'made by: ' + set.way].filter(Boolean).join(' · ')),
    set.changed && lastTime(set, set.round - 1),
    h('div', {className: 'row'}, button('Start', () => begin(set.table.start), 'go'), button('Stop', silenceAll),
      tick('Rain and wind under it', ambience, on => { ambience = on; if (machine) Engine.glide(machine.beds, on ? 1 : 0); }),
      set.changed && tick('Play the earlier round', false, on => { old = on; if (machine) begin(set.table.start); })),
    now, coming, choices,
    set.table.free && first && h('p', {className: 'soft'}, 'A change lands on the next bar line and takes one bar to fade.'),
    silentShots.length > 0 && h('p', {className: 'soft'}, 'Not made yet, so silent here: ' + silentShots.join(', ') + '.'),
    set.stems.map(stem => {
      const mark = h('select', {id: 'stem-' + asId(set.id + '-' + set.way + '-' + stem.stem), 'aria-label': 'Remark on the layer ' + stem.stem},
        ['', 'change', 'drop'].map(value => h('option', {value}, value || 'no remark')));
      mark.value = heard(stem.stem).verdict;
      mark.addEventListener('change', () => saveStem(stem.stem, {verdict: mark.value}));
      return h('div', {className: 'stem'},
        h('p', {className: 'soft'}, [stem.say, stem.listen_for && 'Listen for: ' + stem.listen_for, ...stem.flags.map(flag => 'A measurement stood out: ' + flag)].filter(Boolean).join('. ')),
        slider(stem.stem, {min: OFF, max: 6, value: heard(stem.stem).gain_db, show: inDb, change: db => {
          machine?.volume(stem.stem, loud(db));
          saveStem(stem.stem, {gain_db: db}, 600);
        }}), mark);
    }),
    unmadeStems(set.id),
    rateBlock(set, first && (value => machine && Engine.glide(machine.music, value))));
  return {element, begin, set, state: () => machine?.status().name};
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
  choose(options[0]);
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
    layers.textContent = driven ? 'Layers in: ' + music.table.states.health.stems.join(', ') + '.'
      : able ? 'Move the slider: the health then takes over the layers.' : 'This needs music with three layers or more that is playing.';
    pause.textContent = now?.paused ? 'Play on' : 'Pause';
    pause.disabled = !now || now.busy();
    forms.disabled = Boolean(now?.paused);
    turn.disabled = !now?.canTurnBack();
    standing.textContent = !now ? 'Start something first.' : turn.disabled && !now.paused ? 'Ready once ' + back.seconds + ' seconds have been heard.' : '';
  };
  refreshTries();
  return h('section', {id: view + '-tries'}, h('h2', {}, 'Mechanics to try'),
    h('p', {}, 'Three ideas for how the sound could follow the game. Start something ' + (starters.length ? 'above' : 'in this view') + ', then try them on it. The verdict is on the idea, not on the sounds.'),
    h('div', {className: 'tries'},
      h('article', {}, h('h3', {}, 'A boss\'s health drives the music'),
        h('p', {}, 'As the health falls, layers join, each over one bar. Move it down, then up again as if the boss healed, with the switch on and off.'),
        startButtons.length > 0 && h('div', {className: 'row'}, startButtons), health,
        tick('A layer that joined stays (off: layers follow the health both ways)', stays, on => { stays = on; if (deck()?.music.steps.at(-1).name === 'health') follow(); }),
        layers, leave, rateBlock(name('boss-health'), null, () => ({layers_stay: stays}))),
      h('article', {}, h('h3', {}, 'Pause calms the sound'),
        h('p', {}, 'Dulled: everything loses its brightness in a third of a second and gets quieter, and the effects stop. Slowed: everything sinks to a stop in ' + slowed.seconds + ' seconds, and climbs back as you play on.'),
        h('div', {className: 'row'}, forms, pause), rateBlock(name('pause'), null, () => ({form}))),
      h('article', {}, h('h3', {}, 'Time turned back'),
        h('p', {}, 'The last ' + back.seconds + ' seconds you heard run backwards in ' + back.plays + ' seconds. Then all goes on from where it was ' + back.seconds + ' seconds before.'),
        h('div', {className: 'row'}, turn), standing, rateBlock(name('time-back')))));
}
function tunesPanel() {
  const places = ['First', 'Second', 'Third'], shows = [], players = [];
  const play = async (tune, i) => {
    clearStage();
    const played = await playOnce(tune.files[0], Engine.amp(gainOf(tune)), 'Tune ' + (i + 1) + ' is playing.', tune);
    if (played) players.forEach((b, at) => b.classList.toggle('on', at === i));
  };
  const rank = (id, at) => {
    const favourites = places.map((_, i) => ranking()[i] || '');
    const had = favourites[at] === id;
    answer(rankingPath(), {id: 'mus.twins.sketch', way: 'ranking', round: tuneRound(),
      favourites: favourites.map((other, i) => i === at ? (had ? '' : id) : other === id ? '' : other)});
    shows.forEach(show => show());
  };
  const cards = tunes.map((tune, i) => {
    const marks = places.map((name, at) => button(name, () => rank(tune.id, at)));
    shows.push(() => marks.forEach((mark, at) => mark.setAttribute('aria-pressed', ranking()[at] === tune.id)));
    return h('article', {}, h('h3', {}, 'Tune ' + (i + 1)), h('p', {className: 'soft'}, tune.id + ' · round ' + tune.round),
      tune.listen_for && h('p', {}, 'Listen for: ' + tune.listen_for),
      tune.flags.map(flag => h('p', {className: 'soft'}, 'A measurement stood out: ' + flag)),
      h('div', {className: 'row'}, 'Your choice:', marks),
      rateBlock(tune, value => { if (single?.owner === tune) Engine.glide(single.level, value); }));
  });
  players.push(...tunes.map((tune, i) => button('Tune ' + (i + 1), () => play(tune, i))));
  shows.forEach(show => show());
  answers.watchers.set(rankingPath(), () => shows.forEach(show => show()));
  return h('section', {id: 'music-tunes'}, h('h2', {}, 'Which tune for the twins?'),
    h('p', {}, 'Short sketches on plain instruments: judge the tune, not the sound. Name your first choice, and a second and third if you have them. A verdict on each is welcome, not needed.'),
    h('div', {className: 'row'}, players), h('div', {className: 'cards'}, cards));
}
function musicView() {
  const level = directions(sets.filter(set => set.table.free)), fights = sets.filter(set => !set.table.free).map(musicPanel);
  return [h('h2', {}, 'The music, as the game would switch it'),
  h('p', {}, 'All layers of a piece run together from its start; the game only turns them up and down.'),
  level.elements,
  tunes.length > 0 && tunesPanel(),
  sets.some(set => !set.table.free) && h('h2', {}, 'The twins\' fight'),
  fights.map(panel => panel.element),
  triesPanel('music', [...level.starters(), ...fights.filter(({set}) => tableOf(set).states.health).map(({set, begin}) => ({label: shortName(set), start: () => begin('health')}))]),
  [...new Set(unmade.filter(stem => stem.set && !sets.some(set => set.id === stem.set)).map(stem => stem.set))].map(id =>
    h('section', {}, h('h3', {}, id + ', not made yet'), unmadeStems(id)))];
}

function waveView() {
  const mixPath = 'notes/scene-mix', mix = {all: 0, music: 0, ambience: 0, effects: 0, ...answers.docs[mixPath]?.mix};
  const levels = sets.filter(set => scene.music.sets.includes(set.id));
  let chosen = levels[0], heard = null, limited = true, running = null, over = 0;
  const now = h('p', {className: 'now'}, 'Stopped'), counts = h('p', {className: 'soft'});
  const needs = [...new Set([...world.ambience.loops, ...world.ambience.sometimes.map(rule => rule.id), ...scene.effects.flatMap(rule => [rule.id, ...(rule.then || []).map(next => next.id)])])];
  const missing = needs.filter(id => !takes.some(take => take.id === id));

  function begin() {
    const stems = Object.fromEntries((chosen?.stems || []).map(stem => [stem.stem, {file: stem.files[0], seconds: stem.files[0].seconds}]));
    const state = chosen?.table.states[scene.music.state] || {stems: []};
    const machine = new Engine.Machine({table: chosen ? tableOf(chosen, {[scene.music.state]: state}) : {states: {[scene.music.state]: state}}, stems, ambience: world.ambience, bpm: chosen?.stems[0]?.bpm, find});
    const effects = new Engine.Effects({scene, limits: world.limits, find});
    perform([...machine.files(), ...effects.files()], loaded => {
      const all = Engine.bus(loud(mix.all)), music = Engine.bus(loud(mix.music), all), ambience = Engine.bus(loud(mix.ambience), all);
      effects.limited = limited;
      machine.start(loaded, scene.music.state, {music: chosen ? Engine.amp(gainOf(chosen)) : 1, to: music, bedsTo: ambience});
      chosen?.stems.forEach(stem => machine.volume(stem.stem, loud(rating(chosen).stems?.[stem.stem]?.gain_db || 0)));
      effects.start(loaded, {volume: loud(mix.effects), to: all});
      over = 0;
      heard = chosen && {id: chosen.id, way: chosen.way, round: chosen.round};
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
            + (over ? ' The mix went over full volume, which can crackle: turn All down.' : '');
        },
        stop() { running = null; Engine.silence(); now.textContent = 'Stopped'; }
      };
    });
  }
  const mixer = {all: 'All', music: 'Music', ambience: 'Rain, wind, thunder', effects: 'Effects'};
  return [h('h2', {}, scene.name + ', with everything at once'),
    h('p', {}, 'Start here. Set your computer\'s volume once so that this is comfortable, and leave it there for the whole sitting. The wave lasts ' + scene.seconds + ' seconds and starts again, always the same.'),
    h('article', {className: 'wide'},
      h('div', {className: 'row'}, button('Play the wave', begin, 'go'), button('Stop', silenceAll),
        levels.length > 1 && h('select', {id: 'wave-music', 'aria-label': 'Which music', onchange: event => { chosen = levels[event.target.value]; if (running) begin(); }},
          levels.map((set, i) => h('option', {value: i}, 'Music: ' + shortName(set))))),
      now, counts,
      tick('Limits as in a game: at most ' + world.limits.voices + ' of one sound at once, ' + world.limits.gap_ms + ' thousandths of a second between two starts, softer the more of it plays', limited, on => {
        limited = on;
        if (running) running.script.limited = on;
      }),
      Object.entries(mixer).map(([part, name]) => slider(name, {min: OFF, max: 6, value: mix[part], show: inDb, change: db => {
        mix[part] = db;
        if (running) Engine.glide(running[part], loud(db));
        answer(mixPath, {mix: {...mix}}, 600);
      }})),
      missing.length > 0 && h('p', {className: 'soft'}, 'Not made yet, so silent here: ' + missing.join(', ') + '.'),
      rateBlock(scene, null, () => ({music: heard}))),
    triesPanel('wave', [])];
}

function comparePanel(comparison) {
  const letters = comparison.ways.map((_, i) => String.fromCharCode(65 + i)), measured = comparison.ways.every(way => typeof way.level === 'number');
  const floor = Math.min(...comparison.ways.map(way => way.level));
  const last = comparison.ways.map(() => -1), names = h('div', {});
  const play = i => {
    const way = comparison.ways[i], gain = measured ? Engine.amp(floor - way.level) : 1;
    if (way.kind === 'loop') {
      return perform(way.files, loaded => {
        const held = Engine.hold(way.files, loaded, {gain});
        say(letters[i] + ' is looping.');
        return {stop: () => held.stop()};
      });
    }
    clearStage();
    last[i] = Engine.pick(way.files.length, last[i]);
    return playOnce(way.files[last[i]], gain, letters[i] + ' is playing.');
  };
  const save = (change, wait) => answer(comparison.path, {
    id: comparison.id, ways: comparison.ways.map(({way, round}, i) => ({shown_as: letters[i], way, round})), best: '', note: '', ...answers.docs[comparison.path], ...change
  }, wait);
  const options = [...comparison.ways.map(({way}, i) => [letters[i] + ' is best', way]), ['No difference that matters', 'no difference'], ['None of them', 'none']];
  const buttons = options.map(([text, value]) => button(text, () => { save({best: value}); show(); }));
  const note = h('textarea', {id: 'note-' + asId(comparison.path), rows: 2, placeholder: 'Why, in your own words', 'aria-label': 'Note on this comparison'});
  note.addEventListener('input', () => save({note: note.value}, 900));
  function show() {
    const known = answers.docs[comparison.path] || {};
    buttons.forEach((b, i) => b.setAttribute('aria-pressed', known.best === options[i][1]));
    if (document.activeElement !== note) note.value = known.note || '';
    names.replaceChildren(...(known.best ? [...comparison.ways.map((way, i) => h('p', {}, letters[i] + ' was made by: ' + way.way + '. ' + (way.listen_for || ''))), h('a', {href: '#sounds'}, 'Rate the one you chose under Sounds')] : []));
  }
  show();
  answers.watchers.set(comparison.path, show);
  return h('article', {}, h('h3', {}, comparison.say || comparison.id), h('p', {className: 'soft'}, comparison.id),
    h('div', {className: 'row'}, letters.map((letter, i) => button('Play ' + letter, () => play(i), 'go'))),
    !measured && h('p', {className: 'soft'}, 'Their loudness was not measured, so the louder one may seem better than it is.'),
    h('div', {className: 'rate'}, h('div', {className: 'row'}, buttons), note, names));
}
const compareView = () => [h('h2', {}, 'The same sound, made in different ways'),
  h('p', {}, 'They play at the same loudness. How each was made appears after you choose.'),
  comparisons.length ? h('div', {className: 'cards'}, comparisons.map(comparePanel)) : h('p', {}, 'Nothing has been made in more than one way yet.')];

const VIEWS = {wave: waveView, music: musicView, sounds: soundsView, compare: compareView};
function firstView() {
  if (!rated(scene)) return 'wave';
  if (sets.some(set => !rated(set)) || tunes.length && !tunesJudged()) return 'music';
  return takes.some(take => toRate(take) && !rated(take)) ? 'sounds' : 'compare';
}
let opened = null;
function render() {
  const hash = location.hash.slice(1), name = hash.split('-')[0], view = VIEWS[name] ? name : opened || firstView();
  opened = view;
  clearStage();
  refreshTries = null;
  answers.watchers.clear();
  $('view').replaceChildren(...VIEWS[view]().flat(9).filter(Boolean));
  document.querySelectorAll('nav a').forEach(link => link.setAttribute('aria-current', link.hash === '#' + view ? 'page' : 'false'));
  showLeft();
}
function route(event) {
  render();
  const section = document.getElementById(location.hash.slice(1));
  if (section || event) (section || document.querySelector('main')).scrollIntoView();
}

async function boot(kept) {
  recall(kept?.answers);
  if (kept?.filter) filter = kept.filter;
  showGeneral();
  $('ears').value = kept?.ears || answers.docs['notes/general']?.listening_on || '';
  $('general').addEventListener('input', () => answer('notes/general', {note: $('general').value}, 900));
  $('ears').addEventListener('change', () => answer('notes/general', {note: $('general').value}));
  $('stop').addEventListener('click', silenceAll);
  $('copy').addEventListener('click', async () => {
    const text = '[\n' + Object.entries(answers.docs).map(([path, doc]) => JSON.stringify({path, ...doc})).join(',\n') + '\n]';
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
    const [records, waiting, music, scenes] = await Promise.all(['data/catalogue.json', 'data/unmade.json', 'data/music.json', 'data/scenes.json'].map(read));
    if (!records.length) throw new Error('no sound has been delivered');
    machines = music;
    unmade = waiting;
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
  answers: {docs: answers.docs, unsent: [...answers.unsent]}, filter, ears: $('ears').value
}));
if (hot?.ready) hot.ready(boot); else boot(hot?.data);
}
