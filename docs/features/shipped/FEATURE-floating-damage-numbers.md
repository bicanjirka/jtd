# Feature Request: Floating damage numbers

**Status: implemented** (2026-12-27). The numbers, the counters, the switch and the kept choice were built on Dec 7 2026. The
density review the request left open was handed to Claude, who measured it on real rounds: "The density review" holds its outcome
and wins over anything said earlier in this document. The dev panel's section is gone; the knobs stay (`docs/TOOLING.md`,
`-Djtd.numbers`).

Status marks: ✅ settled, ❌ dropped.

## Summary

Each hit shows its damage as a number that pops up on the board over the enemy it hit, in the style of World of
Warcraft. Damage over time shows as one number that keeps counting up while it ticks, in the style of League of
Legends. Players can see what their towers actually deal against armor, shields and crits, which matters most early,
when they are learning what works. A header button and a key switch the numbers between Off, Auto and All, and the
choice is kept between runs. Late game, so many hits land that showing all of them would bury the board, so the game
raises its bar for what is worth a number as the board fills. That bar is this request's hard problem.

## Current state (before this feature, December 7 2026)

**Where a hit is known**
- Every hit and every damage-over-time tick ends in one place, an enemy's hit landing. It knows:
  - what reached health, after shields, armor, resists, plating and insulation, capped at what was left;
  - what a shield absorbed, and the overkill (what the hit was worth past the health that was left);
  - the damage type (Physical or Magic) and whether it crit;
  - whether it was a hit or periodic damage;
  - which attack it came from.
- A dodged hit deals nothing and never reaches that point. Dodges already show their own mark.
- Damage is held in hundredths of a point; the player reads whole points (`docs/GAMEPLAY.md`, the info pane).
- Only hits crit (`docs/GAMEPLAY.md` "Crits and dodges").
- **"Damage over time" is wider than burns.** The game knows two kinds of delivery, a hit and periodic damage.
  Periodic is everything that ticks: a burn, poison or bleed, a ground zone, the Scorcher's stream (it pours fuel into
  a burn), and the Obelisk's damage a second. So a bare Scorcher or Obelisk shows no hit numbers at all, only
  counters, and an enemy walking through an Obelisk's reach is under periodic damage the whole way.
- Two things already report real damage: a placed tower's Wave DPS row in its info pane, and the dev panel's Observe
  trace (every hit with each reduction step, for one enemy).

**How a hit is drawn today**
- An enemy remembers only *the tick* it was last hit, crit, dodged or shielded, not how hard. The crit spark and the
  miss mark are drawn from that tick for a short window.
- A dead enemy stays on the board while its body fades: 0.3 s of game time for a Grunt, up to 0.9 s for a Boss. Its
  memory is readable that long, then it goes with the enemy. Nothing about the killing blow outlives the fade.
- Nothing draws text on the board. A grey "miss" word did until the visual revamp replaced it with a symbol, a shot
  whipping past and a puff of dust (commit `8ed49f70`, Dec 2 2026). Digits on the board bring text back where it was
  removed on purpose.
- `docs/UI.md` §3.1: the board is the quietest surface, because the board is where the player reads the game.
  §3.3: colour is never the only signal. §3.6: reuse before adding a colour. Physical orange `#E69646` and Magic
  blue `#5ABEFF` are already text colours "on every surface".
- `docs/UI.md` §8.11: what is drawn for the player rather than as a thing on the board (bars, badges, pips) is flat,
  faces the viewer, takes one fixed light and has a crisp dark edge, the same on every level. A number is such a
  symbol.
- Orange is already busy on an enemy: burn's flames, the Scorcher and "damage over time" share the hue next to
  Physical's (`docs/UI.md` §6). A Physical number over a burning enemy is orange on orange (mock sheet 1).
- Every text takes `Hud.font`, the logical Dialog font, at a size from the type scale (9, 11, 12, 15, 19, 30). The UI
  must look identical on every OS.
- Round an enemy, every side is already in use: the rank badge, status signs and the crit spark above it, the miss
  mark beside it, the health, shield and cast bars under it.

**How big things are**
- A cell is 32 board pixels. A Grunt's body is about 16 across, and enemies in a tight group walk about 22 apart.
- **The board's zoom follows the window**: it fits the board to its room, never under 0.5x. The built-in boards are
  287 to 639 board pixels wide and the window opens 740 pixels tall, so the board is usually shown enlarged. 1x and
  2x are only the two zooms the performance harness measures.
- Lanes run in every direction. In a lane that runs up the screen, the space above an enemy is the next enemy (mock
  sheet 5).

**How many hits there are**
- 20 ticks a second at normal speed. Fast is about 3.3x that and super fast about 16.7x (`TickSpeed`).
- Periodic damage lands **every tick**: one landing per source per enemy, 20 a second. A number per tick is not
  possible, which is why damage over time has to count up rather than pop.
- Mortar blasts hit everything in their radius. Arcs, ricochets and splashes add hits beside the main target.
- Fire rate from content peaks around +100-140% on a fully stacked Sniper. +900% is only the stat's cap and the
  dev panel's slider.
