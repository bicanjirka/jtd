# Sound plan: what each sound reads

Part of [`../sound.md`](../sound.md). The facts behind the table, with file and line, are in
`cue_sources.md` (a study note, in the memory archive `archive/sound-session-2026-12/research/study/`); what each sound must say is in
[`first-set.md`](../../../features/sound/first-set.md), section 5.

## How a row works

- **T** is the tick of the pulse. A stamp is turned into the tick itself: `T - ticksSince(...)`. That number stands still
  in a pause, and is higher for the next happening.
- **Source** is whose it is, a `SoundSource`: an enemy's `id()`, a tower's cell, a spell slot's key, or `game()`. One entry for each cue and
  source: the newest mark only.
- **Number** is the tick it happened, or a count. "-" is an empty number: the entry only stands or does not.
- **Listed** is how long the entry stays: 20 ticks for the crowd, which is one second at normal and 60 ms or about 3.6 pulses at super fast;
  for everything else as long as the state or the mark stands. That bounds the list as the dead pile up through a wave.
- **mob** is `EnemyMob.accept(EnemyMobVisitor.AS_DEFINED)` over `world.enemies().getEnemies()`, skipping whoever never entered
  (`hasEntered()` is false, which a body killed while it waited keeps) or is `appearance().phase().isUnborn()` **before any row is asked, loops included**: the roster lists enemies that
  have not entered yet, and a jammer among them would be heard waiting. **A twin** is a mob of archetype `THUNDER` or `LIGHTNING`.
- **across** is the place's x over `BoardGeometry.pixelWidth()`; empty for what has no place.
- A twin's death sounds as `boss.*` and never as `en.*`. A Raincloud's and a Raindrop's have rows of their own.

**A row gives an entry in one of two ways:** `Sounding.happened(cue, source, number)` when it has a number, `Sounding.stands(cue, source)`
when it has none. `at(across)` places either.

## Who reads what

```mermaid
flowchart TD
    pulse[RenderPulse: PulseSight and the mood] --> b[SoundSceneBuilder]
    b --> r[RoundSoundings: clock, lives, outcome, refused casts]
    b --> p[PlaceSoundings: the ground's ambience]
    b --> t[TowerSoundings: hands each tower on]
    b --> z[ZoneSoundings: the ground, a loop a kind]
    t --> k[a reader per tower kind]
    b --> a[TowerActSoundings: built, bought, tier, sold, ready, a spell cast, stopped]
    b --> e[EnemySoundings: one look at each enemy]
    b --> w[TwinsFightReader: at every pulse, and lists nothing while no twin is shown]
    b --> s[SituationReader]
    r --> l[SoundingList]
    k --> l
    a --> l
    e --> l
    w --> l
    l --> scene[(SoundScene)]
    s --> scene
```

The builder asks them in this order: round, place, towers, zones, tower acts, enemies, twins, situation. The order is part of the scene's list and so of the
preview's bytes; no rule of the mixer leans on it.

**What the world does not hold** comes in `PulseSight(int game, int time, double speed, RoundSight round)`, with
`RoundSight(Ending ending, OptionalInt decidedAt, int bonusesPaid)`. `RenderPulse` fills it from `GameEngine.outcome()`,
`result()` (`LevelResult.decidedAt()`, empty while the level goes on) and `round().bonusesPaid().size()`.

**The mood comes from the finished frame:** which mood wins over the board, and so whether the rain is washed away, is worked out in
`td.ui.board.BoardDarkClock` alone, so rain heard and rain seen cannot differ.

**The four tables from a role to its cue** are each built once, by one factory call that lists its rows:

