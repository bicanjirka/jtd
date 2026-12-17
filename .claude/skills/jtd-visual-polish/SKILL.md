---
name: jtd-visual-polish
description: How jTD's visuals are redrawn and polished - brief, flat style, films, in-play pictures, strict review rounds, speed check - with the Mortar's blasts as the benchmark. Use whenever asked to improve, redraw, polish, uplift or design how anything on the board looks (a shot, trail, blast, effect, ground, tower, enemy, sign), or to review such work.
---

# Polishing a visual

The bar is the Mortar's blasts: `docs/art/benchmark-blasts.png`, and `td.ui.tower`'s `FireballArt`, `TarBlastArt`,
`CryoBlastArt`. The style is in `docs/UI.md`, section 8, "The flat style". New work is put beside that picture and must
hold up.

## The order

1. **See today's.** Film it frame by frame, enlarged and at true size, and in play among enemies. Write down what is
   wrong with each kind in one line. Look at its neighbours too: redraw
   small ones that clash with the new look and name them in the commit and the report; only point out larger ones.
2. **Write the brief**: what each thing must *say* (what it is, how strong, where it reaches), what stays (rules, radii, timing the
   game decides), what it is judged by. Give the aim, not the shapes: whoever draws it invents the look.
3. **Draft every kind quickly**, in one sheet, before polishing any. A family is judged side by side. Show the owner a
   moving draft before turning a look down or polishing far in a new direction.
4. **Rounds.** Render, look at every frame, list faults by kind and moment, redraw. Expect three or more. A fault is
   fixed at its cause and looked for in its siblings.
5. **A strict reviewer who did not draw it** sees films and in-play pictures, the brief and the owner's decisions,
   never the drawer's opinion. Its findings name kind, seed and moment.
6. **Speed last** (below), then `mvn verify`, art sheets, one live pass.

## What to look at

- **Frame by frame** at 30 a second and 3x size, not only ten moments: flickers and faces last two frames.
- **Several seeds.** One good seed hides a bad one, and siblings must not look copied.
- **True size, in play**, in a crowd, on the darkest and the lightest level, several at once, at 1x and 2x zoom.
- **Real speed and fast speed** (3.3x), where a short moment has only a few frames.
- **Old beside new**, at the same scale and radii. "Before" is built from the commit before the work; check it is.
- Judge stills from PNG frames; a GIF's palette adds bands the game does not have.

`PreviewBoard` (`jtd-run`) records in play. For a look alone, write a small scratch film tool that paints one draw
record per frame into `<dir>/<KIND>/000.png`, and lay the films out with `films.py` here:

```bash
python .claude/skills/jtd-visual-polish/films.py sheet <films> <out.png> [moments=10] [tile=190]        # a row a kind
python .claude/skills/jtd-visual-polish/films.py compare <old films> <new films> <out.gif> [speed=1]    # old above new, real time
```

A painter that keeps pictures must run inside `KeptPictures`; scratch tools reach it by reflection, and nothing scratch
is committed.

## What to ask of every frame

- What else does this look like? A face (two dots over a curve), a badge, a plate, a flower, a starfish, a football, a
  target, a string of beads, an insect were all found in drafts. Redraw it.
- Can one thing be counted as two? A puff the size and tone of the shell before it reads as a second shell.
- Is it told by its silhouette alone, without colour?
- Does every part move, with no step, pop, swap or sudden end? Does anything show before its cause?
- Does its reach show at the true radius?
- Is it seen on the darkest floor? Can the enemies in it be seen again quickly?
- Is the rank right beside its siblings? What comes many a second must be small and calm; only the rare may be large.

## Speed

Look first, then speed. Judge on the board a real game has, never on a board full of one thing: the Mortar's art on
`few-mortars`, five of them. Ask what a real game holds before a stress loadout limits a look, and report those that are
over. What is alike in many frames is a kept picture; what must move smoothly is filled live; decide by measuring
(`td.PerformanceHarness`, `docs/TOOLING.md`), with the baseline from the commit before.

## Report

Films of old beside new, a sheet of seeds, one clip in play; what each kind says now; times before and after; what is
weakest; what was not checked; weak neighbours seen on the way. `docs/features/FEATURE-board-clarity.md`, "Redrawn one family at a
time", takes the family's new state and those neighbours.
