# Sound plan: what each sound reads

Part of [`../sound.md`](../sound.md). The facts behind the table, with file and line, are in
[`cue_sources.md`](../../features/sound/study/cue_sources.md); what each sound must say is in
[`first-set.md`](../../features/sound/first-set.md), section 5.

## How a row works

- **T** is the tick of the pulse. A stamp is turned into the tick itself: `T - ticksSince(...)`. That number stands still
  in a pause, and is higher for the next happening.
- **Source** is whose it is. One entry for each cue and source: the newest mark only.
- **Listed** is how long the entry stays: *20 ticks* for the crowd, *while* for a state, *until* for what stands.
- **mob** is `EnemyMob.accept(EnemyMobVisitor.AS_DEFINED)` over `world.enemies().getEnemies()`, skipping whoever is
  `isInactive()` or `appearance().phase().isUnborn()`. **A twin** is a mob of archetype `THUNDER` or `LIGHTNING`.
- **across** is the place's x over `BoardGeometry.pixelWidth()`; 0.5 for what has no place.
- A twin's death sounds as `boss.*` and never as `en.*`. A Raincloud's and a Raindrop's have rows of their own.

```mermaid
flowchart TD
    pulse[GamePulse: game, tick, RoundSight, mood] --> b[SoundSceneBuilder]
    b --> t[TowerSoundings: one look at each tower]
    b --> e[EnemySoundings: one look at each enemy]
    b --> w[TwinsSoundings: only when a twin is listed]
    b --> r[RoundSoundings: clock, lives, bar, outcome]
    b --> s[SituationReader]
    t --> scene[(SoundScene)]
    e --> scene
    w --> scene
    r --> scene
    s --> scene
```

`GamePulse(int game, int time, RoundSight round, BoardMood mood)` and `RoundSight(LevelOutcome outcome, int round, int
bonusesPaid)`, both new, carry what `td.sound` cannot reach. `GameSound` fills them from `GameEngine.outcome()`,
`getCurrentWaveIndex()` and `round().bonusesPaid().size()`, and from the frame's `dark().mood()`.

After a loss only the rows marked ● are built, and the place's loops.

## The 41 sounds

"As is": the game needs no change. 34 rows are; the other 7 name their change.

### Ambience and signals

| Id | Reads | Source | Number | Listed | Tier | Change |
|---|---|---|---|---|---|---|
| `amb.rain` ● | `ground().motif() == RAIN`, and the pulse's `mood().groundOpened()` false | 0 | 0 | while | loop | as is |
| `amb.wind` ● | the same motif, washed or not | 0 | 0 | while | loop | as is; wind exists in sound only (Q11) |
| `amb.thunder.far` | the same motif, and no twin alive or in the round | 0 | 0 | while | scattered | as is; when it falls is the mixer's (`mix.md`) |
| `sig.wave.start` | `waves().clock()`: `out()` | 0 | `started()` | while the wave is out | announcement | as is |
| `sig.wave.clear` | `clock()`: not `out()`, `endTick() > 0`, outcome `PLAYING` | 0 | `started()` | until the next wave | announcement | as is |
| `sig.bonus` | `RoundSight.bonusesPaid` above 0 | 0 | that count | always | announcement | as is |
| `sig.life.lost` ● | mob with `fate() == LEAKED`, `ticksSince(DEATH, T)` | `id()` | its tick | until the next wave | always | as is |
| `sig.life.last` ● | `economy().state().lives() == 1` | 0 | 0 | while | always | as is |
| `sig.victory` | outcome `WON` | 0 | 0 | while | always | as is |
| `sig.defeat` ● | outcome `LOST` | 0 | 0 | while | always | as is |

- A wave started again zeroes `endTick` and is another `game`, so it is never taken for a cleared one.
- The dev panel's skip and jump end a wave too, and sound as a clear. Accepted.

### The twins

| Id | Reads | Source | Number | Listed | Tier | Change |
|---|---|---|---|---|---|---|
| `boss.arrive` | a living twin with no `caller()` | `id()` | 0 | while it lives | always | as is. It sounds for each: the Lightning enters later |
| `boss.thunder.rumble` | a `THUNDER` with `validTarget()`, `definition().disruption()` present, not `inDaylight()` | `id()` | 0 | while | loop | as is |
| `boss.thunder.clap` | the `THUNDER`'s `moments().lastAbilityCast()`, family `HEX` | `id()` | its `tick()` | while it lives | always | as is |
| `boss.lightning.sprint` | the `LIGHTNING`'s `lastAbilityCast()`, family `BOON` | `id()` | its `tick()` | 20 ticks | crowd | as is |
| `boss.twin.falls` | the survivor's `mechanic(MobKinCallBack.class)` with `rising()` present; `ticksSince(KIN_FELL, T)` | the survivor's `id()` | its tick | while rising | always | as is. Placed where the other fell |
| `boss.bond.count` | the same, and `phaseTurn()` not on: `(int) (waited(BOND) × 10) + 1` | the survivor's `id()` | 1 to 10 | while rising | always | as is. The number picks the take, in order |
| `boss.reborn` | a living twin with a `caller()` | `id()` | 0 | while it lives | always | as is |
| `boss.end` | every twin listed is dead, two at least, none `LEAKED` | the newest dead one's `id()` | its `DEATH` tick | until the next wave | always | as is |