| Table | Key | A row holds | Rows for the first set | Without a row |
|---|---|---|---|---|
| `GroundAmbience` | `GroundMotif` | the loops; the loops that stop while the board's black opens the ground; the scattered cue; the archetypes whose being listed silences that cue | `RAIN`: `amb.wind`; `amb.rain`; `amb.thunder.far`; `THUNDER` and `LIGHTNING` | no ambience |
| `EnemyVoices` | `BodyArchetype` | how it sounds as it dies: a cue or nothing; the family of `lastAbilityCast()` that sounds, and its cue | `RAINCLOUD`: `en.raincloud.burst`; `RAINDROP`: `en.raindrop.death`; `GALE`: `en.gale.gust` for `SHOVE`, its death by rank; `THUNDER`, `LIGHTNING`: silent here | its death by rank: `ELITE` and above `en.death.big`, below it `en.death.small` |
| `SpellCues` | a spell's `Term` | its ready cue and its cast cue | the eleven below | ready and cast in silence; `SpellCuesTest` asks every spell a tower offers for its row |
| `ZoneLoops` | a zone's `ZoneKind` | its loop | none: the ground's loops came in phase 11 | silent ground |

**What `listen` obeys**, as the frame builders do: no lambda, stream, `forEach` or `Optional.map`; an `Optional` read with `isPresent()` and `get()`; no
field that outlives a pulse; only accessors that the frame build may read on the game loop.

**After a loss** only the rows marked ● are built. **Once a level is decided, a leak is listed only if its tick is at
most `decidedAt`.** Enemies walk on after a loss, and `MobLife.leaked` still marks one that walks out, though it costs no life (ADR
0052). The leak that decided the level carries that very tick, since `settleDeaths` stamps it before `closeIfOver` runs.

## The first set: 56 sounds

The brief's first 41, with these changes: `ui.click` is left out; `tw.mortar.nuke` is in; `ui.spell.ready` is eleven sounds, one for each spell; and
for the first pilot's rule there are two more throws of the Burst and the hits `tw.sniper.hit`, `tw.burst.arc` and `tw.burst.soul`.
"As is": the game needs no change. 48 are; the other 8 name their change, and three of those share one. The owner kept all 56.

### Ambience and signals

| Id | Reads | Source | Number | Listed | Tier | Change |
|---|---|---|---|---|---|---|
| `amb.rain` ● | `ground().motif() == RAIN`, and the pulse's `mood().groundOpened()` false | game | - | while | loop | as is |
| `amb.wind` ● | the same motif, washed or not | game | - | while | loop | as is; wind exists in sound only (Q11 allows it) |
| `amb.thunder.far` | the same motif, and no enemy of a twin's archetype in `getEnemies()`, alive, dead or not yet entered | game | - | while | crowd, every few seconds; its kind is `SCATTERED` | as is; when it falls is the mixer's (`mix.md`) |
| `sig.wave.start` | `waves().clock()`: `out()` | game | `started()` | while the wave is out | announcement | as is |
| `sig.wave.clear` | `clock()`: not `out()`, `endTick() > 0`, `Ending.NONE` | game | `started()` | until the next wave | announcement | as is |
| `sig.bonus` | `RoundSight.bonusesPaid` above 0 | game | that count | while the game lasts | announcement | as is |
| `sig.life.lost` ● | mob with `fate() == LEAKED`, `ticksSince(DEATH, T)`; once decided, its tick at most `decidedAt` | `id()` | its tick | until the next wave | always | `LevelResult` holds `decidedAt` |
| `sig.life.last` ● | `economy().state().lives() == 1` | game | - | while | always | as is |
| `sig.victory` | `Ending.WON` | game | - | while | always | as is |
| `sig.defeat` ● | `Ending.LOST` | game | - | while | always | as is |

- A wave started again zeroes `endTick` and is another `game`, so it is never taken for a cleared one.
- The dev panel's skip and jump end a wave too, and sound as a clear. Accepted.
- **The far thunder is the one place where an enemy that has not entered is looked at.** It gives no entry; it only holds the weather's thunder back, from
  the moment the twins' round is sent until the next one, so that thunder means one thing at a time.
- `WaveClock.started()` is a `long`, and so is a sounding's number.

### The twins

