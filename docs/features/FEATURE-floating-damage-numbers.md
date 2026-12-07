# Feature Request: Floating damage numbers

> **Status: draft 1, not ready for planning.** This is the first draft. Every ❔ below needs the requester's
> answer before planning starts, and the density question (§ "Keeping late game readable") needs a live UX
> review on a prototype before its numbers can be written down.

## Where we are

- ✅ Settled: what the requester asked for (section "Decisions made").
- ❔ Open: everything under "Open questions". Each lists two options, ⭐ marks the preferred one.
- Next session, in this order:
  1. Answer Q1-Q6, the product calls that need no prototype.
  2. Decide whether the density review (Q7-Q9) runs on a throwaway prototype before planning, or as the first
     phase of the plan, with its numbers filled in during implementation.
  3. Fold the answers in, mark this request ready, then plan it.

Status marks: ✅ settled, ❌ dropped, ❔ needs the requester's answer.

## Summary

Each hit shows its damage as a number that pops up on the board over the enemy it hit, in the style of World of
Warcraft. Damage over time shows as one number that keeps counting up while it ticks, in the style of League of
Legends. Players can see what their towers actually deal against armor, shields and crits, which matters most early,
when they are learning what works. A new settings menu and a key turn the numbers on and off. Late game, so many
hits land that showing all of them would bury the board, so the game raises its bar for what is worth a number as
the board fills. That bar is this request's hard problem.

## Current state (what exists today)

**Where a hit is known**
- Every hit and every damage-over-time tick ends in one place, an enemy's hit landing. It knows:
  - what reached health, after shields, armor, resists, plating and insulation, capped at what was left;
  - what a shield absorbed, and the overkill;
  - the damage type (Physical or Magic) and whether it crit;
  - whether it was a hit or damage over time;
  - which attack it came from.
- A dodged hit deals nothing and never reaches that point. Dodges already show their own mark.
- Damage is held in hundredths of a point; the player reads whole points (`docs/GAMEPLAY.md`, the info pane).
- Only hits crit. Damage over time, streams and fields never do (`docs/GAMEPLAY.md` "Crits and dodges").

**How a hit is drawn today**
- An enemy remembers only *the tick* it was last hit, crit, dodged or shielded, not how hard. The crit spark and the
  miss mark are drawn from that tick for a short window. The memory goes with the enemy when it dies, so nothing
  about the killing blow outlives its target.
- Nothing draws text on the board. A grey "miss" word did until the visual revamp replaced it with a symbol, a shot
  whipping past and a puff of dust (commit `8ed49f70`, Dec 2 2026). Digits on the board bring text back where it was
  removed on purpose.
- `docs/UI.md` §3.1: the board is the quietest surface, because the board is where the player reads the game.
  §3.3: colour is never the only signal. §3.6: reuse before adding a colour. Physical orange `#E69646` and Magic
  blue `#5ABEFF` are already text colours "on every surface".
- Every text takes `Hud.font`, the logical Dialog font, at a size from the type scale (`docs/UI.md`). The UI must look
  identical on every OS.

**How many hits there are**
- 20 ticks a second at normal speed. Fast is about 3.3x that and super fast about 16.7x (`TickSpeed`).
- Damage over time lands **every tick**: one landing per effect per enemy, 20 a second. A number per tick is not
  possible, which is why damage over time has to count up rather than pop.
- Mortar blasts hit everything in their radius. Arcs, ricochets and splashes add hits beside the main target.
- Fire rate from content peaks around +100-140% on a fully stacked Sniper. +900% is only the stat's cap and the
  dev panel's slider.
- Swarm slots split one enemy into many small ones, so a late wave can fill a lane with dozens of targets.
- An enemy's health spans more than an order of magnitude: a Walker has 75 as a Grunt and 2400 as a Boss, and Tough
  doubles it. A fixed "big hit" threshold in points means something different on every rank.

**Performance**
- The budgets in `CLAUDE.md` (p99, largest level, every cell a tower):
  - frame build ≤ 2 ms;
  - ≤ 1 MB allocated per frame build;
  - paint ≤ 12 ms at 1x and ≤ 16 ms at 2x.
- `td.PerformanceHarness` measures them, but its board has no damage-number load yet.
- Text is among the most expensive things Java2D paints.

**Settings and keys**
- The game has **no settings** of any kind: no options screen, no preferences file. The only things written to disk
  are dev saves of a game in progress. The header holds the speed buttons; the dev panel holds dev toggles.
