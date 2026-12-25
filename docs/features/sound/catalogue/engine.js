'use strict';
/* Plays the catalogue's sounds: single voices, loops, layered music that follows a table of states, a scripted wave.
   It knows no page element; catalogue.js hands it files and reads its state. */
const Engine = (() => {
  const CACHE_BYTES = 350e6, BLOCK = 4096, KEPT_SECONDS = 5, HEADROOM_DB = -4;
  const buffers = new Map();
  const live = new Set();
  const blocks = [];
  let ctx = null, master = null, filter = null, output = null, recorder = null, meter = null, samples = null, pressed = null;

  async function open(rate) {
    if (!ctx) {
      // At the masters' own rate nothing is resampled, so a loop keeps its exact join.
      ctx = new AudioContext({sampleRate: rate});
      master = ctx.createGain();
      meter = ctx.createAnalyser();
      meter.fftSize = 8192;
      samples = new Float32Array(meter.fftSize);
      filter = ctx.createBiquadFilter();
      filter.type = 'lowpass';
      filter.frequency.value = ctx.sampleRate / 2;
      // For a low-pass this is in decibels: no bump at the cut-off.
      filter.Q.value = -3;
      output = ctx.createGain();
      // After everything that is recorded, or what is played backwards would be turned down twice.
      const headroom = ctx.createGain();
      headroom.gain.value = Math.pow(10, HEADROOM_DB / 20);
      master.connect(filter).connect(output).connect(headroom).connect(ctx.destination);
      headroom.connect(meter);
      // Deprecated, but it needs no module file, which the host's sandbox may refuse. It only listens: a block it
      // misses is missing when time is turned back and nowhere else.
      recorder = ctx.createScriptProcessor(BLOCK, 2, 2);
      recorder.onaudioprocess = ({inputBuffer: input}) => {
        blocks.push([input.getChannelData(0).slice(), input.getChannelData(1).slice()]);
        if (blocks.length * BLOCK > KEPT_SECONDS * ctx.sampleRate) blocks.shift();
      };
      master.connect(recorder).connect(ctx.destination);
    }
    if (ctx.state !== 'running') await ctx.resume();
  }
  const now = () => ctx ? ctx.currentTime : 0;
  const amp = db => Math.pow(10, db / 20);
  const bus = (gain = 1, to = master) => {
    const node = ctx.createGain();
    node.gain.value = gain;
    node.connect(to);
    return node;
  };
  const glide = (node, value) => node.gain.setTargetAtTime(value, now(), 0.03);
  function peak() {
    meter.getFloatTimeDomainData(samples);
    return samples.reduce((most, value) => Math.max(most, Math.abs(value)), 0);
  }

  async function load(file) {
    const known = buffers.get(file.src);
    if (known) {
      buffers.delete(file.src);
      buffers.set(file.src, known);
      return known;
    }
    const reply = await fetch(file.src);
    if (!reply.ok) throw new Error('its file did not load (' + reply.status + ')');
    const buffer = await ctx.decodeAudioData(await reply.arrayBuffer());
    buffers.set(file.src, buffer);
    const bytes = b => b.length * b.numberOfChannels * 4;
    let held = [...buffers.values()].reduce((sum, b) => sum + bytes(b), 0);
    for (const [src, old] of buffers) {
      if (held <= CACHE_BYTES || old === buffer) break;
      held -= bytes(old);
      buffers.delete(src);
    }
    return buffer;
  }
  async function loadAll(files, progress = () => {}) {
    const wanted = [...new Map(files.map(file => [file.src, file])).values()];
    let done = 0;
    const loaded = await Promise.all(wanted.map(async file => {
      const buffer = await load(file);
      progress(++done, wanted.length);
      return [file.src, buffer];
    }));
    return new Map(loaded);
  }

  /**
   * One sound that plays. A voice of a crew can be cut off and sounded again later from another place: its times are
   * those of the music it belongs to, and shift with it.
   */
  class Voice {
    constructor(buffer, {when, offset, gain, rate, loopSeconds, to}) {
      Object.assign(this, {buffer, offset, gain, rate, to, starts: when, made: now(), stops: []});
      this.loop = loopSeconds && Math.min(loopSeconds, buffer.duration);
      this.ends = this.natural();
      this.sound(when, offset);
    }
    natural() {
      return this.loop ? Infinity : this.starts + (this.buffer.duration - this.offset) / this.rate;
    }
    sound(when, offset, climb = 0) {
      const source = ctx.createBufferSource(), level = bus(this.gain, this.to);
      source.buffer = this.buffer;
      source.playbackRate.value = this.rate;
      if (this.loop) {
        source.loop = true;
        source.loopEnd = this.loop;
      }
      if (climb) {
        source.playbackRate.setValueAtTime(0.001, when);
        source.playbackRate.linearRampToValueAtTime(this.rate, when + climb);
      }
      if (offset !== this.offset) {
        level.gain.setValueAtTime(0, when);
        level.gain.linearRampToValueAtTime(this.gain, when + 0.01);
      }
      source.connect(level);
      source.start(when, offset);
      Object.assign(this, {source, level});
      live.add(this);
      source.onended = () => {
        level.disconnect();
        if (this.source === source) live.delete(this);
      };
    }
    stop(at = now(), fade = 0.02) {
      const from = Math.max(at, now());
      this.stops.push({made: now(), at: from, fade});
      this.fall(from, fade);
      this.ends = Math.min(this.ends, from + fade);
    }
    fall(from, fade) {
      this.level.gain.setTargetAtTime(0, from, fade / 4);
      this.source.stop(from + fade);
    }
    /** Silences it for now, without ending it: at once, or sinking to a standstill as a tape does. */
    freeze(sink) {
      const time = now();
      if (this.ends <= time) return;
      if (this.starts > time) this.source.stop();
      else if (sink) {
        this.source.playbackRate.setValueAtTime(this.rate, time);
        this.source.playbackRate.linearRampToValueAtTime(0.001, time + sink);
        this.fall(time + sink - 0.15, 0.15);
      } else this.fall(time, 0.03);
    }
    /** Sounds again as it stood at `memory`, its times moved by `shift`; the clock of the music reaches full speed after `climb`. */
    revive(memory, shift, when, climb) {
      this.starts += shift;
      this.made += shift;
      this.stops = this.stops.filter(stop => stop.made <= memory).map(stop => ({made: stop.made + shift, at: stop.at + shift, fade: stop.fade}));
      this.ends = Math.min(this.natural(), ...this.stops.map(stop => stop.at + stop.fade));
      const played = when + climb / 2 - this.starts;
      if (this.ends <= when + climb / 2) return;
      if (played <= 0) this.sound(Math.max(this.starts, when), this.offset);
      else {
        const offset = this.offset + played * this.rate;
        this.sound(when, this.loop ? offset % this.loop : offset, climb);
      }
      for (const {at, fade} of this.stops) this.fall(Math.max(at, when), fade);
    }
  }
  function voice(buffer, {when = now(), offset = 0, gain = 1, rate = 1, loopSeconds = 0, to = master, crew = null} = {}) {
    const played = new Voice(buffer, {when, offset, gain, rate, loopSeconds, to});
    crew?.add(played);
    return played;
  }
  /** The voices of one part of the mix, those that ended a moment ago too, since time may be turned back to them. */
  class Crew {
    constructor() {
      this.voices = [];
    }
    add(played) {
      this.voices = this.voices.filter(v => v.ends > now() - KEPT_SECONDS);
      this.voices.push(played);
    }
    freeze(sink) {
      this.voices.forEach(v => v.freeze(sink));
    }
    revive(memory, shift, when, climb) {
      this.voices = this.voices.filter(v => v.made <= memory);
      this.voices.forEach(v => v.revive(memory, shift, when, climb));
    }
  }
  function silence() {
    for (const played of live) played.stop();
    if (ctx) dull(null);
  }
  /** One low-pass filter and a drop in level on the whole mix; null opens it again. */
  function dull(form) {
    const time = now(), seconds = (form || pressed)?.seconds;
    if (form === pressed) return;
    const values = by => [by ? by.hz : ctx.sampleRate / 2, amp(by ? by.db : 0)], from = values(pressed), to = values(form);
    [filter.frequency, output.gain].forEach((param, i) => {
      param.cancelScheduledValues(0);
      param.setValueAtTime(from[i], time);
      param.exponentialRampToValueAtTime(to[i], time + seconds);
    });
    pressed = form;
  }
  /** The last seconds of the whole mix, as they were heard. */
  function heard(seconds) {
    const length = Math.min(Math.round(seconds * ctx.sampleRate), blocks.length * BLOCK);
    const buffer = ctx.createBuffer(2, Math.max(length, 1), ctx.sampleRate);
    for (let side = 0; side < 2; side++) {
      const all = new Float32Array(blocks.length * BLOCK);
      blocks.forEach((block, i) => all.set(block[side], i * BLOCK));
      buffer.copyToChannel(all.subarray(all.length - length), side);
    }
    return buffer;
  }

  /** A loop with its start and its dying away, if it has them. `loaded` maps a file's src to its buffer. */
  function hold(files, loaded, {when = now() + 0.02, gain = 1, to = master, offset = 0, crew = null} = {}) {
    const part = name => files.find(file => file.part === name), body = files.find(file => !file.part);
    const first = part('start'), last = part('end');
    const voices = first ? [voice(loaded.get(first.src), {when, gain, to, crew})] : [];
    // As the game does it: the start lies over the loop, which comes in under it.
    const under = first ? bus(0, to) : to;
    if (first) {
      under.gain.setValueAtTime(0, when);
      under.gain.linearRampToValueAtTime(1, when + 0.3);
    }
    if (body) voices.push(voice(loaded.get(body.src), {when, offset, gain, to: under, crew, loopSeconds: body.seconds}));
    return {
      begins: when,
      level: value => voices.forEach(v => glide(v.level, value)),
      stop(at = now()) {
        voices.forEach(v => v.stop(at, last ? 0.15 : 0.03));
        if (last) voices.push(voice(loaded.get(last.src), {when: Math.max(at, now()), gain, to, crew}));
      }
    };
  }

  /** A gain that remembers its own ramps, so that a new one can start in the middle of another without a jump. */
  class Fader {
    constructor(param, value) {
      this.param = param;
      this.ramps = [{from: value, to: value, start: -1, end: 0}];
      param.value = value;
    }
    at(time) {
      const ramp = this.ramps.findLast(r => r.start <= time);
      return time >= ramp.end ? ramp.to : ramp.from + (ramp.to - ramp.from) * (time - ramp.start) / (ramp.end - ramp.start);
    }
    move(value, when, seconds) {
      const from = this.at(when);
      this.ramps = this.ramps.filter(r => r.start < when);
      const last = this.ramps.at(-1);
      if (last.end > when) {
        last.to = from;
        last.end = when;
      }
      this.ramps.push({from, to: value, start: when, end: when + Math.max(seconds, 0.005)});
      this.write();
    }
    aim() {
      return this.ramps.at(-1).to;
    }
    /** What the value adds up to between two moments: of a playing rate, the seconds of the file that passed. */
    area(from, to) {
      const inside = this.ramps.flatMap(r => [r.start, r.end]).filter(time => time > from && time < to).sort((a, b) => a - b);
      const cuts = [from, ...inside, to];
      return cuts.slice(1).reduce((sum, time, i) => sum + (this.at(cuts[i]) + this.at(time)) / 2 * (time - cuts[i]), 0);
    }
    recall(ramps, shift) {
      this.ramps = ramps.map(ramp => ({...ramp, start: ramp.start + shift, end: ramp.end + shift}));
      this.write();
    }
    write() {
      const time = now();
      this.param.cancelScheduledValues(0);
      this.param.setValueAtTime(this.at(time), time);
      for (const ramp of this.ramps.filter(r => r.end > time)) {
        if (ramp.start > time) this.param.setValueAtTime(ramp.from, ramp.start);
        this.param.linearRampToValueAtTime(ramp.to, ramp.end);
      }
    }
  }

  const between = ([low, high], random = Math.random) => low + (high - low) * random();
  function pick(count, last, random = Math.random) {
    if (count < 2) return 0;
    const free = last >= 0 && last < count ? count - 1 : count, index = Math.floor(random() * free);
    return free < count && index >= last ? index + 1 : index;
  }
  const lead = () => document.hidden ? 1.5 : 0.3;

  /** Every one-shot that the states of a table play, a count's pulses among them. */
  const shotIds = table => [...new Set(Object.values(table.states)
    .flatMap(state => [...(state.play || []).map(shot => shot.id), ...(state.count ? [state.count.id] : [])]))];

  /**
   * Music that follows a table of states, with the ambience under it. Every looping stem starts on one sample and is
   * only turned up and down. `stems` maps a stem's name to {file, seconds}; `find(id)` returns {files, gain} or null.
   */
  class Machine {
    constructor({table, stems, ambience, bpm, find}) {
      Object.assign(this, {table, stems, ambience, find, bar: 240 / (bpm || 120)});
      this.steps = [];
      this.passing = [];
      this.reached = 1;
      this.crew = new Crew();
      this.sometimes = ambience.sometimes.map(rule => ({...rule, voice: null}));
    }
    files() {
      const ids = [...shotIds(this.table), ...this.ambience.loops, ...this.ambience.sometimes.map(rule => rule.id)];
      return [...Object.values(this.stems).map(stem => stem.file), ...ids.flatMap(id => this.find(id)?.files || [])];
    }
    start(loaded, name, {music = 1, beds = 1, to = master, bedsTo = to} = {}) {
      this.loaded = loaded;
      this.music = bus(music, to);
      this.beds = bus(beds, bedsTo);
      const states = Object.values(this.table.states), once = new Set(states.flatMap(state => state.once || []));
      const first = this.table.states[name], opening = now() + 0.1;
      this.origin = opening + (first.after?.stem ? this.stems[first.after.stem]?.seconds || 0 : 0);
      this.gates = Object.entries(this.stems).map(([stem, {file}]) => {
        const volume = bus(1, this.music);
        if (once.has(stem)) return {stem, volume, file};
        const gate = bus(0, volume);
        voice(loaded.get(file.src), {when: this.origin, loopSeconds: file.seconds, to: gate, crew: this.crew});
        return {stem, volume, fader: new Fader(gate.gain, 0)};
      });
      this.under = this.ambience.loops.filter(id => this.find(id)).map(id => {
        const {files, gain} = this.find(id), gate = bus(0, this.beds);
        hold(files, loaded, {when: opening, gain, to: gate, crew: this.crew});
        return {id, fader: new Fader(gate.gain, 0)};
      });
      this.sometimes.forEach(rule => { rule.next = opening + between(rule.first); });
      this.enter(name, opening, 0);
    }
    volume(stem, gain) {
      const gate = this.gates?.find(g => g.stem === stem);
      if (gate) glide(gate.volume, gain);
    }
    nextBar(time) {
      return this.origin + Math.ceil((time - this.origin) / this.bar - 1e-6) * this.bar;
    }
    landing(name, time) {
      return this.table.states[name].enter === 'now' ? time : Math.max(this.nextBar(time), time);
    }
    enter(name, when, fade) {
      const state = this.table.states[name], silent = state.silence || [];
      const seconds = fade ?? (state.fade_bars ?? 1) * this.bar;
      for (const gate of this.gates) {
        if (gate.fader) gate.fader.move(state.stems.includes(gate.stem) ? amp(state.quieter_db?.[gate.stem] || 0) : 0, when, seconds);
        else if (state.once?.includes(gate.stem)) voice(this.loaded.get(gate.file.src), {when, to: gate.volume, crew: this.crew});
      }
      for (const bed of this.under) bed.fader.move(silent.includes(bed.id) ? 0 : 1, when, Math.max(seconds, 0.1));
      for (const rule of this.sometimes) if (silent.includes(rule.id)) rule.voice?.stop(when, 0.5);
      this.passing.forEach(shot => shot.stop(when, 0.05));
      this.passing = [];
      for (const shot of state.play || []) {
        const found = this.find(shot.id);
        if (!found) continue;
        const wait = shot.at_end_of ? this.stems[shot.at_end_of]?.seconds || 0 : 0;
        const file = found.files[pick(found.files.length, -1)];
        voice(this.loaded.get(file.src), {when: when + wait, gain: found.gain, to: this.music, crew: this.crew});
      }
      this.steps.push({name, when});
      this.next = null;
      this.count = state.count ? {...state.count, done: 0, next: when, held: null} : null;
      if (state.after) {
        const {stem, seconds: rest, go} = state.after;
        const length = stem ? this.stems[stem]?.seconds || 0 : rest;
        this.next = {name: go, at: this.landing(go, when + length), byGame: !stem};
      }
    }
    /** The owner's choice: lands at once or on the next bar line, as the state asks. */
    choose(name) {
      const time = now() + 0.03;
      if (this.steps.at(-1).when > time) this.steps.pop();
      this.enter(name, this.landing(name, time));
    }
    /** The layers a boss's health has brought in: at the start those of its value, later more, or fewer if `stays` is off. */
    followHealth(value, stays) {
      const state = this.table.states.health, steps = state.steps;
      const reached = steps.filter(step => value <= step.at).length;
      const going = this.steps.at(-1).name === 'health';
      this.reached = stays && going ? Math.max(this.reached, reached) : reached;
      state.stems = steps.slice(0, this.reached).flatMap(step => step.stems);
      if (going) return;
      if (this.steps.at(-1).when > now() + 0.03) this.steps.pop();
      this.enter('health', Math.max(now() + 0.03, this.origin));
    }
    layHealth() {
      // Once another state is chosen its fades are laid, though health is heard until they land.
      const {name, when} = this.steps.at(-1);
      if (name !== 'health' || when > now()) return;
      const {stems} = this.table.states.health;
      for (const {stem, fader} of this.gates) {
        const wanted = stems.includes(stem) ? 1 : 0;
        if (fader && fader.aim() !== wanted) fader.move(wanted, now(), this.bar);
      }
    }
    /** What only the game moves (a count, a standstill) waits while the music goes on. */
    holdGame(held) {
      if (held) {
        this.heldAt = now();
        this.countHeld = this.count?.held === null;
        if (this.countHeld) this.holdCount(true);
        return;
      }
      if (this.countHeld) this.holdCount(false);
      if (this.next?.byGame) this.next.at += now() - Math.max(this.heldAt, this.steps.at(-1).when);
      this.heldAt = null;
    }
    remember() {
      return {
        time: now(), origin: this.origin, steps: [...this.steps], next: this.next, count: this.count && {...this.count}, passing: [...this.passing],
        ramps: [...this.gates, ...this.under].map(({fader}) => fader && fader.ramps.map(ramp => ({...ramp}))), weather: this.sometimes.map(rule => ({...rule}))
      };
    }
    recall(memory, shift) {
      const later = (thing, field) => thing && {...thing, [field]: thing[field] + shift};
      this.origin = memory.origin + shift;
      this.steps = memory.steps.map(step => later(step, 'when'));
      this.next = later(memory.next, 'at');
      this.count = later(memory.count, 'next');
      this.passing = memory.passing;
      this.sometimes = memory.weather.map(rule => later(rule, 'next'));
      [...this.gates, ...this.under].forEach(({fader}, i) => fader?.recall(memory.ramps[i], shift));
    }
    holdCount(held) {
      if (!this.count || held === (this.count.held !== null)) return;
      if (held) this.count.held = this.count.next - now();
      else Object.assign(this.count, {next: now() + this.count.held, held: null});
    }
    /** One pulse for each counted second, in order; a held count waits with what is left of its second. */
    pulse(time) {
      const count = this.count;
      if (count.held !== null || time < count.next - lead()) return;
      const when = Math.max(count.next, time);
      if (count.done === count.pulses) {
        this.enter(count.go, when);
        return;
      }
      const found = this.find(count.id), file = found?.files[count.done];
      if (file) this.passing.push(voice(this.loaded.get(file.src), {when, gain: found.gain, to: this.music, crew: this.crew}));
      count.done++;
      count.next = when + 1;
    }
    tick() {
      const time = now();
      if (this.count) this.pulse(time);
      this.layHealth();
      if (this.next && !(this.heldAt && this.next.byGame) && time >= this.next.at - lead()) this.enter(this.next.name, Math.max(this.next.at, time));
      const state = this.table.states[this.status().name];
      for (const rule of this.sometimes) {
        const found = this.find(rule.id);
        if (!found || time < rule.next - 0.1) continue;
        rule.next = time + between(rule.every);
        if (state.silence?.includes(rule.id)) continue;
        rule.last = pick(found.files.length, rule.last ?? -1);
        rule.voice = voice(this.loaded.get(found.files[rule.last].src), {gain: found.gain, to: this.beds, crew: this.crew});
      }
    }
    status() {
      const time = now(), step = this.steps.findLast(s => s.when <= time) || this.steps[0], last = this.steps.at(-1);
      return {
        name: step.name,
        pending: last !== step ? last.name : null,
        lands: Math.max(0, last.when - time),
        left: this.count && last === step ? this.count.pulses - this.count.done + (this.count.held ?? Math.max(0, this.count.next - time)) : null
      };
    }
  }

  function seeded(seed) {
    return () => {
      seed = seed + 0x6D2B79F5 | 0;
      let t = Math.imul(seed ^ seed >>> 15, 1 | seed);
      t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t;
      return ((t ^ t >>> 14) >>> 0) / 4294967296;
    };
  }
  /** The script written out as single events, the same ones at every start, so that two plays can be compared. */
  function writeOut(scene) {
    const random = seeded(scene.seed), events = [];
    const add = (rule, at) => {
      events.push({id: rule.id, stand_in: rule.stand_in, at, pick: random(), pitch: random() * 2 - 1});
      for (const next of rule.then || []) events.push({id: next.id, at: at + next.after, pick: random(), pitch: random() * 2 - 1});
    };
    for (const rule of scene.effects) {
      const {from = 0, to = scene.seconds} = rule;
      for (const at of rule.at || []) add(rule, at);
      for (const [start, end] of rule.hold || []) events.push({id: rule.id, at: start, until: end});
      if (rule.every) for (let at = from; at < to; at += rule.every * (1 + (random() * 2 - 1) * rule.jitter)) add(rule, at);
      if (rule.per_second) {
        const rate = at => rule.per_second[0] + (rule.per_second[1] - rule.per_second[0]) * (at - from) / (to - from);
        for (let at = from; at < to; at += -Math.log(1 - random()) / rate(at)) add(rule, at);
      }
    }
    return events.filter(event => event.at < scene.seconds).sort((a, b) => a.at - b.at);
  }

  /** The sound an event plays: its own, or the one the script lets stand in until its own is made. */
  const playedAs = (event, find) => find(event.id) ? event.id : event.stand_in;

  /** What a game would refuse or turn down when one sound plays too often at once. */
  class Limits {
    constructor({voices, gap_ms}) {
      Object.assign(this, {voices, gap: gap_ms / 1000, playing: new Map()});
    }
    admit(id, when) {
      const sounding = (this.playing.get(id) || []).filter(v => v.ends > when);
      this.playing.set(id, sounding);
      const refused = sounding.length >= this.voices || sounding.some(v => when - v.starts < this.gap - 1e-9);
      return refused ? 0 : 1 / Math.sqrt(sounding.length + 1);
    }
    took(id, played) {
      this.playing.get(id).push(played);
    }
  }

  class Effects {
    constructor({scene, limits, find}) {
      Object.assign(this, {events: writeOut(scene), seconds: scene.seconds, rules: limits, find});
      this.limited = true;
      this.crew = new Crew();
    }
    files() {
      return this.events.flatMap(event => this.find(playedAs(event, this.find))?.files || []);
    }
    start(loaded, {volume = 1, to = master, from = 0} = {}) {
      this.loaded = loaded;
      this.out = bus(volume, to);
      this.base = now() + 0.1 - from;
      this.startOver();
      this.index = this.events.filter(event => event.at < from).length;
    }
    remember() {
      const {base, index, played, refused} = this;
      return {time: now(), base, index, played, refused, last: new Map(this.last), playing: new Map(this.limits.playing)};
    }
    recall({base, index, played, refused, last, playing}, shift) {
      Object.assign(this, {base: base + shift, index, played, refused, last});
      this.limits.playing = playing;
    }
    startOver() {
      Object.assign(this, {index: 0, played: 0, refused: 0, last: new Map(), limits: new Limits(this.rules)});
    }
    tick() {
      while (true) {
        if (this.index === this.events.length) {
          if (now() < this.base + this.seconds - 0.05) return;
          this.base += this.seconds;
          this.startOver();
        }
        const event = this.events[this.index];
        if (this.base + event.at > now() + lead()) return;
        this.index++;
        this.fire(event, Math.max(this.base + event.at, now()));
      }
    }
    fire(event, when) {
      const id = playedAs(event, this.find), found = this.find(id);
      if (!found) return;
      if (event.until) {
        hold(found.files, this.loaded, {when, gain: found.gain, to: this.out, crew: this.crew}).stop(this.base + event.until);
        return;
      }
      const share = this.limits.admit(id, when);
      if (this.limited && !share) {
        this.refused++;
        return;
      }
      const index = pick(found.files.length, this.last.get(id) ?? -1, () => event.pick);
      this.last.set(id, index);
      const played = voice(this.loaded.get(found.files[index].src), {
        when, gain: found.gain * (this.limited ? share : 1), rate: Math.pow(2, event.pitch * 30 / 1200), to: this.out, crew: this.crew
      });
      this.limits.took(id, played);
      this.played++;
    }
  }

  /** One loop that steps back from a fight and returns: far back, far back at half its speed, or silent. */
  class GivingWay {
    constructor({file, bar}) {
      Object.assign(this, {file, bar, way: null});
    }
    start(loaded, to) {
      this.loaded = loaded;
      this.to = to;
      this.play(0, now() + 0.1, 1);
    }
    play(offset, when, gain) {
      const gate = bus(gain, this.to);
      this.voice = voice(this.loaded.get(this.file.src), {when, offset, loopSeconds: this.file.seconds, to: gate});
      this.volume = new Fader(gate.gain, gain);
      this.rate = new Fader(this.voice.source.playbackRate, 1);
      Object.assign(this, {offset, began: when});
    }
    position(time) {
      return (this.offset + this.rate.area(this.began, Math.max(time, this.began))) % this.file.seconds;
    }
    leave({way, back_db: back}, seconds) {
      const when = now() + 0.02;
      this.way = way;
      this.volume.move(way === 'stops' ? 0 : amp(back), when, seconds);
      this.rate.move(way === 'slows' ? 0.5 : 1, when, seconds);
      this.silentFrom = when + seconds;
    }
    /** Music that had stopped starts again at the bar it had reached, or `anew`; what never fell silent only comes nearer. */
    comeBack({anew}, seconds) {
      const when = now() + 0.02;
      if (this.way === 'stops' && when >= this.silentFrom) {
        const reached = Math.floor(this.position(this.silentFrom) / this.bar) * this.bar;
        this.voice.stop(when);
        this.play(anew ? 0 : reached, when, 0);
      }
      this.way = null;
      this.volume.move(1, when, seconds);
      this.rate.move(1, when, seconds);
    }
  }

  /**
   * A calm, a wave and a calm again, over which the level's music gives way. `settings` say how, and may change while it
   * plays: way (quiet, slows, stops), leaves_s, returns_s, back_db, measure (wave, noise), calm_for_s, anew.
   */
  class CalmMoments {
    constructor({scene, file, bar, ambience, limits, find, settings}) {
      Object.assign(this, {scene, settings, find});
      this.music = new GivingWay({file, bar});
      this.place = new Machine({table: {states: {place: {stems: []}}}, stems: {}, ambience, find});
      this.effects = new Effects({scene, limits, find});
    }
    files() {
      return [this.music.file, ...this.place.files(), ...this.effects.files()];
    }
    start(loaded, {music, from}) {
      this.level = bus(music);
      this.music.start(loaded, this.level);
      this.place.start(loaded, 'place');
      this.effects.start(loaded, {from});
      this.measure();
    }
    /** When the board counts as loud, each stretch longer by the calm that the music waits for. */
    measure() {
      const {scene, settings: {measure, calm_for_s: wait}} = this, [from, to] = scene.wave;
      const noises = this.effects.events.filter(({id}) => scene.noise.some(start => id.startsWith(start)))
        .filter(event => this.find(playedAs(event, this.find))).map(event => [event.at, event.until || event.at]);
      this.loud = [];
      for (const [start, end] of measure === 'noise' ? noises : [[from, to]]) {
        const last = this.loud.at(-1);
        if (last && start <= last[1]) last[1] = Math.max(last[1], end + wait);
        else this.loud.push([start, end + wait]);
      }
    }
    change(settings) {
      const before = this.settings;
      this.settings = settings;
      this.measure();
      if (this.music.way && (before.way !== settings.way || before.back_db !== settings.back_db)) this.music.leave(settings, 0.5);
    }
    second() {
      return Math.max(0, now() - this.effects.base);
    }
    tick() {
      this.place.tick();
      this.effects.tick();
      const second = this.second(), loud = this.loud.some(([from, to]) => second >= from && second < to);
      if (loud && !this.music.way) this.music.leave(this.settings, this.settings.leaves_s);
      if (!loud && this.music.way) this.music.comeBack(this.settings, this.settings.returns_s);
    }
  }

  /**
   * What plays, as the game's own mixer would hold it: `music` goes on under a dulled pause, `effects` (none, or the
   * wave's) stop with the game. Both keep a memory of the last seconds, so that time can be turned back.
   */
  class Deck {
    constructor({music, effects = null, numbers}) {
      Object.assign(this, {music, effects, numbers, parts: effects ? [music, effects] : [music], past: [], paused: null, busyUntil: 0});
    }
    tick() {
      if (this.paused?.form === 'slowed') return;
      const running = this.paused ? [this.music] : this.parts;
      running.forEach(part => part.tick());
      if (this.paused || this.busy()) return;
      this.past.push({time: now(), parts: this.parts.map(part => part.remember())});
      while (this.past[0].time < now() - this.numbers.back.seconds - 0.5) this.past.shift();
    }
    busy() {
      return now() < this.busyUntil;
    }
    pause(form) {
      if (this.paused || this.busy()) return;
      const stopped = form === 'slowed' ? this.parts : this.parts.slice(1), sink = form === 'slowed' ? this.numbers.slowed.seconds : 0;
      this.paused = {form, time: now(), stopped: stopped.map(part => ({part, memory: part.remember()}))};
      stopped.forEach(part => part.crew.freeze(sink));
      this.past = [];
      this.busyUntil = now() + (sink || this.numbers.dulled.seconds);
      if (form === 'slowed') return;
      dull(this.numbers.dulled);
      this.music.holdGame(true);
    }
    resume() {
      if (!this.paused || this.busy()) return;
      const {form, time, stopped} = this.paused, climb = form === 'slowed' ? this.numbers.slowed.seconds : 0;
      const when = now() + 0.05;
      // A rate falling evenly to nothing covers half its time.
      this.wake(stopped, time + climb / 2, when, climb);
      this.paused = null;
      this.busyUntil = when + climb;
      if (form === 'slowed') return;
      dull(null);
      this.music.holdGame(false);
    }
    wake(stopped, position, when, climb = 0) {
      const shift = when + climb / 2 - position;
      for (const {part, memory} of stopped) {
        part.crew.revive(memory.time, shift, when, climb);
        part.recall(memory, shift);
      }
    }
    canTurnBack() {
      return !this.paused && !this.busy() && this.past.length > 0 && this.past[0].time <= now() - this.numbers.back.seconds;
    }
    turnBack() {
      if (!this.canTurnBack()) return;
      const {seconds, plays} = this.numbers.back, position = now() - seconds, when = now() + 0.03 + plays;
      const memory = this.past.findLast(m => m.time <= position), last = heard(seconds);
      for (let side = 0; side < last.numberOfChannels; side++) last.getChannelData(side).reverse();
      this.parts.forEach(part => part.crew.freeze(0));
      voice(last, {when: now() + 0.03, rate: seconds / plays});
      this.wake(this.parts.map((part, i) => ({part, memory: memory.parts[i]})), position, when);
      this.past = [];
      this.busyUntil = when;
    }
  }

  return {HEADROOM_DB, open, now, amp, bus, glide, peak, load, loadAll, voice, silence, hold, pick, seeded, shotIds, Fader, Machine, writeOut, Limits, Effects, CalmMoments, Deck, heard};
})();