- Swarm slots split one enemy into many small ones, so a late wave can fill a lane with dozens of targets.
- An enemy's health spans more than an order of magnitude: a Walker has 75 as a Grunt and 2400 as a Boss, and Tough
  doubles it. A fixed "big hit" threshold in points means something different on every rank.
- Measured on Dec 7 2026 with counters in the hit landing, per second of game time in which an enemy was on the
  board. Each cell reads: the median second / nine seconds in ten are under / 99 in 100 are under / the worst second.
  At fast, a second on screen holds 3.3 of these; at super fast, 16.7.

  | In one second of game time | A winning play of Iron Crossing (7 towers) | Every cell a tower (186 towers) |
  |---|---|---|
  | Hits landed | 3 / 15 / 60 / 161 | 52 / 150 / 280 / 462 |
  | of them crits | 0 / 1 / 2 / 3 | 0 / 1 / 1 / 1 |
  | of them taking under half a point of health (most were soaked by a shield) | 0 / 3 / 10 / 16 | 0 / 54 / 163 / 278 |
  | of them worth 5% of the target's max health or more | 0 / 4 / 49 / 117 | 0 / 14 / 118 / 246 |
  | of them worth 25% or more | 0 / 0 / 25 / 51 | 0 / 0 / 24 / 56 |
  | Kills | 0 / 1 / 20 / 41 | 0 / 3 / 24 / 62 |
  | Enemies alive at once | 6 / 16 / 40 / 57 | 11 / 32 / 79 / 94 |
  | Enemies under periodic damage at once | 1 / 5 / 21 / 49 | 9 / 25 / 59 / 73 |

  - The play is the balance tooling's best player holding all 15 rounds with no leak. It ends with seven towers
    (three Obelisks, a Sniper, a Burst, a Mortar and an Aerie) and 40 upgrades. The biggest hit took 130 points off
    an enemy. The other column is the performance harness's board, which no one plays but which the budgets are
    measured on; its biggest hit took 410.
  - **Most of a real game is quiet.** Half the seconds have three hits or fewer. "Show everything" is affordable for
    nine seconds in ten.
  - **The crowd comes in bursts**: a blast into a swarm. The worst second has 161 hits and 41 kills.
  - **Crits are rare** (three a second at most), so "crits always show" costs next to nothing.
  - **Kills are not rare** in a burst, so "kills always show" alone would put 41 numbers up in a second.
  - **In a burst nearly every hit is a big share of its target's health**, because a swarm's enemies are small: 117
    of the worst second's 161 hits took 5% or more. A bar on the share of max health does not thin a swarm.
  - **On the budget's board, All is hundreds of numbers at once**: 462 hits in the worst second at normal speed, and
    3.3 times that per second on screen at fast.

**Performance**
- The budgets in `CLAUDE.md`, on the board `td.PerformanceHarness` plays:
  - tick ≤ 1 ms (p99), which the balance tools' headless plays lean on too;
  - frame build ≤ 2 ms;
  - ≤ 1 MB allocated per frame build;
  - paint ≤ 12 ms at 1x (p99), and at 2x ≤ 8 ms for a typical frame and ≤ 24 ms at p99.
- `--shares` times the 2x paint by family. Everything "the player reads" (bars, badges, pips, marks, the selection) is one
  family, about **1 ms** between them. Numbers are of that family by its definition.
- `td.PerformanceHarness` measures all of it, but its board has no damage-number load yet.
- Text is among the most expensive things Java2D paints.

**Settings and keys**
- The game has **no settings** of any kind: no options screen, no preferences file. The only things written to disk
  are dev saves of a game in progress, in a `saves` folder beside where the game was started. The header holds the
  speed buttons; the dev panel holds dev toggles.
- Taken keys (`docs/GAMEPLAY.md` "Controls"):
  - `q`-`u` select a tower; `0`-`4` buy nodes; `1`-`9` start a level on the menu;
  - `Space`/`p` pause; `d` `f` `g` set the speed; `m` goes to the menu; `z` restarts the wave;
  - `Delete` sells; `Enter` and `Esc` answer a question; `Ctrl`+`Shift`+`D` opens the dev panel.
- The dev panel's keys are on `Alt`; `Alt`+`N` skips a wave. Plain `n` is free.
- Every button shows its key on a chip. A key with no button has nowhere to show its chip.

**Hidden information**
- An invisible enemy is drawn as a pale silhouette whose signs show faint, with no health bar. Area damage and
  damage over time still reach it. Clicking it still shows its live health in the info pane, so its health is not
  hidden, only its bar.

## What this feature adds

- **A number per hit, WoW style.** Each hit that qualifies (see the density section) shows its own number over the
  enemy it hit. Numbers don't merge: two hits are two numbers, each on screen for its whole life.
  - It counts what the hit was worth after shields and armor, in whole points, overkill included. A hit worth less
    than half a point shows "0".
  - What a shield took shows as its own smaller number in the shield's tint.
  - It starts at the body's edge and rises up the screen while it fades, in its damage type's colour. Neighbours and
    repeats are nudged apart so two never start on the same spot.
  - A crit's number is larger and heavier; the crit spark stays as it is.
  - An invisible enemy's numbers are drawn faint, like its other signs.
