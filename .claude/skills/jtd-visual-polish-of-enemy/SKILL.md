---
name: jtd-visual-polish-of-enemy
description: Polish jTD's enemies family by family (audit, foundation, family, wrapup) - the flat style on each being, smooth steps that fit the ground, ranks that look stronger, a few affixes on the body, fliers just above the ground - keeping their small, cute, faced look; and the light review of a boss's body. Use when asked to polish, redraw or review how enemies or a family of enemies look ("/jtd-visual-polish-of-enemy hive family"); one enemy effect alone goes to jtd-visual-polish.
---

# Polishing the enemies

Args: `<family | bosses> [part]`, part = `audit | foundation | family | wrapup` (default: `audit`; what has
shipped is in `docs/features/shipped/FEATURE-enemy-look-polish.md`, "Families"). A family is one `*Beings` file
in `td.ui.enemy`. `foundation` is done once for all families. `bosses` is a light review: an audit, then only the weak
spots it names are touched. Each part is committed alone, ends in a report and updates the family's row.

This skill says what an enemy must keep, what it may gain and in which order. How a piece is drawn, filmed, reviewed,
timed and reported is `jtd-visual-polish`: load it with every part that draws. The request's decisions bind and are
not restated here. The bar for every being is the owner's direction pick (`docs/features/shipped/enemy-look-polish/pick.md`: its
numbers, the must-fix faults, what is no fault) and the pilots the owner
accepted.

## Fixed rules

- **The feeling stays.** Small, cute beings with faces. Each keeps its identity colour, silhouette, lore line
  (`docs/CONTENT.md`, "Looks like") and body radius (`BodyArchetype`, read by the game). A face reads at 1x.
- **Judge at 1x and at 2x.** 1x is the smallest board, 2x about the maximized window. What does not read at 1x is not
  drawn there; 3x sheets are for drawing, never for judging.
- **It faces its way and steps with the ground.** Feet move with the distance walked, planted while the body passes:
  `EnemyRosterSheets` prints each look's foot-slip and pose changes a second; a look is done when both are within the
  foundation's numbers. A fast walker runs, a slow one plods; a wiggle is a part within the stride, never a turn of the
  whole body.
- **Smooth at every zoom**, by the motion the owner picked; `films.py motion` cannot read a walker, the print can.
- **Fliers fly low.** One height band for all fliers, their bob inside it, a faint veil below and right of them with floor seen between.
- **Ranks by the foundation's bands:** three readable at 1x, five steps at 2x, each toward Champion more able and
  dangerous, agreeing with the badge. A family places the bands on its beings; it never invents its own.
- **Affixes on the body agree with the pip,** by the foundation's priority, at most one body look per enemy. An
  invisible or cloaked body shows no more than today.
- **Towers stay as they are.** The painter is shared (ADR 0033): a material is chosen by the being, never changed for
  every user of `BeingPainter`. A tower sheet before and after the foundation is identical.
- **Build round what shipped:** the crowd's bars, belts, badges, signs, statuses and shields
  (`FEATURE-board-clarity.md`) stay where they are; a body that moves them is wrong. The flat bosses (Talos, the Storm
  Twins, the Minotaur, the Warden) are not touched by their family's pass, but for the Minotaur's walk (the request).

## Stops

A family is always finished. Three things a run may not decide alone: it ships the best version that keeps the rule
and puts the other to the owner as one question with films, and into `TODO.md`:

- a look that leaves the owner's direction (a weak design is redrawn inside it, keeping lore and identity);
- a technique that changes a rule of `td/ui/enemy/CLAUDE.md` or ADR 0033 or 0038 (a part painted live, a second
  painter, a cache of its own); inside the rules are a material the being chooses, more poses or facings by zoom, a
  live offset of the whole kept picture, a `Coat`;
- paint over the budget, or slower than the base (`jtd-visual-polish`, "No slower figure unsaid"; the crowd loadout
  `enemies` beside the judged board, base and new in turn): the look is simplified until it holds, and the richer
  version is the question. Smooth motion is a trade the owner holds good, within the budget.

What three review rounds leave short of the bar ships with its weak spots in `TODO.md` ("Weak spots of the polished
...", **Where**, **Approach**). A boss is only touched; a redraw it would need goes into `TODO.md` with its draft.

## The parts

1. **audit.** Draws nothing. A Sonnet agent renders `EnemyRosterSheets <out> <looks> gif` and gathers per look: ranks
   it has, flier and hover, foot-slip and pose rate, what rank changes today, states and marks, file and line. The
   session judges from the line-up and the sheets and writes `docs/features/shipped/enemy-look-polish/audit.md`, one row a look:
   repaint (the material, same masses), touch (a part reshaped) or redraw (a weak design, inside the direction), with one line why.
   For `bosses`: one contact sheet a boss, each phase at 1x and 2x, body and fight effects; keep, touch or redraw.
2. **foundation.** Once, alone, on the shared files (`td.ui.being`, `BeingSprites`, `BeingPose`,
   `EnemyRosterSheets.java`): the picked material, the picked motion, the rank bands, the affix hook and its priority,
   built from the pilots' draft. Every other design still draws as before until its family's turn.
3. **family.** One `*Beings` file: every look in it, every rank, stride, cast, death and the ghost, drafted in one
   sheet, then rounds. Judged on its roster sheet, the print, a walk film at 1x and 2x, and in play on its own level
   beside the towers' effects. Families share no file; at most three at once.
4. **wrapup.** Rebase onto main; the picture judge's review of the families done, against the request and the pick; one Fable review of their code; the line-up
   rendered again; look checks (`TowerArtSheets docs/art looks`); `--full` once; one live pass; the request's
   "Families" table and a row in `FEATURE-board-clarity.md`; `TODO.md` entries closed only where fixed;
   `docs/CONTENT.md` "Looks like" where a look reads differently now.

## What to ask of a being

`jtd-visual-polish`, "What to ask of what stands", and:

- Is it still the creature a player knows? Old beside new at 1x and 2x.
- Is its face there from every facing that shows it?
- Through a whole turn, does every part keep its place, does none pass through another or jump in front of it, and
  does a cut plane keep its tone? Read the turn print first (parts that overlap and swap order, and planes that change
  tone, between neighbouring facings), then the turn sheet at 2x: eight facings with the back, and each facing the
  print names.
- Do its feet stay planted? Does it run if it is fast?
- Are its ranks told apart: three bands at 1x, five steps at 2x, without colour?
- With an affix look, is it its own kind first and the affix second?
- In a file of twenty mixed enemies at 1x, is each told apart, and are bars and signs still clear?

## Agents and cost

Sonnet gathers and renders the audit. Opus draws, one builder a family: the foundation at effort `high`, a family at `medium`; the picture
judge of `jtd-visual-polish` step 5 reviews each from ready films, the turn print and the turn sheet, and names the
weak spots of the audit and the bosses' triage, whose touch and redraw rows the owner confirms. In wrapup the picture
judge reviews the whole from the final sheets, and Fable reads the code once. Effort is passed on every Agent call. A build, a render or a speed run is a command, never an agent.
Only the session that leads the work runs `td.PerformanceHarness`, with no agent alive.
