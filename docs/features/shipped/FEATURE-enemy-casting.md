# Feature Request: Enemy casting

**Status: implemented.**

## Summary

Enemy abilities stop being invisible, instant events. An ability can take time to cast: during the wind-up a cast
bar fills under the enemy's health bar. Some casts make the enemy stand still while it casts, because the spell
needs it to focus. A Freeze, Daze or Silence that lands during the wind-up breaks the cast. Every ability, instant
or not, shows the moment it takes effect. This gives the player a window to read what an enemy is about to do,
and a reason to stop it.

## Current state (what exists today)

- An ability is a trigger and an action (`td.enemy.Ability`, `AbilityTrigger`, `AbilityAction`). It fires on the
  tick its trigger holds (`AbilityEvaluator.shouldFire` → `execute`), evaluated each tick in definition order by
  `MobAbilities`. There is no wind-up, and nothing ties an enemy's movement to its abilities.
- Built-in content holds about 60 abilities. By trigger: 28 health-threshold, 24 periodic, 15 on death, 7 on dodge,
  6 once, 5 on first damage taken, 4 time since last hit, 1 on crit taken, 1 kin fallen. By action: apply an effect,
  spawn enemies, leave a zone, shove allies, rewind.
- Freeze, Daze and Silence keep abilities from firing at all. `DefinedEnemyMob.tick` skips evaluation while
  `isSilenced()`, which also covers being stopped, so a periodic countdown pauses. GAMEPLAY.md words it as "keeps its
  abilities from firing". The Keeper of Hours and the Timekeeper are already written around "stop it casting".
- Visuals of a cast today: an `AbilityCast` (kind, radius, tick) recorded on the caster drives a short ring
  (`EnemyFrameBuilder.pulses` → `EffectPulseDraw`). Only effect casts, shoves and rewinds record one. A spawned enemy
  gets an arrival burst. A zone just appears. A blind or jam put on towers shows nothing at the caster.
- Enemy bars: `EnemyFrameBuilder.bars` stacks the shield bar and the health bar under the body
  (`EnemyBarsDraw`, painted by `EnemyMarkPainter.paintEnemyBars`). The health bar shows only once hurt or shielded.
- Observe already logs a cast (`MobEvent.Cast`, `MobEvent.ZoneLeft`, written as `CAST ...`).
- Slows and speed: the Obelisk's field puts `DRAGGED` on enemies, deeper with Toll and with the Burden stone.
  `HASTENED` doubles move speed. Neither touches abilities.
- The enemy sheet and hover list each ability as `AbilityEntry` (term and text, `AbilityText`).
- `TODO.md` ("Thirteen files still owe a Checkstyle rule") schedules `td.enemy.DefinedEnemyMob` to be split "with
  the next enemy feature" and `td.ui.enemy.EnemyFrameBuilder` "with the next change to how an enemy is drawn". This
  feature is both.

## What this feature adds

**Cast kinds.** Every ability has one of three:
- **Instant**: fires the tick its trigger holds, as today.
- **Cast**: a wind-up, then the effect; the enemy keeps walking.
- **Focused cast**: a wind-up during which the enemy stands where it is on the path, then the effect; it walks on
  after the release.

Rules every cast keeps:
- A reactive trigger (on death, on dodge, on a crit taken, on first damage taken) is always instant.
- An enemy casts one ability at a time. A trigger that holds mid-cast waits its turn and fires after the current cast
  ends.
- An enemy that dies mid-cast loses the cast.

**Interrupts.**
- A Freeze, Daze or Silence that lands during a wind-up breaks it, and the cast is lost. A periodic ability then waits
  a full interval again. A one-time ability (a threshold shield, a one-off call) starts its wind-up over once the enemy
  is free, so a boss's signature move is delayed, never erased.
- A hit can break a cast. This is a mechanic only: no tower uses it in this feature. It exists so an upgrade node can
  adopt it later.

**Cast speed.**
- A wind-up can be slowed and sped up.
- The Obelisk's field drag slows a wind-up as it slows walking, so a deeper drag stretches it further.
- Hasten speeds a wind-up up.
- No other slow (Chill and the rest) touches casting in this feature.

**Visuals.**
- **Cast bar:** a row under the health bar (and under the shield bar when there is one), in the bar stack's style.
  It fills over the wind-up in the cast's family colour, with the ability's mark at its end. It flashes when the
  cast releases, and turns to a warning colour and drains when the cast is broken. The bar shows while casting even
  on an unhurt enemy.
- **Focused cast:** the bar has a look of its own, and the enemy stands still. Nothing else is added on the board.
- **Release:** every ability, instant ones included, shows the moment it takes effect, styled by family: heal,
  shield or ward, summon, zone, shove, rewind, and a debuff put on towers (blind, jam). This closes today's gaps.
  The flourish stays within the paint budget.