- **A counting number for damage over time, LoL style.** While periodic damage lands on an enemy, one counter beside
  it counts up, for all of it together, in the colour of the damage type that dealt most. It runs for as long as the
  damage keeps coming and floats off after a short gap without any.
- **Numbers outlive their enemy.** The killing blow's number stays on screen after the enemy is removed.
- **Numbers live in screen time.** A number lasts as long on screen at every game speed. Paused, the numbers in the
  air finish and fade.
- **One look.** Every number has a crisp dark edge. Its size is a share of the cell, so it grows with the board, but
  never under a readable size on screen. Its digits are the game's own painted shapes, not a font's, so they are the
  same on every OS.
- **A header button and the `n` key.** The button sits beside the speed buttons, shows the current mode and carries
  the key's chip; both cycle **Off**, **Auto** and **All**. Auto is the default and is the adaptive rule below. All
  shows every hit up to a fixed board-wide ceiling that exists only to hold the paint budget. The choice is kept
  between runs.
- **An adaptive density rule** (Auto): early game shows every number; late game raises the bar so the board stays
  readable. See the next section.

Out of scope for v1:
- a settings menu: it is added with the second setting;
- numbers for heals, shield gains, regeneration, health turned back, money or lives;
- words on the board ("immune", "absorbed", "miss");
- damage meters or per-tower totals beyond the Wave DPS row that exists;
- numbers in the tower or enemy info panes, and in the panels' previews of enemies.

### Keeping late game readable

This is the open design problem. The requester's direction:

- **Early game shows everything**, because that is when the player needs to learn what a hit is worth.
- **Late game must not crowd**, so the bar for what earns a number rises when there is too much text.
- Where the bar rises, and by how much, is for a **live UX review** to decide, not a guess written here.

What the measurements and the mock sheets add:

- **"Everything" already needs room early.** One blast into five enemies is five numbers side by side; they fit
  only because a three-digit number is narrower than the gap between two enemies (mock sheet 5).
- **Three hits in the air per enemy is already a wall** (mock sheet 6). The limit that matters is local: numbers
  crowd where they overlap, not when the board's total is high.
- **Since numbers never merge and never leave early, the rule can only act when a number is born**: a hit either
  earns its number then or never shows.
- **Numbers live in screen time, so the rule counts what is on screen.** At fast the same game puts 3.3 times as
  many hits in front of the player each second, and the bar rises by itself.
- **The paint budget sets a ceiling of its own**, whatever the review prefers: all numbers on screen share 1 ms at
  2x with every bar and badge.

What the rule has to answer, each as a product question (Q7, Q8):

1. **What "too many" is.** A count of numbers on screen at once, or numbers started per second. Is it counted over
   the whole board, per screen region, or per enemy?
2. **What decides who keeps a number when over the limit.** Size of the hit in points, its share of the target's
   max health (which scales with rank), crits first, the kill first, or a mix.
3. **How the bar moves.** It needs to rise fast when the board fills and fall slowly, so numbers don't flicker on
   and off with every volley. Does it move per enemy, per region or for the board as a whole?

Shapes the review should try (a menu to choose from, not a design):

| Shape | What the player sees | Strength | Weakness |
|---|---|---|---|
| Board cap | At most N numbers on screen; past N, only hits above a rising threshold | One number to tune | A busy lane steals numbers from a quiet one |
| Per region | The board is cut into regions, each with its own cap and threshold | Every part of the board keeps some numbers | Region edges can show; more to tune |
| Per enemy | Each enemy shows at most K live numbers; extra small hits are skipped | Focus stays on what is being hit | A swarm of 40 small enemies is still 40×K |
| Share of max health | A hit earns a number if it takes at least X% of its target's max health; X rises with load | Means the same on a Grunt and a Boss | Chip damage on a Boss never shows, which may hide what the player needs to see. Does not thin a swarm (measured) |
| Crits and kills always | Whatever the bar, a crit and a killing blow always show | Keeps the moments that matter | Crits are few (measured), but a blast into a swarm is dozens of kills at once |

These combine. For example: crits and kills always show; any other hit needs a rising share of max health; a cap
per region backs both up.

The review answers with numbers in this request: N, K, the regions, X, and how fast the bar rises and falls.

### Mock sheets

In `floating-damage-numbers-art/`, drawn to scale over real board renders (a dark-floored level and the
lightest-floored one) with the HUD's own font. They are stills: they show size, colour, edge and crowding, not
motion. Each shows the options that were weighed; "Decisions made" says which was picked.