| Id | Reads | Source | Number | Listed | Tier | Change |
|---|---|---|---|---|---|---|
| `boss.arrive` | a living twin with no `caller()` | `id()` | - | while it lives | always | as is. It sounds for each: the Lightning enters later |
| `boss.thunder.rumble` | a `THUNDER` with `validTarget()`, `definition().disruption()` present, not `inDaylight()` | `id()` | - | while | loop | as is |
| `boss.thunder.clap` | the `THUNDER`'s `moments().lastAbilityCast()`, family `HEX` | `id()` | its `tick()` | while it lives | always | as is |
| `boss.lightning.sprint` | the `LIGHTNING`'s `lastAbilityCast()`, family `BOON` | `id()` | its `tick()` | 20 ticks | crowd, few | as is |
| `boss.twin.falls` | the survivor's `appearance().mechanic(MobKinCallBack.class)` with `rising()` present; `ticksSince(KIN_FELL, T)` | the survivor's `id()` | its tick | while rising | always | as is. Placed where the other fell |
| `boss.bond.count` | the same, once the fight is not `HELD` (the table below): `(int) (appearance().waited(AbilityTerm.BOND) × 10) + 1` | the survivor's `id()` | 1 to 10 | while rising | always | as is. The number picks the take, in order; with fewer than ten the last one repeats. Each number is the *start* of a second, since `waited(BOND)` reaches 1 only on the tick of the rebirth, when `rising()` is empty: so all ten are seen |
| `boss.reborn` | a living twin with a `caller()` | `id()` | - | while it lives | always | as is |
| `boss.end` | every twin listed is dead, two at least, none `LEAKED` | the newest dead one's `id()` | its `DEATH` tick | until the next wave | always | as is |

- **What `TwinsFightReader` says as the `Fight`**, asked from top to bottom, the first that holds. "Listed" leaves out who has not entered:

  | Case | `stage` | `force` | `voices` |
  |---|---|---|---|
  | no twin listed | no `Fight` | - | - |
  | two or more listed, all dead | `OVER` | 1 if one has a `caller()`, else 0 | none |
  | a survivor's `rising()` present, and `phaseTurn().isOn()` or the survivor still shows its first phase (`appearance().phase().shown() == 0`) | `HELD` | 0 | the survivor's |
  | the same, the standstill over and the survivor's next phase shown | `COUNTS` | 0 | the survivor's |
  | else | `STANDS` | as above | each twin that lives: `FIRST` the Thunder, `SECOND` the Lightning |

- **The fight is `HELD` from the fall itself** (found in phase 10): the standstill begins a tick after the fall, later for a survivor in ice.
  Were `HELD` only the standstill, the fight would read `COUNTS`, `HELD`, `COUNTS` and the count's first number would be listed twice.
- Whether a mob is shown (it has entered and is not unborn) is asked in one place, `EnemySoundings.isShown`, by every reader of a mob.
- Its test (`TwinsFightReaderTest`) has a fixture for each: both fall in one tick, so `STANDS` goes to `OVER` with no `HELD`; the first falls
  before the second has entered, so one dead twin alone is never `OVER`; a standstill skipped, so `HELD` goes to `COUNTS`; a survivor frozen or silenced,
  so the count's number stands still; a rebirth.
- **After a rebirth a fall has no sound of its own.** The music's voice falls away (`first-set.md`, the table).
- A survivor that is frozen as its kin falls takes its standstill later. `boss.twin.falls` comes with the fall all the
  same, and the count waits.
- At super fast the ten pulses are 60 ms apart, below their least gap: about four are heard, each the newest, and none after
  the count (`mix.md`, the one exception).

### Every tower's shot and hit

The owner's rule: "the first pilot will be same for all towers, shooting sound, hitting sound". What should differ is adjusted later.