**Information.**
- The ability text in the enemy sheet and hover says the cast time and whether the enemy stands to cast.
- The texts of the Obelisk's drag and of Hasten say what they do to casting.
- `docs/GAMEPLAY.md` gains the casting rules; its Freeze, Daze and Silence rows say they break a cast.
- Observe traces log a cast's start, its interruption (and by what) and its release.

**Content.** One rule over every built-in ability, then a balance rerun:
- Reactive triggers stay instant.
- Summons (calls of escorts, spawnlings) and a boss's signature moves (Rewind, Gust, Bond, reforging) are focused
  casts.
- Area heals, shields, auras-by-cast and debuffs on towers are casts on the move.
- A self panic-shield or self-heal gets a short cast.
- Wind-up lengths are content numbers, authored per ability and judged by `EnemyPowerReport` and `WavePowerReport`.

**Out of scope.**
- A tower or upgrade node that interrupts casts by hitting (a feature idea in `TODO.md`).
- Casts that grow shorter with rank (a feature idea).
- Chill or any slow other than the Obelisk's drag affecting casts.
- Channelled abilities whose effect lasts only while the enemy keeps casting.

## Interconnections

- **Late-game balance / the Obelisk retune** (memory: late-game balance journal; the Obelisk is the one tower not yet
  retuned): cast slow adds to the Obelisk's worth, and the retune should weigh it.
- **Balance after the next-gen towers** (`FEATURE-balance-after-next-gen-towers.md`): enemy power shifts with this
  feature, and that pass measures against it.
- **Call-to-arms banner** (TODO feature idea): a banner for coming reinforcements would read a summon's cast.
- **The bosses' ability numbers are only estimated** (TODO): wind-ups change what those numbers are worth.

## Constraints and open risks

- **Determinism:** the order in which abilities fire reaches the shared random. Queued casts, interrupts and retries
  must keep a fixed order, and a save must restore a cast in progress, or deliberately drop it.
- **Power shifts:** a focused cast costs the enemy time on the path, and a wind-up delays every heal and shield. Both
  weaken enemies; interrupts weaken them more. The rule-based pass must be followed by the enemy and wave power
  reports. The boss numbers are only estimated today.
- **Freeze, Daze and Silence wording changes:** they now break a cast as well as pause the timers. The documented
  rules and the effect texts must agree.
- **A one-time cast retried after an interrupt** must never fire twice, and never be lost for good.
- **Focused casts and standing ground:** a standing enemy stays inside zones and fields longer (frost ground's freeze,
  the Obelisk's Toll). That synergy is intended, but it shows up in the numbers.
- **Mortar Strider and any walk that isn't a plain path walk** must honour standing still.
- **The engine is headless:** the cast state crosses to the frame build as published values, like `AbilityCast` today.
  An unobserved mob must cost nothing extra (`td.enemy/CLAUDE.md`).
- **Performance budget:** a bar row and release flourishes on a full board stay inside the frame-build and paint
  budgets (`td.PerformanceHarness`).
- **Checkstyle debts:** `DefinedEnemyMob` and `EnemyFrameBuilder` are scheduled to be split with this kind of change.
  `checkstyle-debts.xml` only shrinks.
- **UI uniformity:** the cast bar and its colours look the same on every OS and zoom.

## Decisions made

- The three cast kinds are instant, cast (walking) and focused cast (standing).
- A broken cast is lost. A periodic one waits a full interval; a one-time one restarts its wind-up once free.
- Freeze, Daze and Silence break a cast. Breaking by a hit exists as a mechanic, with no tower using it yet.
- Cast speed can be changed: the Obelisk's drag slows wind-ups and Hasten speeds them. No other slow does.
- The telegraph is a cast bar under the health bar. The alternatives were a ground rune growing to the ability's
  reach, and a clock sweep: both were mocked and rejected.
- A focused cast is told apart by its bar's look only; the stopped body is the other tell.
- Every ability gets a release flourish by family, instant ones included.
- Content gets a rule-based pass over every built-in ability, followed by a balance rerun.
- Reactive triggers are always instant. One cast at a time, others wait. Death mid-cast loses it.

## Open questions

None left. As built:

- The cast bar takes its family's colour, the colour of what that family does on the board (a heal's green, a
  ward's shield blue). Past its end, a hollow diamond marks a cast on the move and a filled one a cast that stands.
- A save is taken only between rounds, so there is no mid-cast save to restore.
- Wind-ups by rule: reactions stay instant. Summons, a rewind of the caster's own health and a boss's signature move
  stand the enemy still. Shields, heals and boosts are cast on the move: a support that stood still would be left
  behind by the allies it serves.