| Sheet | Shows | Decided |
|---|---|---|
| `damage-numbers-look.png` | 1: no edge, soft shadow, crisp dark edge, on both floors. 2a: digits sized in board pixels at 1x and 2x. 2b: digits sized in screen pixels at 1x and 2x | Q10, Q11 |
| `damage-numbers-crit-and-counter.png` | 3: three ways to mark a crit. 4: a counter per type against one counter, in a column and in a row of enemies | Q5, Q9 |
| `damage-numbers-crowding.png` | 5: one blast into five enemies, in a row and in a column. 6: three towers on the same five enemies, All against Auto | Q12; for the review of Q7, Q8 |

## Interconnections

- **Visual revamp** (`docs/features/shipped/FEATURE-*-visual-revamp.md`): the board moved to calm, flat, symbol-only
  signals, and dropped the "miss" word. Damage numbers are the one place text comes back. Their look has to sit
  inside that direction (`docs/UI.md` §3 and §8) and gets the same once-over review as the revamp's art.
- **Crit spark and miss mark**: both stay as they are; a crit's number shows with its spark.
- **Settings**: this is the first setting anywhere, and the first thing the game keeps between runs besides dev
  saves. A settings menu is put off until a second setting exists (sound, a UI scale, colour-blind palettes); what
  this feature leaves behind is the kept choice, which that menu will show too.
- **Dev panel**: playtesting needs a way to reach late game fast (it already has jump-to-wave, saves and enemy
  health %). The density review depends on it, and its parameters sit there until the review fixes them.
- **Balance tools**: they play whole levels headlessly, thousands of rounds. Whatever a hit records for its number
  is recorded there too, with no board to show it.

## Constraints and open risks

- **Performance.** Text paint is costly, and late game is exactly when the most hits land. The budgets are binding,
  numbers share the smallest paint share on the board (1 ms at 2x), and the harness has no damage-number load yet,
  so the feature must add one, in Auto and in All. The density rule is also the performance rule: whatever crowds
  the screen also blows the budget.
- **Recording a hit must cost close to nothing**, on a tick whose budget is 1 ms and in headless plays where nobody
  looks. Today an enemy nobody observes keeps no record of a hit beyond the tick it landed.
- **The frame build remembers nothing between frames** (ADR 0027): a moment is a tick stamp its owner keeps, and the
  frame is built from scratch. One exception is recorded, the Nuke's light (ADR 0036), for a rule no tick stamp could
  carry. Two things this request asks for have no owner today: a number that outlives its enemy past the fade, and
  a counter's running total. Where they live is planning's question; if it is the frame build, that is a second
  recorded exception.
- **Every moment runs on the tick clock** (`td/ui/CLAUDE.md` "Two clocks"); the wall clock is for idle life and for
  the answer to a player's act. A moment a tower keeps lives 3 s of game time, which is 0.18 s at super fast. Numbers
  in screen time (decided, Q6) break this rule, so the plan records the exception and why.
- **Threading.** Hits happen on the game loop, and the frame is built on the same thread, so no new hand-off is
  needed. The button lives on the EDT, so the mode crosses threads by the rules in `CLAUDE.md` "Threading".
- **The engine stays headless.** The engine owns what a hit dealt; whether a number is drawn is the UI's business.
  The mode must not change what the game decides, and neither may a number's nudge: nothing drawn may draw from the
  game's shared random.
- **Hidden information.** A number must say no more than the player may know. What a hit took is already in the
  info pane, for invisible enemies too. Overkill tells how much more the hit was worth, which the tower's own pane
  rows already say.
- **OS independence.** Digits must look the same on every OS. The logical Dialog font maps to a different face on
  each, with different digit widths, so the digits are painted shapes of the game's own (decided, Q16). The mock
  sheets were drawn with the font; the look review checks the painted digits against them.
- **Zoom.** The board is drawn at whatever zoom fits the window. Every other mark on it is sized as a share of the
  cell; numbers are too, down to a floor on screen (decided, Q11). Under that floor the numbers stop shrinking while
  the board goes on, so a small window crowds sooner. The 2x budget is the tighter one in practice.
- **Orange on orange.** A Physical number over a burning enemy sits on flames of nearly its own hue. The dark edge
  is what separates them; the look review checks this case.
- **Lanes that run up the screen.** A rising number passes over the enemy ahead. The review checks this case too.
- **Saves.** A save holds a game between rounds; numbers in the air are not part of it, and the mode belongs to the
  player, not to a saved game.
- **Tests (ADR 0025).** The figure a number shows is a figure the player decides on, so a test proves it equals
  what the hit was worth, overkill, shield share and the "0" included. The density rule decides what the player
  sees, so its selection gets tests on plain values. Looks, motion and font get a `PreviewBoard` check and no test.

## Decisions made

From the request, before the review:

- ✅ Every hit gets its own number, WoW style. Numbers are never merged per enemy.
- ✅ Damage over time is one number per enemy that counts up while it ticks, LoL style.
- ✅ A key shortcut switches the numbers.
- ✅ Early game shows all numbers. Late game raises the "big hits only" bar on the fly, per enemy or per screen
  region, so the board doesn't crowd.