| Tower | Shot | Hit | Phase |
|---|---|---|---|
| Sniper | `tw.sniper.shot` | `tw.sniper.hit` | 6 |
| Burst | `tw.burst.throw` | `tw.burst.splash` | 6 |
| Stormcaller, a Burst's fork | `tw.burst.throw.stormcaller` | `tw.burst.splash` and `tw.burst.arc` | 6 |
| Hexer, a Burst's fork | `tw.burst.throw.hexer` | `tw.burst.splash` and `tw.burst.soul` | 6 |
| Mortar | `tw.mortar.launch` | `tw.mortar.blast`, `tw.mortar.nuke` | 6 |
| Scorcher | `tw.scorcher.flame`, one loop for both | the same | 6 |
| Aerie | `tw.aerie.launch` | `tw.aerie.hit` | 6 |
| Obelisk | `tw.obelisk.field`, one loop for both | the same | 6 |
| Beacon | none: it never attacks | none | - |

### Towers and spells

| Id | Reads, through `TowerVisitor` | Number | Listed | Tier | Change |
|---|---|---|---|---|---|
| `tw.sniper.shot` | the newest `firedAt()` in `bulletsInFlight()`, and in `recentShots()` (a `ShotTrace`: its `bullet().firedAt()`) those with an empty `hop()`; both without bullets whose `shot().rounds()` hold the Snap Shot's or the Long Shot's term: the first is `tw.sniper.snap`, the second is heard as the cast it is ("The rest", below) | that tick | 20 ticks | crowd, few | as is |
| `tw.sniper.hit` | the newest of `recentShots()`, a hop's too, `struck()` true and `bullet().shot().cast()` false | its `landedAt()` | 20 ticks | crowd, few | as is |
| `tw.burst.throw`, `.stormcaller`, `.hexer`: three cues | the last of `scene().stonesInFlight()`; `fork()` picks the cue | its `flight().firedAt()` | while the stone flies, 20 ticks at most | crowd, many | as is |
| `tw.burst.splash` | the last of `scene().recentBlasts()` | its `tick()` | 20 ticks | crowd, many | `BurstBlasts.endFight` keeps the blasts |
| `tw.burst.arc` | the same blast, while `fork()` is `STORMCALLER` | its `tick()` | 20 ticks | crowd, many | the splash's |
| `tw.burst.soul` | the same blast, while `fork()` is `HEXER` | its `tick()` | 20 ticks | crowd, many | the splash's |
| `tw.mortar.launch` | `scene().ticksSinceFired(T, 20)` | the shot's tick | 20 ticks | crowd, few | as is |
| `tw.mortar.nuke` | the last of `scene().getBlastMarks()` whose `look()` is `NUKE` | `startedAtTick()` | while the mark is kept, 60 ticks | announcement: rare, and heard at super fast. The map has it as crowd. It silences everything else for 0.2 s (`mix.md`) | as is |
| `tw.mortar.blast` | the last of the same marks with another look | `startedAtTick()` | 20 ticks | crowd, few | as is |
| `tw.scorcher.flame` | `isStreaming()`, of a fuel that does not pulse cold (one that does is `loop.scorcher.frost`) | - | while | loop | as is: the loop's end sound plays when the entry is gone, so a wave's end needs no stamp |
| `tw.aerie.launch` | a new `ticksSinceLaunched(T, 20)`, as the Mortar's `ticksSinceFired` | the tick the last missile left | 20 ticks | crowd, many | `AerieTower.act` keeps the tick where it launches and where it calls `release` |
| `tw.aerie.hit` | the last of a new `recentHits()` | its tick | 20 ticks | crowd, many | `AerieImpact.land` keeps a `MissileHit`; its caller `Guide.land` is given the tick and passes it on |
| `tw.obelisk.field` | a new `holdsAnyone()` | - | while | loop | an accessor over `fight.inside` |
| `sp.thunderstrike` | the last of `scene().recentBolts()` with kind `THUNDERSTRIKE` | its `tick()` | while the bolt is kept, 60 ticks | announcement | `BurstLightning.endFight` keeps the bolts |
| `sp.lightfall` | the tower's `lastPlayerCast(T)`, as every spell the player casts ("The rest", below) | the mark's tick | while the mark is kept | own act | the cast's one mark, in `AbilityBars` |

