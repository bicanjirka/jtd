# Quality work: `td.enemy`

> **Finished on 2026-11-29 (tag `quality-done`); a record of that work, not today's state.** The rules that bind are in the root `CLAUDE.md`,
> `docs/DESIGN.md` and `checkstyle.xml`; what is still open is in `TODO.md`. `checkstyle-debts.xml`, cited here with lines, is empty since.

## Open (2026-11-29, after the run)

Every phase was carried out. Two lines its "Done" asks for are still in `checkstyle-debts.xml`: `DefinedEnemyMob` `fileLength` (683 of 600) and `fanOut` (41 of 30); `TODO.md` says what pays them. The mob composes thirteen parts and answers 26 interface methods, plus read forwarders only the frame builders call: a part answering the interpolated pose would take those out. Also open: `DisruptionAura.radius` is still pixels (about twenty sites); one retime method on `Effect` would let `EffectAdmission` make one call.

For one agent. Read [`README.md`](README.md) §6 (the contract) first; it applies to every phase here.

**Scope:** `td.enemy`: 113 files, 7,800 lines, 316 tests in 4,900 lines.
**Starts after:** [`effect.md`](effect.md): both edit how a mob admits an effect.
**Read first:** `td/enemy/CLAUDE.md`, `td/effect/CLAUDE.md`, `td/stat/CLAUDE.md`, ADRs 0004, 0008, 0015, 0021.
**Harness:** every phase touches per-tick code. A mob that is not observed must cost nothing more than today.

## What is wrong

### `DefinedEnemyMob` forwards what its parts already answer

1,229 lines, 130 methods, 70 collaborating types. It composes `PathMotion`, `MobMoments`, `MobHealth` and
`ActiveEffects`, as `td/enemy/CLAUDE.md` asks, and then re-exports each part method by method. `DESIGN.md` §3
calls that a middle man: "when callers need many queries of a part, hand out a read-only view of that part".

| Block | Lines | What it is |
|---|---|---|
| Moments | 926-992 | eleven `ticksSince*` and `record*` methods that forward to `MobMoments`, read by `EnemyFrameBuilder` |
| Observation | 195-253 | nine methods for the dev panel's trace |
| Motion | 329-437 | position, facing, progression, `jumpToDistance`, `shoveAlong`, `rewind` |
| Admitting an effect | 515-626 | immunity, tenacity scaling, the freeze meter, Backlash turning heals and shields, retiming: 110 lines of rules |
| Being hit | 798-917 | `takeHit`, `land`, `reportHit`, `kill`, `discharge`, `spendMark` |
| The tick | 994-1215 | regeneration, crumble, spawn delay, effects, allies nearby, the walk's end, abilities |

The effect-admission block is a rule set with its own reasons to change (a new immunity, a new scaling) and is
described in six sentences of `td/enemy/CLAUDE.md` because the code does not show it as one thing.

### Five wide interfaces

| Interface | Methods | Consumers |
|---|---|---|
| `HitReceiver` | 24 (capped) | hits, effects, hit bonuses, procs, zones |
| `EnemyTarget` | 12 | targeting, turrets, projectiles |
| `EnemyMob` | 12 (plus what it extends) | rosters, frame builders, the inspector |
| `AbilityContext` | 12 | every ability action and trigger |
| `EnemyWalk` | 6 | the economy, the awarder |

`FakeEnemyMob` in `td.fixtures` is 540 lines and 81 public methods because of them: a fake as wide as the real
thing re-implements it (`DESIGN.md` §6, Liskov).

### `Affix` is 541 lines of per-rank switches

75 methods, seven `switch` blocks. An affix is content: by `DESIGN.md` §9 its numbers are a row per affix and
rank, read by general code. `TODO.md`, "Affix numbers are unbalanced placeholders", will tune every one of them;
a table makes that an edit of rows.

### Ability radii are in pixels (`TODO.md`)

`RadiusTarget`, what a cast reaches and the aura ring are pixels; zones, towers and every text speak in cells.

### Smaller

- Two `default` arms in switches over sealed types: `AbilityState`, `MobTotals` (`checkstyle-debts.xml`).
- `MobAbilityContext` returns `null` twice (lines 164, 204) outside the one place `null` is allowed.
- 11 `isPresent`/`get` pairs (`DefinedEnemyMob` 4, `EffectDiff` 2, `PathMotion` 2).
- 10 null checks on the package's own state (`EffectDiff` 3, `EnemyCatalog` 2, `EnemySelection` 2).
- `EnemyCatalog` imports `td.wave.WaveScript`: the one edge from `enemy` to `wave`. Find what it needs (a parsed
  script to check a spawn chain?) and whether the wave side should ask instead.
- The visitor is used as a cast in `DevControls`, `RunRecorder` and `TowerWorkTally` to reach
  `DefinedEnemyMob` (`TODO.md`, "`EnemyMob`/`Tower`/`Projectile` use Visitor"). With one concrete mob, a visitor
  with one visit method is the row "Nothing: call the class" in `DESIGN.md` §6.

## Target shape

- `DefinedEnemyMob` owns the tick and the order of its parts and little else: it hands out read-only views
  (`moments()`, `motion()`) where a consumer reads many queries of one part.