- ✅ How many numbers is too many is decided by the requester in a live UX review, not fixed in advance.
- ✅ The request includes live testing and a UX review (see "Live testing and UX review").
- ❌ A settings menu that holds the damage-number setting. Overturned on Dec 7 2026 by Q2: no menu in v1.

Answered by the requester on Dec 7 2026. Each line: what was picked, why, and what was turned down.

- ✅ **Q1 Modes.** Off, Auto (the adaptive rule, the default) and All; the key cycles them. All shows every hit up to
  a fixed board-wide ceiling that only holds the paint budget. *Why:* All is how a player checks one tower on one
  enemy, and what the review needs to see where Auto should cut. *Turned down:* On and Off only.
- ✅ **Q2 Where the control lives.** A button in the header beside the speed buttons, with the key on its chip, that
  cycles the modes and shows the current one. The choice is kept between runs. No settings menu yet. *Why:* the key
  needs a button to carry its chip, and that button does all a one-row menu would; the second setting will say what
  a menu has to hold. *Turned down:* the button with a settings sheet now; a sheet with no button; a setting on the
  level-select menu only.
- ✅ **Q3 The key.** `n`. *Turned down:* `h`.
- ✅ **Q4 What a number counts.** What the hit was worth after shields and armor, in whole points, overkill
  included. A shield's share shows as its own smaller number in the shield's tint. Invisible enemies get numbers,
  drawn faint. *Why:* the number teaches what a tower's hit is worth against this enemy; capped at the health that
  was left, the kill would be the number that under-reports. *Turned down:* what reached health (capped); the damage
  before shields and armor.
- ✅ **Q5 A crit's number.** Larger and heavier, and the crit spark stays. Size is the mark that is not colour.
  *Turned down:* a "!"; the spark's white (it drops the type's colour); the number replacing the spark (the crit
  would vanish when numbers are off or below the bar).
- ✅ **Q6 Time base.** Numbers live in screen time. *Why:* on game time the feature is off for anyone who plays at
  fast. It costs a recorded exception to the two-clocks rule, and numbers fade during a pause instead of freezing.
  *Turned down:* game time at every speed; game time with no numbers above normal speed.
- ✅ **Q9 Counters per enemy.** One counter for all periodic damage, in the colour of the type that dealt most.
  *Why:* at the measured peak 49 of 57 enemies were under periodic damage at once, and a body has no two free
  sides. *Turned down:* a counter per damage type.
- ✅ **Q10 Edge.** A crisp dark edge. Not put to the requester: it is the standing rule for every symbol drawn for
  the player (`docs/UI.md` §8.11), and mock sheet 1 bears it out: on the lightest floor the shadowed digits lose
  their shape against the path marks. *Turned down:* a soft shadow; no edge.
- ✅ **Q11 Size.** A share of the cell, like every other mark on the board, but never under a readable size on
  screen. The mocks use 7 board pixels; the share and the floor are the look review's to set. *Turned down:* a fixed
  size on screen at every zoom.
- ✅ **Q12 Where a number sits.** It starts at the body's edge and rises up the screen, with neighbours and repeats
  nudged apart. *Why:* one rule for every lane, and how numbers read in every game. *Turned down:* leaving sideways
  from the lane.
- ✅ **Q13 When a counter ends.** It runs for as long as the damage keeps coming and floats off after a short gap
  without any; it can grow to the enemy's whole health. *Turned down:* closing on a steady beat, which turns one
  calm number into a stream of pops.
- ✅ **Q14 A hit that rounds to nothing.** It shows "0": that a tower cannot scratch this enemy is the lesson.
  Zeros are the first thing the density rule drops. *Turned down:* showing nothing.
- ✅ **Q16 How digits are drawn.** As the game's own painted digit shapes, like the board's other symbols, not as
  glyphs of the HUD's font. *Why:* identical on every OS, and painted shapes can be made fast enough for the
  signals' share of the paint. *Turned down:* the Dialog font's digits, whose face and widths differ per OS and which paint slowly.
- ✅ **Q15 When the density review runs.** Inside the plan: the numbers are built with every density parameter on a
  dev-panel control, and the review is one of the plan's phases. *Turned down:* a throwaway prototype before
  planning, which would be most of the feature built twice.

## The questions the review answered

Each as it was put, ⭐ marking where the review started; the answers are in "The density review".

**Q7 ✅ What "too many" is counted over.**
- A ⭐: per screen region, with a board-wide ceiling as a backstop.
- B: per enemy only.
- Starting point: an enemy carries at most two rising numbers; a region the size of a few cells holds a handful;
  the board-wide ceiling is whatever the paint share allows.

**Q8 ✅ Who keeps a number when over the limit.**
- A ⭐: crits always; kills come first but stay under the local cap; any other hit needs a rising share of its
  target's max health.
- B: the biggest hits in points win.
- From the measurements: crits can be unconditional, at three a second at most. Kills cannot: one blast into a swarm
  is 41 kills in a second. And the share of max health thins the hits on a big enemy but not a swarm, where every
  hit is a big share. So in the case that actually crowds, only the local cap of Q7 does the work; the share decides
  who goes first under it. B would hide every hit on small enemies as soon as one big enemy is on the board.

