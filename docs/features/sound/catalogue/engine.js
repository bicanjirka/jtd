'use strict';
/* Plays the catalogue's sounds: single voices, loops, layered music that follows a table of states, a scripted wave.
   It knows no page element; catalogue.js hands it files and reads its state. */
const Engine = (() => {
  const CACHE_BYTES = 350e6;
  const buffers = new Map();
  const live = new Set();
  let ctx = null, master = null, meter = null, samples = null;

  async function open(rate) {
    if (!ctx) {
      // At the masters' own rate nothing is resampled, so a loop keeps its exact join.
      ctx = new AudioContext({sampleRate: rate});
      master = ctx.createGain();
      meter = ctx.createAnalyser();
      meter.fftSize = 8192;
      samples = new Float32Array(meter.fftSize);
      master.connect(ctx.destination);
      master.connect(meter);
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
    if (!reply.ok) throw new Error(file.src + ' did not load (' + reply.status + ')');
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

  function voice(buffer, {when = now(), offset = 0, gain = 1, rate = 1, loopSeconds = 0, to = master} = {}) {
    const source = ctx.createBufferSource(), level = bus(gain, to);
    source.buffer = buffer;
    source.playbackRate.value = rate;
    if (loopSeconds) {
      source.loop = true;
      source.loopEnd = Math.min(loopSeconds, buffer.duration);
    }
    source.connect(level);
    source.start(when, offset);
    const played = {
      level, starts: when,
      ends: loopSeconds ? Infinity : when + (buffer.duration - offset) / rate,
      stop(at = now(), fade = 0.02) {
        const from = Math.max(at, now());
        level.gain.setTargetAtTime(0, from, fade / 4);
        source.stop(from + fade);
        played.ends = Math.min(played.ends, from + fade);
      }
    };
    live.add(played);
    source.onended = () => { live.delete(played); level.disconnect(); };
    return played;
  }
  function silence() {
    for (const played of live) played.stop();
  }

  /** A loop with its start and its dying away, if it has them. `loaded` maps a file's src to its buffer. */
  function hold(files, loaded, {when = now() + 0.02, gain = 1, to = master, offset = 0} = {}) {
    const part = name => files.find(file => file.part === name), body = files.find(file => !file.part);
    const first = part('start'), last = part('end');
    const begins = first ? when + first.seconds : when;
    const voices = first ? [voice(loaded.get(first.src), {when, gain, to})] : [];
    if (body) voices.push(voice(loaded.get(body.src), {when: begins, offset, gain, to, loopSeconds: body.seconds}));
    return {
      begins,
      level: value => voices.forEach(v => glide(v.level, value)),
      stop(at = now()) {
        voices.forEach(v => v.stop(at, last ? 0.06 : 0.03));
        if (last) voices.push(voice(loaded.get(last.src), {when: Math.max(at, now()), gain, to}));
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
      const from = this.at(when), time = now();
      this.ramps = this.ramps.filter(r => r.start < when);
      const last = this.ramps.at(-1);
      if (last.end > when) {
        last.to = from;
        last.end = when;
      }
      this.ramps.push({from, to: value, start: when, end: when + Math.max(seconds, 0.005)});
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
        voice(loaded.get(file.src), {when: this.origin, loopSeconds: file.seconds, to: gate});
        return {stem, volume, fader: new Fader(gate.gain, 0)};
      });
      this.under = this.ambience.loops.filter(id => this.find(id)).map(id => {
        const {files, gain} = this.find(id), gate = bus(0, this.beds);
        hold(files, loaded, {when: opening, gain, to: gate});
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
        else if (state.once?.includes(gate.stem)) voice(this.loaded.get(gate.file.src), {when, to: gate.volume});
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
        voice(this.loaded.get(file.src), {when: when + wait, gain: found.gain, to: this.music});
      }
      this.steps.push({name, when});
      this.next = null;
      this.count = state.count ? {...state.count, done: 0, next: when, held: null} : null;
      if (state.after) {
        const {stem, seconds: rest, go} = state.after;
        const length = stem ? this.stems[stem]?.seconds || 0 : rest;
        this.next = {name: go, at: this.landing(go, when + length)};
      }
    }
    /** The owner's choice: lands at once or on the next bar line, as the state asks. */
    choose(name) {
      const time = now() + 0.03;
      if (this.steps.at(-1).when > time) this.steps.pop();
      this.enter(name, this.landing(name, time));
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
      if (file) this.passing.push(voice(this.loaded.get(file.src), {when, gain: found.gain, to: this.music}));
      count.done++;
      count.next = when + 1;
    }
    tick() {
      const time = now();
      if (this.count) this.pulse(time);
      if (this.next && time >= this.next.at - lead()) this.enter(this.next.name, Math.max(this.next.at, time));
      const state = this.table.states[this.status().name];
      for (const rule of this.sometimes) {
        const found = this.find(rule.id);
        if (!found || time < rule.next - 0.1) continue;
        rule.next = time + between(rule.every);
        if (state.silence?.includes(rule.id)) continue;
        rule.last = pick(found.files.length, rule.last ?? -1);
        rule.voice = voice(this.loaded.get(found.files[rule.last].src), {gain: found.gain, to: this.beds});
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
      events.push({id: rule.id, at, pick: random(), pitch: random() * 2 - 1});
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
    }
    files() {
      return this.events.flatMap(event => this.find(event.id)?.files || []);
    }
    start(loaded, {volume = 1, to = master} = {}) {
      this.loaded = loaded;
      this.out = bus(volume, to);
      this.base = now() + 0.1;
      this.rewind();
    }
    rewind() {
      Object.assign(this, {index: 0, played: 0, refused: 0, last: new Map(), limits: new Limits(this.rules)});
    }
    tick() {
      while (true) {
        if (this.index === this.events.length) {
          if (now() < this.base + this.seconds - 0.05) return;
          this.base += this.seconds;
          this.rewind();
        }
        const event = this.events[this.index];
        if (this.base + event.at > now() + lead()) return;
        this.index++;
        this.fire(event, Math.max(this.base + event.at, now()));
      }
    }
    fire(event, when) {
      const found = this.find(event.id);
      if (!found) return;
      if (event.until) {
        hold(found.files, this.loaded, {when, gain: found.gain, to: this.out}).stop(this.base + event.until);
        return;
      }
      const share = this.limits.admit(event.id, when);
      if (this.limited && !share) {
        this.refused++;
        return;
      }
      const index = pick(found.files.length, this.last.get(event.id) ?? -1, () => event.pick);
      this.last.set(event.id, index);
      const played = voice(this.loaded.get(found.files[index].src), {
        when, gain: found.gain * (this.limited ? share : 1), rate: Math.pow(2, event.pitch * 30 / 1200), to: this.out
      });
      this.limits.took(event.id, played);
      this.played++;
    }
  }

  return {open, now, amp, bus, glide, peak, load, loadAll, voice, silence, hold, pick, shotIds, Fader, Machine, writeOut, Limits, Effects};
})();