- The source of every row is the tower's cell; the reader is that of its kind. The place is the tower's own, and the mark's for a blast, a hit or a bolt.
- **The Aerie's launch is heard for every missile that leaves.** The owner: "every release means every missile leaving the tower, not the ability".
  A nest lets one go every 4 ticks at most, and a Release the whole nest in one tick, which is one entry and so one sound. The Release's own cue,
  `tw.aerie.release`, is among the rest of the level (phase 11). **The later adjustment**, the launch at a Release only as the owner first
  asked, is this one tick kept in one place instead of two. A missile in flight could tell its age by its tail, with no change to the game, but
  only for its first 6 ticks, and only while the tail is drawn that long. So the tick is kept.
- **`tw.burst.arc` and `tw.burst.soul` play each time a stone of a Stormcaller or a Hexer lands, with the splash.** The owner asks for a hitting sound for
  every tower and names these two forks. The sound map had tied the two sounds to other moments: `arc` to the lightning's jumps, a Storm Cloud's bolts and
  a discharge, `soul` to a branded enemy's burst as it dies. Those would leave most hits without a sound of their own: only a charged stone starts an
  Arc, and a brand bursts only at a death. In the first pilot those moments have no sound. In phase 11 the same two cues play
  there too, as the sound map has it: a default the owner may overrule (`../sound.md`, "What the owner decided").
- **The splash and the hit over it start in the same pulse, as two cues.** Each has its own gap and cap, so where a second Burst has just
  landed, the hit can be heard without its splash. A forked Burst makes three sounds a stone, all of them within the crowd's 12 voices.
- **A Burst's throw flies for at least 2 ticks**, so at normal and fast speed no throw falls between two pulses. At super fast it is silent by its tier.
  A fork bought while a stone flies or has just landed can give one sound too many. Accepted.
- **The Sniper's hit follows its shot by 2 ticks or a little more**, about 0.1 s at normal and 0.03 s at fast; at super fast the two begin
  together. A shot that was dodged, or whose target was gone, has no hit. A ricochet's landing is a hit as any other, 2 ticks after the first, and a Snap or a Long Shot has
  a cue of its own, in phase 11. The landed shots outlast a wave's end, so the hit that ends it is heard.
- **The Obelisk's field is heard only while an enemy is inside**, as the owner asks. `fight.inside` holds whom the field touched at the last tick,
  hidden enemies too. It is empty when nobody is in reach, when the stone is frozen and when the wave ends, so `holdsAnyone()` needs no rule of
  its own.
- **A missile's hit that a dodge turned away keeps no mark**, as `land` returns first.
- Lost for good, and accepted: the bullets still in the air on a wave's last tick. A spell cast on that tick is heard: its mark is no fight state.
- `MomentMemory` keeps a mark for 60 ticks: three seconds at normal, 0.18 s or about 11 pulses at super fast.

### Enemies

| Id | Reads | Number | Listed | Tier | Change |
|---|---|---|---|---|---|
| `en.death.small` | `fate() == KILLED`, `ticksSince(DEATH, T)`, `getRank()` below `ELITE` | its tick | 20 ticks | crowd, many | as is |
| `en.death.big` | the same, `ELITE` and above | its tick | 20 ticks | crowd, few | as is |
| `en.raincloud.burst` | the same, archetype `RAINCLOUD`, any rank | its tick | 20 ticks | crowd, few | as is |
| `en.raindrop.death` | the same, archetype `RAINDROP`, any rank | its tick | 20 ticks | crowd, many | as is |
| `en.gale.gust` | archetype `GALE`: `lastAbilityCast()`, family `SHOVE` | its `tick()` | 20 ticks | crowd, few | as is |

The source is the enemy's `id()`, which is never given twice (`EnemyRoster`). That "big" begins at Elite is a *start* value.

### The player's acts and the interface