## Live testing and UX review

Run with the requester as a phase of the plan, on a build that has a dev-panel control for the density parameters,
before those parameters are written into this request:

1. **Early game, normal speed**, first waves of a short level with a few towers: every hit shows. Do the numbers
   read in a small window and a large one? Does a crit stand out without colour? Does the counter read as damage
   over time, and apart from a hit's number?
2. **Mid game**, a mixed build with a Mortar and burn: when does the screen first feel busy? Note the count on
   screen and the numbers per second at that moment.
3. **Late game**, the largest level reached by jump-to-wave or a dev save, at normal, fast and super fast: try each
   shape from the "Keeping late game readable" table. The requester picks one, then tunes N, K, X and the bar's rise
   and fall. Then the same with every cell a tower, which is the board the performance budget is measured on.
4. **Edge cases**:
   - a swarm wave under a blast, which is the measured worst case;
   - a boss under a crowd of small enemies;
   - a shielded enemy;
   - an enemy whose armor takes hits down to "0";
   - an invisible enemy under area damage;
   - a lane that runs up the screen, where numbers rise over the enemy ahead;
   - an enemy that walks the whole reach of an Obelisk, and one that only burns;
   - an enemy killed while its counter is mid-count;
   - a Physical number over a burning enemy;
   - pausing with numbers in the air;
   - switching modes with the key mid-wave.
5. **Performance**: the harness with a damage-number load in Auto at the chosen settings and in All, at 1x and 2x,
   within budget and within the signals' share.
6. **Persistence**: change the mode, restart the game, and check the mode was kept.

The review's outcome (the shape and its numbers, and the size share and floor) goes into this request as decisions
before the feature is done.

## What was built

How it is put together is in ADR 0040 (where the numbers live). The settings panel (`SettingsPanel`) owns the mode:
its switch and the `n` key both set it, and `ControlsWiring` hands each choice to the board and to `PlayerSettings`,
which keeps it (its Javadoc says where and why).

### How the review was to be run

The knobs' defaults here are the ones the review started from.

- Switch the numbers in the settings (`Esc`) or with `n`: Off, Auto, All. The choice is kept in
  `saves/settings.properties`, beside where the game is started, as the dev saves are.
- Open the dev panel (`Ctrl`+`Shift`+`D`). Its Damage numbers section takes knobs as `word=value` (`Alt`+`A` focuses it): type a
  line and press Enter; a cap takes `off`. `Show` (`Alt`+`Shift`+`A`) lists every knob with its value, range and
  meaning; `Defaults` (`Alt`+`Z`) puts them back. A tuning lasts the run only.
- Reach late game with the panel's jump-to-wave or a dev save. The harness's board (every buildable cell a tower) is
  `td.PerformanceHarness numbers=auto` or `numbers=all`, which also reports the most numbers on screen at once.

| Knob | Default | Range | What it sets |
|---|---|---|---|
| `enemy` | 2 | 1-9 or off | rising numbers one enemy carries at once |
| `cells` | 3 | 1-8 or off | a region's side in cells; off makes the whole board one region |
| `region` | 5 | 1-40 or off | rising numbers a region holds at once |
| `counters` | 4 | 1-40 or off | counters of damage over time a region shows at once |
| `board` | 40 | 1-80 | rising numbers on the whole board at once |
| `floor` | 0 | 0-1000 | the bar a hit must reach on a quiet board |
| `ceiling` | 10 | 0-1000 | the bar a hit must reach on a full board |
| `rise` | 0.3 | 0.05-5 | seconds the bar takes to rise toward a fuller board |
| `fall` | 3 | 0.05-30 | seconds the bar takes to fall toward a quieter board |
| `measure` | 0 | 0-1 | what the bar measures: 0 a share of max health in percent, 1 points |
| `crits` | 1 | 0-1 | 1: a crit always shows; 0: as any hit |
| `kills` | 1 | 0-2 | 0: a kill as any hit; 1: first, but under the caps; 2: always |
| `life` | 0.8 | 0.3-3 | seconds a number rises and fades |
| `gap` | 0.5 | 0.1-3 | seconds without damage after which a counter leaves |
| `size` | 16 | 10-60 | a regular number's digit height, in percent of a cell |
| `least` | 8 | 4-24 | the least a regular number's digits are tall on screen, in pixels |

Each shape of "Keeping late game readable", as a line to type (Auto):

| Shape | Typed |
|---|---|
| Board cap | `enemy=off cells=off region=off board=N floor=0 ceiling=X` |
| Per region | `enemy=off cells=3 region=5 board=80` |
| Per enemy | `enemy=K cells=off region=off board=80 ceiling=0` |
| Share of max health | `enemy=off cells=off region=off board=80 floor=X0 ceiling=X1 rise=.. fall=..` |
| Crits and kills always | `crits=1 kills=2` on any of the above |
| Q7 A, Q8 A (the default) | `enemy=2 cells=3 region=5 board=40 floor=0 ceiling=10 crits=1 kills=1` |
| Q8 B, biggest in points | `measure=1 floor=0 ceiling=<points>` |

