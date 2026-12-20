---
name: jtd-visual-polish-of-tower
description: Polish one whole jTD tower part by part (inventory, body, cues, shots, grounds, abilities, wrapup) or all at once - which nodes show on the board, a flat body whose tiers accent their free nodes, its picks' looks, shots, grounds and spells - built round the looks that already shipped. Use when asked to polish, redraw or review how a whole tower looks ("/jtd-visual-polish-of-tower mortar body"); one shot, blast or effect alone goes to jtd-visual-polish.
---

# Polishing a whole tower

Args: `<tower> [part]`, part = `inventory | body | cues | shots | grounds | abilities | wrapup | all` (default: the first
part its row in `docs/features/FEATURE-tower-visual-polish.md` does not show done). Parts go in that order; each is
committed alone and ends in a report. `all` runs them in one session and stops only where "Stops" says.

This skill says what a tower consists of, in which order it is polished and whether each piece should be there. How a
piece is drawn, looked at, reviewed, timed and reported is `jtd-visual-polish`: load it with every part that draws, and
run the part as one of its families. The style is `docs/UI.md`, "The flat style". Neither is restated here.

## Fixed rules

- **Build round what shipped.** The looks under "Shipped" in the feature doc, and in
  `docs/features/FEATURE-board-clarity.md`, "Redrawn one family at a time", are liked and stay. Alone, this skill changes
  only where one meets the new body: its anchor, its start, a tone at the muzzle. The body bends first. A change to a
  shipped look's shape, colours or timing is proposed only when no body fits, with one in-play clip and the reason, and
  waits for the owner's yes.
- **A node shows on the board only if** the player acts on it (a charge ready, a state), or it tells apart two towers
  of one type that play differently (a fork, a pick, a captive), or something seen on the board would have no cause
  without it (a fourth shot that looks different). A plain stat gets nothing of its own; its tier's part may take it
  in. The default is no: the Info pane says what a tower owns.
- **Alike nodes are treated alike:** the members of a cluster, the sides of a fork, a stat and its second step. A node
  that shows where its sibling does not is a finding: the player must never wonder whether one was forgotten.
- **Mostly today's patterns.** Validate what nodes show now, fill the gaps, add little.
- **The body is redrawn flat** and keeps what the game reads from it: its identity colour (`docs/UI.md`, section 5), a
  head that aims, every state of `TowerLife`, every lamp state. Straight edges stay straight. It glows only where the
  player acts; nothing glows or moves idle for its own sake.
- **Tiers:** the footing carries one tier ladder, the same on every tower, so tiers compare across the board. The first
  tower designs it; a later tower reuses it and never redraws it. Above it, each tier changes one part of the body
  toward its free node: a mechanic gets a part of its own, a stat reshapes a part that is there (a longer barrel for
  range). Never a new part for a stat.
- **Lore first.** A brief starts from the tower's lines in `docs/CONTENT.md`, "Tower lore": the body, each pick's look
  and each creature come from what the tower is.
- **Off the board, follow.** The buy tile and the Info pane show the tower's flat mark (`TowerMarks`), not its body;
  `wrapup` looks whether it still fits. A node's pictogram is touched only where its board visual was added, removed or
  changed shape. Every miss, weak spot or candidate seen off the board goes into `TODO.md` (**Where**, **Approach**)
  for the owner to verify, never fixed in passing.

## Stops

- After `inventory`: every row that **adds** a visual to a node that has none or **removes** one, and every lore line
  proposed, in one popup, each with a render of today's beside the proposal. Keep and redraw go ahead.
- In `body`: the moving draft, before polishing far (`jtd-visual-polish`, step 3).
- Anywhere: a change to a shipped look, as above.

## The parts

1. **inventory.** Draws nothing.
   - Read the tower's class, tree and sub-package `CLAUDE.md`, its `docs/CONTENT.md` row, its `*Works`, `*Poses` and
     `*EffectFrameBuilder` in `td.ui.tower` and that package's `CLAUDE.md`.
   - Render today's tower fresh with `PreviewBoard` (`jtd-run`; `gates off`, `upgrade`, `bars`): one at each tier in a
     row, each pick's look, and each node bought alone beside a tower of its tier without it. The sheets in `docs/art`
     may be out of date.
   - Write `docs/features/tower-visual-polish/<tower>.md`: one row per node, the free ones too, and per thing that is
     no node (idle life, each lamp state, the gauge, jammed, sold):

     | Tier | Node | Kind | Shows today | Test | Verdict | Part |
     |---|---|---|---|---|---|---|

     Kind is free, stat, ability or pick. Shows today is a cue, a look, an effect, a ground, or nothing. Test is the
     rule above that holds, or none. Verdict is keep, redraw, add, remove, or shipped.
   - Read the tower's lore lines against its mechanics; propose one where a look or a creature has none or its line
     no longer fits.
2. **body.** The footing, the five tiers and every pick's look as one family, drafted in one sheet. Judge by the generic
   skill's "What to ask of what stands", in play beside the tower's shipped effects. `td/ui/tower/CLAUDE.md`, "Drawing
   a look", is how it is built. The first tower's body, once approved, becomes the bar for bodies: its sheet goes to
   `docs/art/benchmark-tower.png` and `docs/UI.md`, "The flat style", names it.
3. **cues.** What nodes put on the body, by the table's verdicts, with idle life, lamps and glows. Look at each alone
   and at the fullest set one tree allows at once.
4. **shots.** Shots and hits, every round and kind the tree gives.
5. **grounds.** What its shots and spells leave.
6. **abilities.** Spells and creatures. What is rare may be large.
7. **wrapup.** Art sheets and their look checks; the harness with `--full`; one live pass that also looks at the tile,
   the Info pane and the pictograms; the tower's row in the feature doc; the `TODO.md` entries; `docs/CONTENT.md`
   where a tier or a look reads differently now. Cut the tower's inventory file to the rows whose verdict changed
   something.

A part with no row left for it is skipped in one line of the report. A part's report adds to the generic one the
table's rows it closed and what it left for a later part.