| Id | Reads | Source | Number | Listed | Tier | Change |
|---|---|---|---|---|---|---|
| `ui.build` | a tower in `towers().all()` | its cell | - | while it stands | own act | as is |
| `ui.upgrade` | `upgrades().owned().size()`, when above 0 | its cell | that count | while it stands | own act | as is. A tier's own node is never owned (`UpgradeTree.isGranted`), so a tier is not taken for a purchase |
| `ui.tier` | `tierRise()`, once it has risen | its cell | `atTick()` | while the tower stands | announcement | as is: a tier opens by XP, not by a click |
| `ui.sell` | `towers().departed()` | its cell | `atSeconds()` in milliseconds | 3 s, the roster's own | own act | as is: `noteDepartures` has stamped it before the frame |
| `ui.refuse` | the payment: `EconomyListener.paymentRefused`, on either thread. A spell: `spells().bar()`, a slot's `refusals()` | game; the slot's `source().word()` | from the queue, not in the scene; that count | -; while the slot is there | own act | as is: `TowerDefense`, which hears the ledger already, calls a method of `GameSound`, and that puts `SoundRequest.Refused` into the queue. The payment sounds from phase 3 on, the spell from phase 7 |
| `ui.spell.ready.<spell>`, eleven cues | `spellCaster()`: `offer().spell()` picks the cue; `offer().readySince()`, when above 0. The cue says that the charge is full: where the spell cannot be cast just then (the tower is frozen, or its last cast is still at work) it sounds as the charge fills, and nothing sounds when the cast becomes possible | its cell | that tick | while the tower has it | announcement | as is |

- A purchase of several nodes in one click raises the count once: one sound.
- **One ready sound for each spell** (the owner: "different sound per spell, based on the spell lore"). Every spell the player casts is a term
  that its tower already offers, so the game needs no change: the table `SpellCues`, with eleven rows.

  | Tower | Its spells, each with a ready cue |
  |---|---|
  | Sniper | Long Shot |
  | Burst | Storm Cloud, Effigy |
  | Mortar | Air Strike |
  | Scorcher | Soul Hunt, Dragon's Flight, Whiteout |
  | Aerie | Eagles, Ice Shockwave |
  | Obelisk | Menhir |
  | Beacon | Lightfall |

- **Two different spells ready at once are both heard**, since each cue has its own gap and cap. Two towers ready with the same spell within the
  gap are one sound.
- A spell that casts itself, such as Snap Shot or Thunderstrike, is never announced as ready.
- **The level's own spells** are read apart from the towers': see "Round 7" below.
- **A ready spell is the tick its charge filled** (`AbilityCharge.readySince`), not the bar's count. So a tower that thaws is
  silent, since its tick is the old one. A charge that a wave starts with has no tick, and is silent.
- Building and selling a tower on one cell within one pulse would be missed. No hand does that.

## The rest The Storm Ridge can play: 46 more

Q16. **All are kept, shipped and listed:** 41 with phase 11, and five, made again in round 6, after phase 12: `tw.obelisk.rune`,
`en.shield.break`, `loop.jam`, `loop.enemy.aura`, `loop.zone.tar`. What each was to read is in `cue_sources_rest.md` (a study note in the
same archive), written before the code; where the code reads otherwise, this section holds.

