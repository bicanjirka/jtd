# Brief: a Nuke built from moving parts

**Status:** not started. This is the prompt for the agent that does it: Opus at medium effort, one session.

You are the owner and long-term maintainer of jTD, a Java 25 Swing tower defence; its design is yours. Technical debt paid
today multiplies in value over time.

## Task
Make the Mortar's Nuke move smoothly. Today its explosion is a slideshow of still pictures. Rebuild it from parts that each move in
every frame. Keep how it looks.

What the game's owner said:
- "The explosion is not smooth at all and I don't like it."
- "I like the current visually, but I prefer moving parts over one still image."
- "I liked the previous smoothness much better."
- "I would like to have nuke majestic and smooth."

So the look of today is the target, and the motion of the version before it is the reference. This is no redesign: the flat fire tones, the puffs'
three-tone shading, the stem, the pale disc, the mound of fire at the foot and the shock's ring all stay recognisable.

## Where to work
Make a worktree and a branch `nuke-moving-parts` from the latest `main`. Leave other worktrees alone, since other sessions may use them. Don't merge
or push: the owner looks at the result first.

Read first: `CLAUDE.md`, `docs/DESIGN.md`, `docs/UI.md`, `src/main/java/td/ui/CLAUDE.md`, and the `CLAUDE.md` of every package you change.

## What is known (checked in the code and measured on Dec 16 2026)
- `td.ui.tower.NukeBlastArt` draws it; `BlastArt` calls `paint` (what stands) and `ground` (what lies); `MortarEffectFrameBuilder` builds its
  `BlastDraw`, whose `progress` runs from 0 to 1 over 3 seconds (`MomentLength.LINGER`).
- `GROWTH_STEPS = 12` gives 13 pictures over those 3 seconds. One picture stands for 0.1 s at the start and 0.36 s at the end. Between two pictures only the
  fade at the very end moves.
- The cap stops growing after about 1.3 s (`Growth.rise`). After that it only cools and fades. Its puffs never move against each other, so more steps
  alone would still look stiff.
- The first two pictures show a glow with a straight, cut-off lower edge: `extent` is too small for it.
- The version before is in git: `git show 2d6d69897^:src/main/java/td/ui/tower/NukeBlastArt.java`. It was drawn anew every frame, its cap's two rings
  of puffs turned (`roll`), and it rose slowly. Take its motion, not its colours or its smoke.
- Cost of one Nuke at 2x: 0.2-0.5 ms placed as kept pictures, 2-4 ms drawn wholly anew (ground 0.3-1.3, mushroom 1.6-2.8).
- The slowest 1 % of frames at 2x was 13.7 ms on the harness's `nukes` board (50 Mortars, several Nukes at once) and 12.1 ms on the normal full board.
  The limit is 16 ms.
- A sheet of today's 13 pictures is `today.png` beside this file. A scratch class in the package `td.ui.tower` made it and took the times: inside
  `KeptPictures.paint` it calls `NukeBlastArt.ground` and `paint` with a `BlastDraw` (a cell of 40 pixels, an edge of 2.5 cells) at each step's progress;
  under a slightly sheared transform `Stamps` draws live instead of placing.

## How I would build it
This is a direction, not an order; take a better way if you find one, and say why.
- Keep small parts as pictures and work out their motion anew in every frame: a puff, the stem, the glows, the fire on the ground. The boss fights became
  fast that way. Examples: the trees in `td.ui.enemy.LandslideEndArt` (a kept stamp in fine steps of size, placed anew each frame), the large glows in
  `td.ui.paint.Glows` (scaled without smoothing from one large picture), and `td.ui.tower.WardLineArt` (only the tiles a line crosses).
- `Stamps.paint` places a picture on whole device pixels. Slow movement may visibly jump by a pixel; judge it in motion and solve it if it shows.
- Scaling a picture with smoothing costs several times as much as placing it. Compare a few kept sizes of a puff with drawing its few flat ovals live.
- Colours cool over time. Avoid visible colour steps, for example by laying the cooled picture over the hot one with a rising alpha.
- Kept pictures share one shelf with a pixel budget (`Stamps.PIXEL_BUDGET`). Don't crowd out the others.

## How it must move
- No part stands still or jumps while the Nuke shows, at normal, fast and super-fast game speed.
- The cap rolls: puffs rise in the middle, turn outward over the top and sink at the rim.
- It keeps rising and widening to the end, quickly at first and then ever more slowly. It is heavy and calm, never jittery.
- The stages flow into each other: white flash, fireball, stem and cap, cooling, and an end in which the puffs drift apart and thin out instead of
  the whole cloud fading in place.
- Everything follows from `progress` and the blast's `seed`, with nothing stored between frames. When the game is paused, the Nuke stands.

## What stays as it is
- The rules: damage, radius, fallout, radiation, the 3 seconds.
- The size, roughly, and that every Nuke shows in full. If bigger would be much better, show it as a picture for the owner to decide; don't build it in.
- The light over the board (`BoardLightClock`, `BoardLightPainter`), which is limited to one brightening a second to protect the player's eyes.
- What lies on the ground is painted under what stands, and the cloud above it.
- The art style: few clean masses in flat tones, no texture, no line detail, calm motion.

## Speed
- Measure before you change anything and again at the end, on the same cores with nothing else running:
  `mvn -q compile exec:java -Dexec.mainClass=td.PerformanceHarness -Dexec.args="nukes --draws"`, and once the default board and `nukes --shares`.
  On this hybrid CPU pin the runs to the fast cores (logical 0-11); exit code 2 means the machine was slow, so run it again.
- The harness's limits hold on both boards: paint 16 ms at 2x and 12 ms at 1x, frame build 2 ms and 1 MB. Aim for about 1 ms a Nuke at 2x.
- The harness prints a `Game:` line, a proof of the game it played. It must be the same before and after, since this changes only drawing.
- If smooth motion does not fit with many Nukes at once, simplify the older Nukes and keep the newest whole. Never go back to still pictures for all.

## Steps
1. Build the motion in the simplest way, drawn live if need be, until it looks right. Make a strip of frames and a GIF of old beside new.
2. Make it fast with kept parts, and compare with step 1: it should look the same.
3. Remove what is no longer used (`GROWTH_STEPS`, `Look`, `stepOf` and so on). Keep `NukeBlastArt` readable: split it if it grows past one job.
4. Update the texts that became false, such as the Nuke's figure in `TODO.md` under "Paint families over their share at 2x".

Commit after each step that stands on its own, with `mvn verify` at exit 0 before every commit. Commit subjects are imperative, capitalised and without a
full stop; no attribution footer. Looks get no test (`CLAUDE.md`, "Tests"); check them once with renders. `PreviewBoard` in
`.claude/skills/run-jtd` renders the board without a window.

At the end play one Nuke in the live game (`run-jtd` skill) at normal and at super-fast speed and look at it. If auto mode or the owner blocks a
command, stop that part and report the exact message; don't try the same thing another way.

This brief and its picture go once the rework is accepted, with the Nuke's entry in `TODO.md`.

## Report
Plain full sentences, the main point first: how it moves now, the GIF and the strip with their full paths, the times before and after in a small
table, what differs from today's look, what you could not check, and anything the owner should decide.