- Taken keys (`docs/GAMEPLAY.md` "Controls"):
  - `q`-`u` select a tower; `0`-`4` buy nodes; `1`-`9` start a level on the menu;
  - `Space`/`p` pause; `d` `f` `g` set the speed; `m` goes to the menu; `z` restarts the wave;
  - `Delete` sells; `Enter` and `Esc` answer a question; `Ctrl`+`Shift`+`D` opens the dev panel.
- The dev panel's keys are on `Alt`. Every button shows its key on a chip.

**Hidden information**
- An invisible enemy is drawn as a pale silhouette whose signs show faint, with no health bar. Area damage and
  damage over time still reach it.

## What this feature adds

- **A number per hit, WoW style.** Each hit that qualifies (see the density section) shows its own number over the
  enemy it hit. The number rises and fades. Numbers don't merge: two hits are two numbers, each on screen for its
  whole life. A crit's number is bigger and stands out from a plain hit without relying on colour alone.
- **A counting number for damage over time, LoL style.** While damage over time ticks on an enemy, one number counts
  up beside it. When the ticking stops, the number finishes and fades.
- **Numbers outlive their enemy.** The killing blow's number stays on screen after the enemy is removed.
- **A settings menu.** It is the game's first. In v1 it holds at least the damage-number setting, and the setting
  persists between runs.
- **A key** that switches the numbers between their modes from the board, shown on a chip like every other key.
- **An adaptive density rule**: early game shows every number; late game raises the bar so the board stays
  readable. See the next section.

Out of scope for v1:
- numbers for heals, shield gains, money or lives;
- damage meters or per-tower totals;
- numbers in the tower or enemy info panes.

### Keeping late game readable

This is the open design problem and the reason this request is a draft. The requester's direction:

- **Early game shows everything**, because that is when the player needs to learn what a hit is worth.
- **Late game must not crowd**, so the bar for what earns a number rises when there is too much text.
- Where the bar rises, and by how much, is for a **live UX review** to decide, not a guess written here.

What the rule has to answer, each as a product question (Q7-Q9 below):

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
| Share of max health | A hit earns a number if it takes at least X% of its target's max health; X rises with load | Means the same on a Grunt and a Boss | Chip damage on a Boss never shows, which may hide what the player needs to see |
| Crits and kills always | Whatever the bar, a crit and a killing blow always show | Keeps the moments that matter | Late crits are common, so this alone may crowd |

These combine. For example: crits and kills always show; any other hit needs a rising share of max health; a cap
per region backs both up.

The review answers with numbers in this request: N, K, the regions, X, and how fast the bar rises and falls.

## Interconnections

- **Visual revamp** (`docs/features/shipped/FEATURE-*-visual-revamp.md`): the board moved to calm, flat, symbol-only
  signals, and dropped the "miss" word. Damage numbers are the one place text comes back. Their look has to sit
  inside that direction (`docs/UI.md` §3) and gets the same once-over review as the revamp's art.
- **Crit spark and miss mark**: a crit already has a spark. Should a crit number replace it, or show beside it?
  (Q5)
- **Settings menu**: the first settings anywhere. Whatever menu this adds is where later settings go, such as
  sound, a UI scale or colour-blind palettes, so its place in the UI is a decision that outlives this feature (Q2).
- **Dev panel**: playtesting needs a way to reach late game fast (it already has jump-to-wave, saves and enemy
  health %). The density review depends on it.

## Constraints and open risks

- **Performance.** Text paint is costly, and late game is exactly when the most hits land. The budgets are binding,
  and the harness has no damage-number load yet, so the feature must add one. The density rule is also the
  performance rule: whatever crowds the screen also blows the budget.
- **Game speed.** At super fast, about 17 times as many hits land per real second. Do numbers live in game time
  (they fly by in a blink at super fast) or in screen time (they pile up 17 times deeper)? (Q6)
- **Threading.** Hits happen on the game loop, and the frame is built on the same thread, so no new hand-off is
  needed. The settings menu lives on the EDT, so the setting crosses threads by the rules in `CLAUDE.md`
  "Threading".
- **The engine stays headless.** The engine owns what a hit dealt; whether a number is drawn is the UI's business.
  The setting must not change what the game decides.
- **Hidden information.** A number must say no more than the player may know. It shows what reached health, which
  the health bar already shows. Numbers over an invisible enemy, the shield's share, and overkill are decisions
  (Q4).
- **OS independence.** Digits must look the same on every OS. The logical Dialog font maps to a different face on
  each.
- **Zoom.** The board paints at 1x and 2x. Numbers must stay readable at both, and the 2x budget is the tighter one
  in practice.
- **Tests (ADR 0025).** The figure a number shows is a figure the player decides on, so a test proves it equals
  what reached health. The density rule decides what the player sees, so its selection gets tests on plain
  values. Looks, motion and font get a `PreviewBoard` check and no test.