- **After a rebirth a fall has no sound of its own.** The music's voice falls away (`first-set.md`, the table).
- A survivor that is frozen as its kin falls takes its standstill later. `boss.twin.falls` comes with the fall all the
  same, and the count waits.
- At super fast the ten pulses are 60 ms apart, below their least gap: about three are heard.

### Towers and spells

| Id | Reads, through `TowerVisitor` | Number | Listed | Tier | Change |
|---|---|---|---|---|---|
| `tw.sniper.shot` | the newest `firedAt()` in `bulletsInFlight()`, and in `recentShots()` those with an empty `hop()` | that tick | 20 ticks | crowd, few | as is |
| `tw.burst.throw` | the newest `flight().firedAt()` in `scene().stonesInFlight()` | that tick | while it flies | crowd, many | as is |
| `tw.burst.splash` | the last of `scene().recentBlasts()` | its `tick()` | 20 ticks | crowd, many | `BurstBlasts.endFight` keeps the blasts |
| `tw.mortar.launch` | `scene().ticksSinceFired(T, 20)` | the shot's tick | 20 ticks | crowd, few | as is |
| `tw.mortar.blast` | the last of `scene().getBlastMarks()` | `startedAtTick()` | 20 ticks | crowd, few | as is |
| `tw.scorcher.flame` | `isStreaming()` | 0 | while | loop | as is: the loop's end sound plays when the entry is gone, so a wave's end needs no stamp |
| `tw.aerie.launch` | the youngest `MissileProjectile` in `projectiles().getProjectiles()` from this tower's centre (`homeX()`, `homeY()`) | `T - ticksAlive()` | 20 ticks | crowd, many | new accessor `ticksAlive()` |
| `tw.aerie.hit` | the last of a new `recentHits()` | its tick | 20 ticks | crowd, many | `AerieImpact.land` keeps a mark of place and tick |
| `tw.obelisk.field` | a new `holdsAnyone()` | 0 | while | loop | an accessor over `fight.inside` |
| `sp.thunderstrike` | the last of `scene().recentBolts()` with kind `THUNDERSTRIKE` | its `tick()` | 20 ticks | announcement | `BurstLightning.endFight` keeps the bolts |
| `sp.lightfall` | `lightfall().thrown()`, once `T` has reached its `landedAt()` | `landedAt()` | while it stands | announcement | as is |

- The source of every row is the tower's cell. The place is the tower's own, and the mark's for a blast, a hit or a bolt.
- **A missile's hit that a dodge turned away keeps no mark**, as `land` returns first.
- Lost for good, and accepted: a Lightfall thrown on a wave's last tick, and the bullets still in the air then.
- The projectiles are walked once and grouped by tower, not once a tower.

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
| `ui.build` | a tower in `towers().all()` | its cell | 0 | while it stands | own act | as is |
| `ui.upgrade` | `upgrades().owned().size()`, when above 0 | its cell | that count | while it stands | own act | as is. A tier's own node is never owned (`UpgradeTree.isGranted`), so a tier is not taken for a purchase |
| `ui.tier` | `tierRise()` | its cell | `atTick()` | 20 ticks | announcement | as is: a tier opens by XP, not by a click |
| `ui.sell` | `towers().departed()` | its cell | `atSeconds()` in milliseconds | 3 s, the roster's own | own act | as is: `noteDepartures` has stamped it before the frame |
| `ui.refuse` | the payment: `EconomyListener.paymentRefused`, on either thread. A spell: `spells().bar()`, a slot's `refusals()` | 0; the slot's `source().key()` | queue; that count | -; always | own act | `GameSound` listens to the ledger |
| `ui.spell.ready` | `spells().bar()`, a slot's `ready()`, when above 0 | the slot's `source().key()` | that count | while | announcement | as is |
| `ui.click` | an `ActionListener` on every button | 0 | queue | - | own act | `ClickSounds` (T5) |

- A purchase of several nodes in one click raises the count once: one sound.
- A spell cast lowers `ready()`, which is silent, and its next charge raises it again.
- Building and selling a tower on one cell within one pulse would be missed. No hand does that.

## Growing past 41

With Q16's ⭐ about 53 rows follow. A row needs a stamp or a state that says it. Where the code has none, the change is one
more kept mark by `MomentMemory`, in the class that makes it happen, never a call to sound.