| Tier | Ids |
|---|---|
| Own act (the player's spells) | `sp.longshot.shot`, `sp.stormcloud`, `sp.effigy`, `sp.airstrike`, `sp.soulhunt`, `sp.dragonflight`, `sp.whiteout`, `sp.eagles`, `sp.menhir` |
| Announcement | `tw.stopped` |
| Crowd, every few seconds | `tw.sniper.ricochet`, `tw.sniper.execute`, `tw.sniper.snap`, `tw.aerie.release`, `tw.burst.doombite`, `tw.shatter`, `tw.scorcher.leap`, `tw.obelisk.knell`, `tw.obelisk.yesterday`, `sp.shockwave`, `sp.hex`, `sp.whiteout.roar`, `sp.menhir.end`, `en.split`, `en.call`, `en.dodge`, `en.cast`, `tw.obelisk.rune`, `en.shield.break` |
| Loop | `sp.longshot.aim`, `loop.stormcloud`, `loop.scorcher.frost`, `loop.zone.fire`, `loop.zone.frost`, `loop.zone.fallout`, `loop.zone.flare`, `loop.blind`, `loop.zone.heal`, `loop.zone.haste`, `loop.zone.tar`, `loop.jam`, `loop.enemy.aura` |

- **A player's cast is kept once, and heard from there.** `AbilityBars.payForPlayerCast` is the one place a player's spell is paid for (the Checkstyle rule `castPayment` keeps the charge's own
  payment, `AbilityCharge.payCast`, to that class): it spends the charge and keeps a `CastMark` (the spell's `Term`, where the board first shows the cast, the tick) by `MomentMemory`. `Tower`
  hands it out (`lastPlayerCast`), and `TowerActSoundings` lists it once, by the cast cue of the spell's row in `SpellCues`. The own acts
  above, but for `sp.menhir`, and the first set's `sp.lightfall` are read so; a Long Shot pays, and so sounds, as its shot fires. The bars are not renewed by a
  wave, so **a cast on its wave's last tick is heard**. Reading a cast from what the spell made (a cloud, a hold, a plane, a stone) was
  built first and failed three reviews: the wave's end drops what was made before any pulse sees it. **`sp.menhir` is the exception:** its
  stone falls before it strikes, so `ObeliskSoundings` reads the landing from the stone, and one that the wave's end takes out of the
  air is silent.
- **What a spell does later is read in its kind's reader:** the aim's and the cloud's loops, `tw.scorcher.leap`, `sp.whiteout.roar`,
  `sp.menhir.end`. `sp.hex` and `sp.shockwave` are casts the tower makes in its own turn, read from the Burst's own last cast and its bolts; that last cast
  is a kept mark too (`BurstCasts`), so a Hex thrown on a wave's last tick is heard and its pose plays out.
- **One kept tick more in the game:** `tw.aerie.release`, kept in `AerieTower.act` where it calls `release` (`ticksSinceReleased`).
  `ticksSinceStirred` does not serve, since it also counts spells and the Alarm. A second is `tw.obelisk.rune`'s:
  `RuneStriker.strikeDue` says whether the rune struck and `ObeliskTower` keeps the tick. A knell's strikes are not counted, since the
  knell has its own sound. It sounds from the stone, though the rune may go off under a shadow or at a Menhir.
- **`loop.jam`** stands for each enemy that jams towers and for the jamming field on the ground; Thunder's jamming is `boss.thunder.rumble`
  (`EnemyVoices.jamsAloud`). **`loop.enemy.aura`** stands for each enemy that works on its allies near it, whichever aura the board rings.
  Daylight silences both, as it takes the aura.
- **`en.shield.break`** is a shield broken by a hit, never one whose time ran out.
- **Five more marks are kept past a wave's end** (Q21): those of `tw.burst.doombite` and `loop.backlash` (`BurstHexes`), `tw.shatter`
  (`ShatterBurst`, with `AerieIce` and `ScorcherIce`) and `tw.obelisk.knell` (`ObeliskTower`, whose
  `ticksSinceKnell` answers an `OptionalInt`). Each is forgotten by `MomentMemory`'s time; the board draws each by a shorter length of its own.
- **`tw.burst.arc` also reads the bolts of the kinds `ARC` and `CLOUD`.** A Static discharge and a Soulbrand burst are not heard as such:
  a spirit flies home from every stone, so nothing the game keeps tells them from a stone (`TODO.md`).
- **`tw.shatter`** is listed by `ShatterSoundings`, which the Aerie's and the Scorcher's reader ask with their tower's marks.
- **The ground has a reader, `ZoneSoundings`:** a row of `ZoneLoops` a kind; one entry a kind while a zone of it `isBurning()`, at the mean place of those
  zones, from `SoundSource.game()`. Ground is listed from the tick it is laid, up to 6 ticks before the board draws it in place of its
  blast: accepted, since the blast shows where it lies.
- **`tw.stopped`:** one entry a tower while it is frozen, or, while a wave is out, jammed or blinded: a field that fades after a wave's end
  hinders its towers once more, which is no news. An aura's edge can flicker it; the tier's gap and its one voice answer that.
- **`tw.obelisk.yesterday`** sounds once for each day that runs backward, numbered by the tick the day began (`SunClock.ticksIntoDay` over
  `WaveClock.tickOfWave`). That an enemy was set back is not told: it would need one more mark, and the day is what the board shows.
- **The Obelisk's turning shadow is silent**, its strikes too (the owner, 2026-12-25).
- **The enemies' four** are rows of `EnemyVoices`, whose every voice casts as most do unless its row says otherwise: `en.call` for a summon
  cast in life, `en.split` for one its death sets off, `en.cast` while it winds a cast up (no number: two wind-ups with no tick between
  sound once), and `en.dodge`. The twins cast in silence here, the Gale has only its gust, the Raincloud's burst tells what its death
  sets off. All four stand behind `EnemySoundings.isShown`.
- `tw.sniper.ricochet` sounds as the bullet glances off, where the hop begins; the landing is `tw.sniper.hit` (the owner, 2026-12-25).
- An own act of this table is a cast that a tick has already landed: a pause cannot delay it further.

**A cue with no stamp anywhere** gets one more kept mark by `MomentMemory`, in the class that makes it happen, never a call to sound.

## Round 7: every boss, the Rift's spells, and three that changed

| Id | Reads | Source | Number | Listed | Tier |
|---|---|---|---|---|---|
| `boss.phase` | a living body of a boss's own fight with `phase().turnShare()` below 1: the standstill itself | game, since the pieces of one boss share a standstill | its `PHASE_BEGAN` tick | while the game stands still | always |
| `boss.down` | a body of a boss's own fight, `KILLED`, whose fight does not go on in others | the body | its `DEATH` tick | while it is listed | always |
| `sp.morale` | `spells().moraleMarks()` | the enemy or the tower | the mark's `from()` | while it holds | own act |
| `sp.breach` | `spells().breaches()` | game | the mark's `from()` | until half a second after they are back | own act |
| `sp.breach.return` | the same mark once `until()` has come, if it took anyone; placed where the first walks in | game | `until()` | half a second | crowd, few |
| `ui.spell.ready.breach` | the Breach's slot on the bar, once it is not `LOCKED` | the slot | - | from then on | announce |
| `tw.resumed` | `Tower.ticksSinceHeld`, once the tower has been free for 0.2 s | the tower | the last tick it was held | a second | announce |
| `loop.iceshockwave` | `spellMarks().rings()` | the tower | - | while a ring grows, past the wave's end too | loop |
| `loop.backlash` | a Burst's `recentBacklashStrikes()` of the last second | the tower | - | while they come | loop |

- **The two bosses' sounds go by the fight, never by the rank**, which the bodies a boss calls take from it. The twins have their own reader.
  A phase that begins in play is silent. `boss.down` takes the place of `en.death.big`: `BossSoundings.endsAFight` is asked by both readers,
  so it is never both and never neither. The Colossus keeps the big death, since the Core rises from it.
- **`boss.come` was refused:** every boss is to have an entrance of its own, by its lore. So the arrival is silent until each has its own,
  and `boss.down` was kept with the same wish.
- **A half of a boss that breaks apart is unborn until the break**, so there `boss.phase` begins in the middle of the standstill.
- **Morale has no ready sound:** it would come with nearly every wave's clear. The Breach's is told once a level, as the level opens it, and not with each
  round that renews it.
- **`tw.resumed` also ends a stop that the wave's end ends.** What holds a tower between two waves is no news, and neither is its end: so ice that
  outlasts the wave thaws unheard. The 0.2 s keep an
  aura's edge from telling it again and again.
- **The two loops took the place of `sp.iceshockwave` and `tw.burst.backlash`**, which were over long before what they told of, or came many times a second.
  A loop has one voice a kind, so a second Ice Shockwave cast while a ring still grows adds no sound of its own: accepted.
