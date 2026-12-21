---
name: jtd-visual-polish
description: How jTD's visuals are redrawn and polished - brief, flat style, films, in-play pictures, strict review rounds, speed check - with the Mortar's blasts as the benchmark. Use whenever asked to improve, redraw, polish, uplift or design how anything on the board looks (a shot, trail, blast, effect, ground, tower, enemy, sign), or to review such work. A whole tower goes through jtd-visual-polish-of-tower, which uses this skill for each of its parts.
---

# Polishing a visual

The bar is the Mortar's blasts: `docs/art/benchmark-blasts.png`, and `td.ui.tower`'s `FireballArt`, `TarBlastArt`,
`CryoBlastArt`. The style is in `docs/UI.md`, section 8, "The flat style". New work is put beside that picture and must
hold up.

## Two sizes

- **A single look** (one shot, one sign, one small effect): the order below without the reviewer of step 5; the builder looks
  frame by frame, records one in-play clip and shows the owner a GIF of old beside new. The owner's eye is the bar.
- **A family** (several kinds judged side by side, such as a tower's blasts): the whole order.

## The order

1. **See today's.** Build "before" once: `git worktree add <job>/before <commit>` of the commit before the work, compile it
   once, film it once into `<job>/old/`, and take the speed baseline from it. Its hash is the first line of
   `<job>/journal.md`. There are only two builds, `before` and the work's own. Write down what is wrong with each kind in
   one line. Look at its neighbours too: redraw small ones that clash with the new look and name them in the commit and
   the report; only point out larger ones. Ask first whether it should be there at all: what no player acts on, tells
   two things apart by or needs as the cause of something seen is a candidate to remove, not to redraw, and removing
   it is the owner's yes. What this skill has shipped (`docs/features/FEATURE-board-clarity.md`, "Redrawn one family at
   a time") is not redone: new work is built round it, and a change to its shape, colours or timing is the owner's yes.
2. **Write the brief**: what each thing must *say* (what it is, how strong, where it reaches), what stays (rules, radii, timing the
   game decides), what it is judged by. Give the aim, not the shapes: whoever draws it invents the look.
3. **Draft every kind quickly**, in one sheet, before polishing any. A family is judged side by side. Show the owner a
   moving draft before turning a look down or polishing far in a new direction.
4. **Rounds.** Render into `<job>/new/`, look (budget below), list faults by kind and moment, redraw. Expect three or
   more. A fault is fixed at its cause and looked for in its siblings. Each round overwrites `<job>/new/`, `draft.gif`
   and `final.gif`; a variant dropped is kept on a side branch, not as a copy of files.
5. **A strict reviewer who did not draw it** reads the builder's worktree and `<job>/old/` and `<job>/new/`, never a copy
   of the repo; it sees the films, the in-play records, the brief and the owner's decisions, never the drawer's opinion.
   It is Opus, and gets every film ready made, frame by frame: a reviewer that renders its own costs many times more. A
   loading, a shot and a change of state are always among them, since a swap or a jump shows nowhere else.
   Its findings name kind, seed and moment and go to the builder; whoever runs the work looks only at the final sheet
   and GIF.
6. **Speed last** (below), then `mvn verify`, art sheets, one live pass.
7. **Clear up after the owner's yes.** Ask the owner at the end whether the films can go; on yes run
   `git worktree remove <job>/before` (and `<job>/work` where there is one), then `films.py clean <job>`, which refuses
   while a worktree is in the job's folder. The journal and measurements stay; a picture goes into
   `docs/art/` only when it becomes the new bar. A later polish builds its own "before" from git.

## What to look at

A picture read stays in context for every later turn, so looking has a budget. Read sheets, never numbered frames one
by one.

- **Every round, text first:** `films.py motion` over the kinds that changed prints each film's change frame by frame
  and the frames that jump out of it: a pop, a swap, a step, a sudden end. It picks where to look and never clears a
  film: a wrong shape or colour changes nothing in it.
- **Then about ten pictures:** the kinds that changed, one seed, at 3x (`films.py frames from= to=`) round each moment
  `motion` named, and the first and last frames; every frame of a film only at the draft. Then one seeds sheet
  (`films.py sheet` over `<KIND>-s<seed>` folders) at the two or three risky moments (`at=`): one good seed hides a bad
  one, and siblings must not look copied.
- **At the draft and at the end only:** the family sheet; in play; old beside new (`compare`), at real speed and at
  fast speed (`speed=3.3`), where a short moment has only a few frames.
- **In play** is `PreviewBoard record` (`jtd-run`) with `crop` on the moment, in a crowd, on the darkest and the lightest
  level, several at once, at 1x and 2x zoom. True size is judged there. Never a loop of `tick` and `render`.
- **Old beside new** at the same scale and radii, from `<job>/old/`.
- Judge stills from PNG frames; a GIF's palette adds bands the game does not have.

**Films come from the game.** What shows on an enemy, a shot, a hit or a ground is filmed on a stage (`jtd-run`, "The
stage"): `stage`, `put` the enemy, `place` the tower, `follow` it and `record ... frames=<job>/new/<KIND>`; several `put`
of one enemy are its seeds. A film of a standing enemy is the one `motion` reads well, since a walker scrolls the floor.
Only a look the game cannot bring to a chosen moment (a blast at a given progress, each kind of a family in one row) gets
a small scratch film tool that paints its draw record a frame at a time into `<dir>/<KIND>/000.png`
(`<KIND>-s<seed>` for several seeds). Lay films and single pictures out with `films.py` here, never with PIL code of
your own:

```bash
python .claude/skills/jtd-visual-polish/films.py motion <films> [kinds=A,B] [jump=4]                    # text: where it jumps
python .claude/skills/jtd-visual-polish/films.py frames <films> <out.png> [kinds=A,B] [from=0] [to=end]   # consecutive frames
python .claude/skills/jtd-visual-polish/films.py sheet <films> <out.png> [kinds=A,B] [moments=8] [at=0.1,0.3]
python .claude/skills/jtd-visual-polish/films.py compare <old films> <new films> <out.gif> [kinds=A,B] [speed=1]
python .claude/skills/jtd-visual-polish/films.py tile <out.png> <pictures or globs> [crop=x,y,w,h] [zoom=2] [labels=a,b]
python .claude/skills/jtd-visual-polish/films.py clean <job>                                         # step 7 only
```

A painter that keeps pictures must run inside `KeptPictures`; scratch tools reach it by reflection, and nothing scratch
is committed.

## What to ask of every frame

- Does it look like the real thing it is named for? Name what makes a real one known (a flare: a burning stick, hard light,
  sparks) and look for each.
- When does it move, and for whom? What moves for nobody is still.
- What else does this look like? A face (two dots over a curve), a badge, a plate, a flower, a starfish, a football, a
  target, a string of beads, an insect were all found in drafts. Redraw it.
- Can one thing be counted as two? A puff the size and tone of the shell before it reads as a second shell.
- Is it told by its silhouette alone, without colour?
- Does every part move, with no step, pop, swap or sudden end? Does anything show before its cause?
- Does its reach show at the true radius?
- Is it seen on the darkest floor? Can the enemies in it be seen again quickly?
- Is the rank right beside its siblings? What comes many a second must be small and calm; only the rare may be large.

## What to ask of what stands

A tower, an enemy, anything that lasts is judged from stills in a sheet and one clip in play, not from films.

- List first every state and mark it can show. Is each still told, and the fullest set it can carry at once?
- Are its tiers or ranks told apart side by side, without colour, at 1x and at 0.5x?
- Is it calm? Nothing glows that no player acts on, in a fight nothing moves that means nothing (a tower's one small
  movement is for between waves), and what persists stays inside rule 5's saturation.
- In a dense block of its kind and under `squint`, is each still one thing, and are the enemies beside it still seen?
- Beside its own shots, hits and grounds in play, is it one style with them?
- Does it clear the look checks under every level's light (`TowerArtSheets docs/art looks`)?
- Do its buy tile and Info pane still agree with the board?

## Speed

Look first, then speed. Run `td.PerformanceHarness --store` before the first change, with `pick=<node id>` for a node the
default board lacks; after each round the same run without `--store`, and do what its last lines say; `--full` once at the
end (`docs/TOOLING.md`, "Which run when"). A crowd loadout (`only=`, `nukes`) tells what a look costs among many of its
kind: report it, don't limit a look by it. What is alike in many frames is a kept picture; what must move smoothly is
filled live; decide by measuring.

`--draws` says what each kind of draw takes, in play and in the held frames of a boss's turn, when no tick runs and every
shot, blast and flame stands still. Judge both tables: an effect that is cheap in play because it is short can be held for
144 frames. Such an effect goes through `StillPictures`. Its box must hold the widest glow, or the picture is cut off
without a sign: paint a few hundred random records with the build in `<job>/before` and with the new one, each record
several times over so that its picture is kept, and compare the pixels. A difference up to 5 of 255 is rounding.

**What a look costs** at 2x, to draft by (2026-12-20; orders of size, not limits):

- A soft light or any see-through area costs by its area: 0.2 ms at a radius of 2.5 cells, 0.7 at 5. One inside another
  is paid twice. An opaque area costs less than half of that.
- A broad see-through stroke on a circle of 6 cells and more is 0.3 ms, a hairline ring by `GroundMarks` 0.06.
- Small sharp shapes are cheap: a missile with its tail 0.07, a shell 0.1, a tower's body, which is kept, 0.03. Large
  moving ones are not: a blast's ground 0.3 to 0.7, a Scorcher's flame 1.3, a Nuke 3.
- What widens or grows walks a new picture at every step, and the first sight of each is most of what it costs.
- Turning antialiasing off made a large fill dearer, not cheaper; leaving out the clear corners of a round light gained
  nothing, since a clear pixel costs little. Only a ring's clear middle is worth leaving out.

## Report

Films of old beside new, a sheet of seeds, one clip in play; what each kind says now; times before and after; what is
weakest; what was not checked; weak neighbours seen on the way. `docs/features/FEATURE-board-clarity.md`, "Redrawn one family at a
time", takes the family's new state and those neighbours.