### Decisions the build made where the request was silent

Each is one small change to overturn.

| # | Point | What was built | Why | To overturn |
|---|---|---|---|---|
| C1 | A hit a shield soaks whole | Only the shield's number, no `0`. A `0` shows only when no shield took a whole point of the hit | The `0` teaches "this tower cannot scratch this enemy" (Q14), which is false of a hit a shield ate; on the budget's board 278 of 462 hits a second are such zeros | One line in `DamageFigures.of` |
| C2 | Counters and the density rule | A counter has its own cap per region (`counters`), is admitted only when it would first show, never leaves early, and keeps summing unseen until there is room. Every drawn number, counters included, counts under the fixed ceiling of All | 49 of 57 enemies are under periodic damage at once on the budget's board: uncapped counters alone are a wall | `counters=off` |
| C3 | Where a counter sits | Beside the lane: under the body and its bars where the lane runs across, right of the body where it runs up or down, sliding between the two as the lane turns | The one side the enemy behind in the lane does not walk into | Two constants in `DamageNumbers` |
| C4 | Paint order | Numbers are painted above everything on the board, a nuke's cloud and an Aerie's birds included, at a new top height | A number reports the hit the cloud pictures; under it the number is lost | One case in `DrawHeight.of` |

Also: the size share starts at 16% of a cell, not the 22% the mocks' "7 board px" suggested, because that was a
font's size and its digits stand about 0.72 of it; at 2x a regular digit stands 10 screen px and a crit's 16, against
the mock's 10 and 15 (`docs/art/numbers.png`).

### The fixed ceiling and the performance it costs

At most 80 numbers are on screen at once in any mode (`DamageNumbers.MOST_ON_SCREEN`). On the harness's board the
peak reached 80 in All and 66 in Auto, and the costs stayed inside the allowances measured against two runs without
numbers (p99; the machine they were taken on reads about four times over every time budget even without numbers, so
the figures are judged by difference, and the run should be repeated on a machine that holds the budgets):

| Line | Without numbers (2 runs) | All | Auto | Off, built |
|---|---|---|---|---|
| Tick | 4.31, 4.43 ms | 4.42 ms | 4.19 ms | 4.36 ms |
| Frame build | 3.93, 4.32 ms | 4.12 ms | 3.87 ms | 3.95 ms |
| Frame allocation | 698, 696 KB | 707 KB | 702 KB | 698 KB |
| Paint at 1x | 30.8, 31.9 ms | 31.0 ms | 31.8 ms | 30.4 ms |
| Paint at 2x | 66.5, 68.1 ms | 69.1 ms | 66.8 ms | 66.2 ms |
| Signals' share of the 2x paint | 6.09, 6.43 ms | 7.00 ms | 6.40 ms | not timed |

The harness builds one frame per tick, so a frame that drains sixteen ticks of hits at super fast is not measured;
the hit feed holds at most 512 hits a frame.

### What the headless review found

Rendered with `PreviewBoard` on The Amber Hive. Its combat draws from an unseeded random, so the counts below are one
run's, not measurements.

- **Early game** (`floating-damage-numbers-art/built-early.png`, at 0.5x, 1x and 2x): every hit shows; a crit is set
  apart by size and weight (half again as tall, on `docs/art/numbers.png`), not only by colour; the counter of a burn sits right of its enemy in the lane that runs up,
  apart from the hit's number above the head.
- **A counter's hand-over** (`built-counter-handover.png`, 6x, frame by frame): in a lane that runs up, an enemy that
  dies mid-count leaves its total rising where its counter stood, and the next enemy walks into that spot and starts
  its own counter there: for a few frames the two overprint. C3's side is free of the enemy behind, not of the total a
  dead enemy leaves.
- **A swarm under blasts** (`built-swarm-all-auto.png`): All is a wall of 7s and 13s over the swarm, 33 to 40 numbers
  at its peak; Auto shows 3 to 8 there, mostly counters, and most of the blast goes unnumbered: the default caps per
  enemy and region do the thinning, as Q8's note expects. A counter can read `0` while its damage over time is under
  half a point.
- **Late game, each shape** (`built-shapes.png`, the swarm's peak under each typed line, and the default at fast and
  super fast): the board cap and the share of max health thin the swarm little (8 to 23 numbers); per region and the
  default thin it most; per enemy at 1 leaves one number over each enemy hit.
- **Shields, burning, invisible, pause** (`built-edge-cases.png`): a hit a shield ate whole shows the smaller yellow
  shield number alone (C1); paused for two seconds, every number finishes and every counter leaves; switching to Off
  clears the board at once, and back on starts from nothing.
- Not rendered headless: an armored enemy taken down to `0` on a quiet board, a boss under a crowd, the whole reach
  of an Obelisk, and a Physical number over a burning enemy caught mid-rise (the burning still has none in the air).
  They are for the live review.