## Decisions made

- ✅ Every hit gets its own number, WoW style. Numbers are never merged per enemy.
- ✅ Damage over time is one number per enemy that counts up while it ticks, LoL style.
- ✅ A settings menu is added, and it holds the damage-number setting.
- ✅ A key shortcut toggles the numbers.
- ✅ Early game shows all numbers. Late game raises the "big hits only" bar on the fly, per enemy or per screen
  region, so the board doesn't crowd.
- ✅ How many numbers is too many is decided by the requester in a live UX review, not fixed in advance.
- ✅ The request includes live testing and a UX review (see "Live testing and UX review").

## Open questions

Each has two options; ⭐ marks the preferred one.

**Q1 ❔ Modes and default.**
- A ⭐: three modes: **Off**, **Auto** (the adaptive rule) and **All** (no limit, crowding allowed), default Auto.
  The key cycles through them.
- B: two modes, On (adaptive) and Off; the key toggles. Simpler, but leaves no way to see every hit late game.

**Q2 ❔ Where the settings menu lives.**
- A ⭐: a gear button in the header, beside the speed buttons. It opens a sheet over the board that pauses the game
  and works from the level-select menu too.
- B: on the level-select menu only. Cheaper, but it can't be changed mid-level except by the key.

**Q3 ❔ The key.**
- A ⭐: `n` ("numbers"). It is free, and the key chip already teaches it.
- B: `h` ("hits"). Also free.

**Q4 ❔ What a number counts, and on whom.**
- A ⭐: what reached health, in whole points. A shield's share shows as its own small number in the shield's tint;
  overkill is not shown. Invisible enemies get numbers, drawn faint like their other signs.
- B: the damage before shields and armor. It shows "what my tower hit for", but disagrees with the health bar and
  hides what armor took.

**Q5 ❔ A crit's number and the crit spark.**
- A ⭐: both. The spark stays, and the number is larger and carries a mark that is not colour (a "!" or a heavier
  weight).
- B: on a number, the number replaces the spark. Cleaner, but then the crit disappears when numbers are off or below
  the bar.

**Q6 ❔ Time base at fast speeds.**
- A ⭐: numbers live in screen time, so they are readable at any speed. The density rule counts on screen, so at
  super fast the bar simply rises.
- B: numbers live in game time, so they rush by at super fast; readable only at normal speed.

**Q7 ❔ What "too many" is counted over.** Answered in the review.
- A ⭐: per screen region, with a board-wide ceiling as a backstop.
- B: per enemy only.

**Q8 ❔ Who keeps a number when over the limit.** Answered in the review.
- A ⭐: crits and kills always; any other hit needs a rising share of its target's max health.
- B: the biggest hits in points win.

**Q9 ❔ How a damage-over-time counter behaves.**
- A ⭐: one counter per enemy per damage type (at most a Physical and a Magic counter, in their own colours). It
  stays while ticking and floats off a moment after the ticking stops. The density rule can drop a small counter
  but never restarts one mid-count.
- B: one counter per enemy for all damage over time, coloured by whichever type dealt most.

**Q10 ❔ Readability floor.** Do numbers take a dark outline (the usual answer in other games) or a soft shadow,
given that the board is calm and flat? To be settled on a `PreviewBoard` render of both.

## Live testing and UX review

Run with the requester, on a build that has a dev-panel control for the density parameters (or constants that are
quick to change), before those parameters are written into this request:

1. **Early game, normal speed**, first waves of a short level with a few towers: every hit shows. Do the numbers
   read at 1x and 2x? Does a crit stand out without colour? Does the counting number read as damage over time?
2. **Mid game**, a mixed build with a Mortar and burn: when does the screen first feel busy? Note the count on
   screen and the numbers per second at that moment.
3. **Late game**, the largest level reached by jump-to-wave or a dev save, every cell a tower, at normal, fast
   and super fast: try each shape from the "Keeping late game readable" table. The requester picks one, then
   tunes N, K, X and the bar's rise and fall.
4. **Edge cases**:
   - a swarm wave;
   - a boss under a crowd of small enemies;
   - a shielded enemy;
   - an invisible enemy under area damage;
   - an enemy killed while its damage-over-time counter is mid-count;
   - toggling the key mid-wave.
5. **Performance**: the harness with a damage-number load at the chosen settings, at 1x and 2x, within budget.
6. **Settings**: change the mode in the menu, restart the game, and check the mode was kept.

The review's outcome (the shape, its numbers, the outline) goes into this request as decisions before it is marked
ready.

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