- Effect admission is one unit, testable on values: an incoming effect, the mob's traits, tenacity and freeze
  state in, the effect to apply (or none, or a strike) out.
- No interface over five methods that grew by accretion.

## Phases

### Phase 1. Close what is one edit away

1. `AbilityState` and `MobTotals`: list the sealed cases, or move the behaviour to the variant. Delete both
   `sealedSwitchDefault` lines.
2. `MobAbilityContext`: the two `null` returns become `Optional` or the absent value of their type.
3. The `isPresent`/`get` pairs and the null checks on own state.
4. `EnemyCatalog -> WaveScript`: cut it if a query can replace it, then add `<disallow pkg="td.wave"/>` to
   `enemy` in `checkstyle-imports.xml`; if the rules of the game need the edge, say which in a comment there.

### Phase 2. Effect admission as one unit

Extract lines 515-626 into a package-private class (`EffectAdmission`, or what the one-sentence test names):

- pure where it can be: it decides from values (the incoming `Effect`, the resolved traits, tenacity from the
  sheet, the `FreezeMeter`'s state, whether `BACKLASH` is on) and returns what to do: apply this effect, apply
  nothing, or strike for this much instead of healing or shielding (a small sealed result);
- `DefinedEnemyMob.applyEffect` applies the result: `DESIGN.md` §7, compute then apply;
- the existing tests in `DefinedEnemyMobEffectTest` stay as the proof; new tests on values go beside the new
  class only for cases the mob-level tests cannot reach cheaply.

Then delete from `td/enemy/CLAUDE.md` the sentences the class now states in code (the `applyEffect` bullet's
order of scaling, the Backlash exception), keeping one line that says where the rule lives.

### Phase 3. Views instead of forwarding, and the interfaces

1. With the IDE's call analysis, tabulate method by consumer for `HitReceiver`, `EnemyTarget`, `EnemyMob` and
   `AbilityContext`. Table in the commit body.
2. Moments: `EnemyFrameBuilder` and the triggers read a `MobMoments` view (`OptionalInt` answers, the window
   argument kept: `td/ui/CLAUDE.md`, "A query the frame build makes for every kind of every enemy takes its
   window"). The eleven forwarders go. Harness: this is the hottest read in the frame build.
3. `HitReceiver`: split along the table. Expect: what a hit does (`takeHit`, `doDamage`), what an effect does
   (`applyEffect`, `activeEffect`, `effectStacks`, `clearEffects`), what a hit bonus reads (health fraction,
   has-effect, rank). Lower the limit in `checkstyle.xml` with each commit; at five or fewer, delete the limit,
   the debts line and the `TODO.md` entry.
4. `EnemyTarget`, `EnemyMob`, `AbilityContext`: the same, where the table shows separate consumers. Where it
   shows one consumer using all twelve, the width is honest: leave the debts line and say so in the commit.
5. `FakeEnemyMob` shrinks with every split: a test takes the narrow interface and a narrow fake.
   Coordinate with `tests.md` phase 3.

### Phase 4. The rest of `DefinedEnemyMob`

- Observation (195-253) into the `MobObserver` side: the mob holds one observer and reports to it; the dev
  panel's queries go through `EnemyObservation`.
- Regeneration, crumble and healing (1046-1118) into `MobHealth`, which already owns the carried fraction.
- Stop when each remaining block passes the one-sentence test. By then the file is under the length limit
  and knows fewer than thirty types (it knows 70 today); delete its `fileLength` and `fanOut` lines.

### Phase 5. Affixes as rows

One row per affix: its term, what it adds per rank (a small record of numbers), how it measures itself
(`AffixContext`). The seven switches become lookups; an affix with its own maths keeps a method. No number
changes: `EnemyPowerReport` before and after must be identical (`jtd-balance-tools` skill), which is the proof
for this phase.

### Phase 6. Radii in cells

`TODO.md`'s entry is the plan: `RadiusTarget` takes cells and converts once where the mob measures distance;
the compiler finds every call site in `td.enemy` and `td.level`. `EnemyPowerReport` and `WavePowerReport`
identical before and after. Hand-off to `content.md` for the level classes' call sites if that agent is active;
otherwise change them here (they are argument edits).

### Phase 7. Rule file

Triage `td/enemy/CLAUDE.md` (contract step 5). Expect: "Movement and damage" and the death-moment bullets become
Javadoc on `PathMotion`, `HitResolution` and `MobMoments`; the content sentences (the Walker as the weight
every enemy is measured against, the Courier and the Mite, the Warden's Drones) move to `docs/BALANCE.md` and
`docs/CONTENT.md`; "Adding a `BodyArchetype`" stays.

## Hand-offs

- `ui.md`: `EnemyFrameBuilder` reads the moments view (phase 3.2).
- `tower.md`: hit bonuses and procs take the narrowed `HitReceiver` parts (phase 3.3).
- `engine.md`, `balance.md`: the three visitor-as-cast sites, once the visitor question is decided in
  `tests.md`.

## Done

`DefinedEnemyMob`, `AbilityState`, `MobTotals` and the interfaces that could be split gone from
`checkstyle-debts.xml`; `HitReceiver`'s limit gone; two `TODO.md` entries deleted; the balance sheets
unchanged; harness within budget, numbers in the last commit.