### What the live window showed

Checked once in the real game on December 7 2026, with the switch still a button in the header:

- The header shows the button beside the speed buttons with its `N` chip. The button and `n` both go round Off, Auto,
  All; with the dev panel open, `Alt`+`N` still skips a wave and leaves the mode alone.
- The choice survives a restart: set to Off, the next start shows `Dmg Off` and no numbers.
- In All, hits' numbers rise over the bodies and a burn's counter sits right of its enemy in a lane that runs up.
  Paused with numbers in the air, they finish and the counters leave. Switched to Off mid-fight, the board shows none.
- The dev panel's Numbers row answers on the status line, names a knob it cannot read and keeps the focus, lists
  every knob in the info pane and restores the defaults.

## The density review

Asked for on Dec 27 2026: the requester had got used to the numbers, had not turned the knobs, and handed the review over. It was done on
15 rounds of the built-in levels, replayed headless with the balance tools' own towers: five early ones with three bare towers, six
middle and late ones and four boss rounds with a full team; four of these again at fast. Each tuning saw the same hits. Motion was not judged by a person's eye; everything else here was measured or seen in pictures.

### What was wrong

- **Auto went quiet far too soon.** Its bar was a share of max health that rose with the first number in the air. A share of max
  health is what a boss's hits never reach: a boss was being hit with no number over it for 63% of that time, and 13% of its
  hits showed. Early rounds, with at most 9 numbers on screen, already hid a quarter of their hits, against the request's own "early game shows
  everything".
- **The clutter was not where the bar looked.** Late, most numbers that lay on each other were counters, which the bar never touched. And
  two numbers side by side with no gap read as one: 559 and 502 as 559502.
- **All is still a wall** late, over 40% of its numbers on top of another. It stays: it is how one tower is checked on one enemy.

### What was chosen

- ✅ **Q7: per region, with an enemy's cap inside it and the board's behind it.** As it started, with more room: 4 numbers on an enemy
  (2 before) and 7 in a region (5 before).
- ✅ **Q8: no bar.** `ceiling=0`: while the caps have room every hit shows, and where they don't, crits always show, then kills, then
  the largest shares of max health. *Why:* the caps alone hold the count on screen, and the bar only took numbers from where there was
  room. *Turned down:* a lower bar (`ceiling=1` to `5`), a bar that starts late, and one that lets an enemy's first number
  through: each showed fewer of a boss's hits and hardly fewer numbers on screen.
- ✅ **A gap beside every number** (`apart`, half a digit's height): a number starts that far clear of its neighbours. In Auto a counter also waits until
  it stands clear of the counters shown, and until it reads at least 1.
- ✅ **A number lives 0.7 s** (0.8 before): the shorter life makes room for more hits.
- ✅ **Kept as they were:** the size share (16%) and the least height (8 px), the counters' cap (4) and gap (0.5 s), and C1 to C4.
- ✅ **The knobs stay, their panel goes.** `-Djtd.numbers` and `PreviewBoard` turn them.

| Mean over the rounds, Auto | Early | Middle and late | Boss rounds | Fast |
|---|---|---|---|---|
| Damage that showed as a number | 88 → 100% | 53 → 72% | 56 → 74% | 40 → 49% |
| Time an enemy is hit with no number over it | 22 → 0% | 59 → 23% | 61 → 24% | 62 → 35% |
| The same for a boss | | | 63 → 7% | 71 → 18% |
| A boss's hits that showed | | | 13 → 66% | 8 → 32% |
| Numbers on screen, 19 frames of 20 at most | 5 → 6 | 15 → 17 | 14 → 17 | 19 → 24 |
| Numbers that run into another | 5 → 3% | 32 → 13% | 37 → 18% | 36 → 19% |

`built-review.png` is one moment of a late round before (left) and after. The harness with `numbers=auto` found the new rule no slower
than the old on any line.

### What is still weak

- At fast most hits still show no number: they land faster than the eye reads, and the caps hold.
- A crowd under damage over time hides more counters than before (some 44% of the time one could show, against 33%), the price of each
  shown one being readable.
- A counter that leaves still counts as a rising number of its region until it has faded, and may lie on the next enemy's counter for
  a few frames (`built-counter-handover.png`).

## Sources

How other games handle it, for the review:
- Tim Cain on damage numbers: separate types that sit side by side read as one sum; size, colour and motion each
  carry one piece of information. https://turbo-wiki.pages.dev/tim-cain/ux-design/damage-numbers
- Warframe: crits take priority, and smaller numbers fade sooner when bigger ones land; there are scale and opacity
  settings. https://wiki.warframe.com/w/Damage_Numbers
- Merging repeated hits to cut clutter (the option this request rejects), from Factorio mods:
  https://mods.factorio.com/mod/DamageIndicator/changelog
- An off switch, and colour by damage type: https://gitlab.com/Isleward/isleward/-/merge_requests/525
- Outlines and an off switch as baseline practice: https://bugnet.io/blog/how-to-build-a-damage-number-system
