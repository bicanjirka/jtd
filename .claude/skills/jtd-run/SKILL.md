---
name: jtd-run
description: Build, run and drive jTD (the Swing tower-defense app) to check what tests can't - Swing wiring (clicks, hover, panel text and layout) in the live window, and board visuals rendered headless - and trace what happens to an enemy tick by tick (every hit and its reduction steps, effect, heal, cast and its end) in a live game, or attach the IDE debugger to one. Use when asked to start jTD, screenshot it, click something in it, visually verify a UI or board-rendering change, or find out why an enemy or tower behaved as it did in play.
---

## Pick the cheapest check

1. A rule or a number: a test (`GameEngineTest`), or the balance pipeline (`docs/BALANCE.md`). Not this skill.
2. How the board looks (shapes, markers, beams, rings): `PreviewBoard` / `PreviewEnemy`.
   Headless, deterministic, one PNG.
3. Swing wiring (input routing, hover, panel text and layout, selection, keys): `Driver`, the
   live window.

Never re-check live what a test already asserts, and never write a test only to spare a look its
live check: a look gets no test (root `CLAUDE.md`, "Tests"). One `Driver` pass per feature, after its last
phase, as one script. Assert with `text`, `state` and `enemies`; screenshot only what must be
seen, and prefer `ssboard` crops. When a step misbehaves, read `GOTCHAS.md` in this directory.

## Build (once per session)

```bash
mvn -q package -DskipTests
mvn -q dependency:build-classpath -Dmdep.outputFile=target/runtime-classpath.txt
javac -proc:none -cp "target/classes;$(cat target/runtime-classpath.txt)" -d .claude/skills/jtd-run .claude/skills/jtd-run/*.java .claude/skills/jtd-run/td/*.java .claude/skills/jtd-run/td/ui/*.java .claude/skills/jtd-run/td/ui/*/*.java
CP="target/classes;.claude/skills/jtd-run;$(cat target/runtime-classpath.txt)"
```

`Driver` needs a real display; the previews don't. Put screenshots under
`.claude/skills/jtd-run/shots/` (gitignored).

## Driver - the live window

`cat <<'EOF' | java -cp "$CP" Driver` with one command per line; `#` starts a comment; it exits
on `quit` or end of input.

A tower in a fight starts the same way every time: no shop key, no board cell and no wave of your own.

```
level 0
setlives 1000
setcredits 5000
gates off                 # every tier's nodes buyable at once
place aerie               # by the entrance, placed, checked and selected
node aerie.release        # node ids only; tiers need no buying with gates off
pointer 300 300           # off the node, or its popup covers the board
script 20 knight          # enemies at the entrance now; never `key h` and a wait for a wave
waitfor ticks 120
```

The game's own waves walk a long way before they reach anything; spawn with `script` instead. A script
names an enemy (`knight`, `walker`), never a rank alone (`grunt` is a rank). Every robot key takes the
window's OS focus first (a title-bar click) and refuses with `ERROR` when it can't, so a key never types
into another window; `place` presses its shop key the same way, and `click` and `gates` need no focus.

| command | what it does |
|---|---|
| `level <n>` | Loads built-in level `n` (0 The Amber Hive, 1 The Labyrinth, 2 The Last Hour, 3 The Storm Ridge, 4 The Rift, 5 Iron Crossing) and waits until it is installed. |
| `menu` | Back to level select, skipping the confirm dialog. Asynchronous: `sleep` after it. |
| `list [filter]` | Clickable and hoverable components as `index: Class "label"`; a filter keeps matching lines with their real indices (`list sheetpane`, `list statusicon`). Indices shift when a panel is added or removed, so look one up before using it. What is open on the popup layer (a confirmation's buttons) is listed last. |
| `click <n>` | Clicks component `n`. |
| `clicktext <text>` | Clicks the first showing button whose text contains `text`, such as a confirmation's `Downgrade`. |
| `hover <n> [dx dy]` | Moves the pointer onto component `n` so its hover fires; `dx dy` picks a point inside it, such as a wave-preview slot. |
| `pointer <x> <y>` | Walks the pointer to window pixel (x, y) in small steps, so panes and popups see it enter and leave. For what has no component of its own, such as a tooltip; read the pixel off an `ss`. |
| `clickat <x> <y>` | `pointer` to window pixel (x, y), then a left click there: for a popup with no index, such as the script field's suggestion list. |
| `rclickat <x> <y>` | `pointer` to window pixel (x, y), then a right click there. |
| `text <n>` | Prints a text component's full content. Use it on the Info pane instead of a screenshot. |
| `key <c>` | Presses a key or chord through `Robot`: `q w e r t y u` build a tower, `space` pause (or play on and send the waiting wave), `h j k` normal/fast/super fast (each sends a waiting wave), `delete` sells the selected tower, `m` menu, `z` the last wave again, `x` the level again and `esc` the menu opened or closed, and once the level is over the results sheet lifted or back, `n` damage numbers Off, Auto, All; with Dev on (below) `ctrl+shift+d` opens the dev panel and `ctrl+shift+w` the wave panel; `alt+<letter>` runs a dev panel control (`alt+h` lists them in the Info pane; `alt+a` focuses the damage numbers' knobs, `alt+shift+a` lists every knob, `alt+z` puts them back to their defaults). A part is one character or a `KeyEvent` name without `VK_` (`enter`, `esc`, `tab`, `space`, `delete`, `period`, `comma`, `left`, `f5`); an unknown name prints `ERROR` and presses nothing. |
| `keydown <k>`, `keyup <k>` | Holds one key down or lets it go, for what shows only while a key is held: `keydown alt`, `ss`, `keyup alt` for the dev panel's chips. |
| `focus` | Prints what has the keyboard focus: a field, or the frame (the board's keys). |
| `type <text>` | Replaces the focused text field's content, such as a dev panel field after `key alt+s`; `key enter` then applies it. |
| `devlabels` | Prints the dev panel's texts: its captions, what is selected, the pointer and clicked cells, a script's problem and, last, what the last control answered. |
| `place <type> [x y]` | Builds a tower (`TowerFactory.Type` name, any case) through its shop key and a board click, waits until it stands and selects it. Without a cell it takes the free buildable cell nearest the first path a few cells after it enters the board. Prints `ERROR` when the cell is taken or nothing was built. |
| `dev on`, `dev off` | The settings' Developer tools switch, whatever it was; on the menu or in a level. |
| `gates off`, `gates on` | The dev panel's Ignore gates, so every tier's nodes can be bought at once and its free node is held. |
| `node <id>` | Robot-clicks the selected tower's upgrade node with that id (`aerie.release`), buying it as a player does. Tiers are not nodes: open them with `gates off`. The pointer stays on the node, so its popup covers the board until a `pointer` moves it off. |
| `boardclick <x> <y>` | Clicks board cell (x, y): places the tower chosen with `key`, or selects a tower. A placement lands a moment later; `place` waits for it. |
| `clickenemy [n]` | Clicks where the `n`-th alive enemy is now and prints its effects. |
| `enemies` | One line per enemy: alive index, `#id` (the one its trace lines carry), catalog id, rank, health, board px, effects, fate. |
| `trace [#id]` | Prints this run's `OBSERVE` lines from its session log: every observed enemy's, or one id's. |
| `spawn <id> [rank]` | Spawns a catalog id (a wave token, such as `knight` for the Knight) at the path start. |
| `script <wave script>` | Spawns a wave script on the first path as the dev spawn box does, Grunt by default, so brackets, affixes and shapes show (`script soldier armored (2 shielded knight)`). A bad script prints `ERROR` and the problem. |
| `effect <kind> [ticks] [<field>=<v>] [ice=<kind>] [on=<i>]` | Puts an effect (`chill`, `burn`, `poison`, `freeze`, `shield`, `invisible`, `heal`, `vulnerable`, `revealed`, `sundered`, `exposed`, `priority`, `dazed`, `doom`, `blight`, `backlash`, `sprinting`) on every alive enemy, or on alive enemy `i`. A field is the dev panel's, named by the letters of its label (`slow=70` for "Slow %"); an unknown one prints the fields. `ice=frost`, `ruby` or `shade` picks a freeze's ice. |
| `hurt <percent>` | Hits every enemy, its shields included, until no more than that share of its health is left: a boss's phases. A boss stops where each phase begins until its next tick, so `tick` and `hurt` again. `PreviewBoard` has it too. |
| `kill` | Deals lethal damage to every enemy through the real hit path, so on-death abilities fire. |
| `setcredits <n>`, `setlives <n>` | Economy cheats. |
| `waitfor ticks <n> [ms]` | Waits until the game clock advances `n` ticks (20 per second; pausing stops it). |
| `waitfor alive <n> [ms]` | Waits until exactly `n` enemies are alive. |
| `waitfor text <n> <substring>` | Waits until text component `n` contains the substring. |
| `ss <path>` | Screenshots the whole window. |
| `ssboard <path> <x> <y> <w> <h> [zoom]` | Screenshots a block of board cells, zoomed (x3 by default), for glyphs and markers. |
| `resize <w> <h>` | Resizes the window, as dragging its edge would. |
| `state` | Prints game time, grid size, wave, credits, lives and score. |
| `sleep <ms>` | Last resort; prefer `waitfor`. |
| `quit` | Exits. |

`waitfor` gives up after 20 s by default and prints `TIMEOUT` with the current values.

```bash
cat <<'EOF' | java -cp "$CP" Driver
level 0
setlives 1000
spawn knight elite
waitfor ticks 40
clickenemy 0
list SheetPane   # the Info pane's index, which moves whenever a panel is added
text 62
ssboard .claude/skills/jtd-run/shots/selected.png 0 9 4 4
quit
EOF
```

## The Dev switch

The keys of the dev panel and the wave panel answer only with **Dev on**, the settings' Developer tools switch. Turn it on before
a round is sent, or that round is not measured: `dev on`. It is kept as `dev=on` in `saves/settings.properties` of the folder the game runs in; turn it off again
with `dev off`. One of the two panels is open at a time, in the column left of the board.
With Dev on the wave panel's edits are written into the level's `.waves` file in `src/main/resources`: check
`git status` afterwards.

## Tracing an enemy

The dev panel's Observe makes an enemy write one `OBSERVE t=<tick> #<id> <Name> <Rank> <EVENT> ...` line
per event to the session log until its `END`: `START` (a full stat snapshot), `HIT`/`PERIODIC` with every
reduction step, `DODGE`, `EFFECT` (requested, retimed, blocked, gained, refreshed, stacks, ended...),
`HEAL`, `CAST`, `SPAWN`/`HATCH`, `KILLED`, `END` with totals. What it spawns or hatches into is observed
too. Turn it on with `key alt+m` on a selected enemy (`clickenemy` first), or `key alt+shift+s` before
spawning from the panel's script box (`key alt+s`, `type 2 knight`, `key enter`); `key alt+shift+m`
writes a snapshot of every observed enemy. Then `trace` or `trace #12`. While anything is observed the
game may run slower: a trace never drops a line.

```bash
cat <<'EOF' | java -cp "$CP" Driver
dev on
level 0
key ctrl+shift+d
key alt+shift+s
key alt+s
type knight
key enter
waitfor ticks 200
trace
quit
EOF
```

## Debugging a live game

For a runtime fact that a trace doesn't record, with the IDE open. Follow the `ij-debugger` skill when the session
lists it; its rules hold without it too (logpoint first, side-effect-free expressions, `execute_tool` when the IDE
exposes it). What follows is what jTD adds.

Give the Driver a debug port and enough ticks to attach before it quits. A long `waitfor` needs its own
`ms`, or it gives up at the default. Start it in the background:

```bash
cat <<'EOF' | java -agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=127.0.0.1:5055 -cp "$CP" Driver
level 0
setlives 1000
spawn knight
waitfor ticks 500 40000
enemies
quit
EOF
```

1. Set the logpoint first: `suspendPolicy: NONE`, a `logExpression`, and a `condition` such as
   `gameTime % 40 == 0` on anything that runs every tick.
2. Find the JVM's PID by the port in its command line (`Get-CimInstance Win32_Process -Filter "Name='java.exe'"`),
   then `xdebug_attach_to_process`.
3. Read with `xdebug_control_session` `DRAIN_EVENTS`. It still works after the game has quit.
4. Remove your breakpoints: `xdebug_remove_breakpoints` with `owner: agent`. They outlive the session.

A logpoint keeps the game at its normal tick rate. A breakpoint with `suspendPolicy: ALL` stops the game clock
and the EDT together, so the window freezes and timing-dependent behaviour changes: use it only for a state
no logpoint can show, and prefer a test, where nothing runs against the clock. Measure performance with
`td.PerformanceHarness` or JFR, never under a debugger.

## PreviewBoard - a board scene, headless

`java -cp "$CP" PreviewBoard` reads commands the same way: `levels` (with each floor's colour), `level <n> [floor=<level>]` (on another level's floor),
`say <text>` (prints `SAID <text>`, to tell scenes apart in the output),
`credits <n>`, `lives <n>`, `place <tower> <x> <y>` (a `TowerFactory.Type` name, any case),
`upgrade <x> <y> <node name>` (buys it with every node and tier unlock it needs through the real mechanism, so tick a fight to meet its tier's XP first,
or `gates off` to waive every tier's XP as the dev panel does), `ready <x> <y>` (makes the abilities of the tower
there ready, as the dev panel's Ready abilities does, so what it casts itself casts on its next turns), `cast <tower> <x> <y> [<x2> <y2>]` (the
player casts the spell of that tower type (once it is ready), at the cell `x y`, or drawn from it to `x2 y2`;
give `ready` and `cast` before the next `tick`, or the tower casts it at its own aim first),
`tier <x> <y> <n>` (gives the tower there the XP of tier `n`, so it looks and acts as one that earned it; `gates off` only waives the gates),
`nodes <x> <y>` (its nodes to buy: tier, name, cluster, what each needs first), `select <x> <y>` and `sell <x> <y>` (the tower at a cell, as a click on it or on Sell does; `record` shows it leave), `unselect` (drops the outline a click or a purchase leaves),
`spawn <id> [rank]`, `script <wave script>` (spawns it on the first path as the dev spawn box does, so affixes and shapes show), `crit` (hits every enemy with a crit that takes next to nothing), `effect` and `enemies` (as the Driver's), `zone <kind> <x> <y> [radiusCells] [ticks]`
(a ground zone no tower owns, of any `ZoneKind`: `burning_ground`, `rain`, `jamming_field`...), `wave`, `jump <n>` (clears the board and makes round `n` the next to send, as the dev panel's jump does), `tick <n>`, `kill [id]` (every enemy, or every one of that id),
`grid [off]` (the dev cell grid), `hoverplace <tower> <x> <y> [range cells]` (the placement highlight on a cell, with its range circle),
`aim <source> <x> <y> [<x2> <y2>]|off` (the spell of a source, as a save names it, `MORTAR` or `level.breach`, in the player's hand, aimed at that spot in cells or drawn from the first spot to the second: what the board shows before a cast), `cast` (casts the aim in hand as a click would, on the next tick, and drops it), `click <i>` (clicks alive enemy `i`, which a Beacon's Spotlight then holds in its light), `selfcast off|on` (whether every ready spell casts itself at its own aim, as the balance tools play; on at start, so turn it off to hold an aim through ticks),
`render <path>`, `record <path.gif> <ticks> [frames per tick] [frames=<dir>]` (`frames=` also writes every frame as `<dir>/000.png`..., a film for `films.py`), `zoom <z>`, `crop <x> <y> <w> <h>|off` (board
pixels), `squint [off]`, `numbers <off|auto|all> [word=value ...]` (damage numbers in that mode, with dev panel knobs),
`pace <p>` (the speed the numbers' wall clock sees: 1, 2 or 3), `still <seconds>` (frames with no tick, as a pause
shows them), `state`, `quit`. `tick` advances
the real `GameEngine`, and `render` paints through the real `BoardRenderer` /
`Java2DFrameRenderer` pipeline. The game's luck is seeded, so the same commands show the same fight. Two spawns with no `tick` between them land on the same pixel.

`record` plays the ticks and paints every frame between them (2 per tick by default) as the live board would at 1x,
into a looping GIF and `<path>-strip.png`: up to 18 evenly picked frames side by side, each labelled with its tick.
A boss's turn into a phase, through which no tick runs, is recorded too. Read the strip; the GIF is for a person. For a moment, crop to it and record a few ticks at 3 frames per tick so the
strip holds consecutive frames. `squint` renders stills and recordings grey and blurred: the value check, where the
ground, what stands on it and the effects should read as separate bands. `zoom` and `crop` apply to both. Pass Java a
Windows path (`C:\...`), never `/c/...`, which Java reads as `C:\c\...`.

Damage numbers live on the wall clock in the frame build, so once `numbers` turns them on, one renderer keeps them and
every `tick` builds a frame on it; `pace` is how much wall time a tick takes, as at that speed, and `still` runs the
wall clock alone. `tick` then prints how many numbers are on screen.

```bash
cat <<'EOF' | java -cp "$CP" PreviewBoard
level 0
credits 5000
place sniper 6 11
spawn walker elite
tick 60
render .claude/skills/jtd-run/shots/scene.png
quit
EOF
```

### The stage - one enemy or a few, close up

For how an effect, a shot or a hit looks on an enemy, build a stage rather than a level: no crop is guessed, nothing
walks out of the picture and no wave gets in the way.

- `stage <w> <h> [floor=<level>] [enemies=<level>]`: a board of its own, `w` by `h` cells, one straight lane along its middle row, that
  level's floor and light. Every other cell takes a tower (`place`, `upgrade`, `ready`, `tier` work as on a level); money
  and lives don't run out. It knows every level's own enemies (with `enemies=` that level's alone, where two levels give one id), and has the spells Morale and Breach. Its luck starts over,
  so a stage plays the same whatever came before it.
- `put <id> [rank] [at=<cells>] [side=<cells>] [speed=<share>]`: an enemy `at` cells along the lane, `side` cells off it,
  at that share of its speed. 0, the default, stands still and holds one stride pose. Several `put` of one enemy make a
  seeds sheet: an enemy's look varies by its id, not by the game's luck. The first `put` sends the stage's round, so
  towers are awake as in a fight. It prints the enemy's alive index.
- `follow <i> [w h]` / `follow off`: every frame cropped to `w` by `h` cells (3 by 3 by default) round alive enemy `i`,
  where it is drawn between ticks. It replaces `crop` while on, stays on the enemy once it dies, and does not follow a
  boss's shake. A followed walker scrolls the floor, so film a still one for `films.py motion`.

```bash
cat <<'EOF' | java -cp "$CP" PreviewBoard
stage 9 5 floor=3
place mortar 2 1
put knight elite at=4
put knight elite at=5 side=0.6
effect chill on=0 slow=70
follow 0 4 3
zoom 3
record shots/x.gif 60 3 frames=<job>/new/TAR-s1
enemies
quit
EOF
```

A tower reaches only so far: `enemies` says whether a hit landed before any picture is read.

## LookFilm - one look over its progress, with no fight

For what the game cannot bring to a chosen moment: a blast at a given progress, every kind of a family in one row, a
look at sizes no node gives. The paint is a Java body on stdin, run once a frame inside `KeptPictures` as the board's
painter runs it, compiled into the package `in=` names, so the package-private painters and records are in reach:

```bash
cat <<'EOF' | java -cp "$CP" LookFilm <films> SHATTER in=td.ui.tower frames=16 seeds=3 size=3 zoom=3 floor=3
import td.ui.render.ShatterDraw;
import td.ui.render.EffectLook;
ShatterArt.paint(g, new ShatterDraw(cx, cy, cell * 0.6f, EffectLook.FROST, p, seed, cell));
EOF
```

In scope: `g` (board pixels, zoomed), `cx` and `cy` (the picture's centre), `p` (0 at the first frame, 1 at the last),
`frame`, `seed` (1 up to `seeds`) and `cell` (pixels a cell). It writes `<films>/<KIND>/000.png...`, or a
`<KIND>-s<seed>` folder a seed, on the floor colour of level `floor=`, `size` cells a side, for `films.py`. A body that
does not compile prints the compiler's error. Run with the classpath of `<job>/before`, the same body films the old
build. Several kinds are one run each into the same `<films>`.

## tower_sheets.py - every picture a tower is judged by

`python .claude/skills/jtd-run/tower_sheets.py <TOWER> <out dir> [sheets=tiers,nodes,states,fire,block] [old=<worktree>] [only=<text>]`,
run from the root of the worktree under work after "Build". It reads the nodes from the tower's own tree, so it fits every
tower, and lays out one picture a sheet (`fire` one for every four strips): tiers and picks; every node alone; every state
and the fullest sets; each pick firing, frame by frame round its busiest moment; a block in a fight, also as `block.gif`.
Whole, it takes about two minutes. It also says which nodes leave the standing tower unchanged and which picks fire alike.

`old=` puts a compiled worktree of an earlier commit above today's in the same fight. `only=` renders just the tiles or
strips whose name holds the text: use it in a round, and the whole set at a part's end. The single pictures stay in
`<out dir>/raw`. Read the sheets, not those.

## families.py - every polished family on one sheet

`python .claude/skills/jtd-run/families.py <out dir> [floor=<level index>] [only=<text>,<text>]`, run from the root of a
compiled worktree after "Build"; well under a minute. It writes `families-1x.png` and `families-2x.png`: the Mortar's
blasts first, then every family that shipped, the towers' bodies with their picks, the bosses and every enemy as Grunt and
Champion, all at one scale on one floor, the darkest unless `floor=` names another. Each cell is a scene of the game at a
chosen tick, listed in `ROWS`. An agent reads `rows/<row>-1x.png` and `-2x.png`; the whole at 2x is for a person. `only=`
renders just the rows whose title holds a text and leaves the whole sheets as they are. `NOT FILMED` lines name the cells
whose scene was refused, most often by a renamed node or enemy. A scene that plays but misses its moment is not noticed:
after a change of timing, look at the cell and set its ticks anew.

## PreviewEnemy - one enemy's body and rank badge

`java -cp "$CP" PreviewEnemy <id> [rank] [out.png] [scale=64]`. It draws no markers or rings;
use `PreviewBoard` for those.

Both previews reach only `EnemyCatalog.builtIn()` ids. For a level's own or a made-up enemy,
write a scratch class that registers a `RankedEnemy.cloneAs` copy with `EnemyCatalog.register` and renders like
`PreviewBoard.render`.

## EnemyRosterSheets - the beings' art, for iterating on it and reviewing it

`java -Djava.awt.headless=true -cp "$CP" EnemyRosterSheets <outDir> <LOOK,LOOK,...|all> [gif] [floor=<level index>]`
(`EnemyLook` names). Painted through the game's own painter, at each look's real body radius on its level's floor
(`floor=` picks another; `line-up=<width>` writes only `line-up-1x.png` and `line-up-2x.png`, wrapped at that width): one `<look>.png` each with eight facings at 1x and 3x, the same at 2x as Grunt and as Champion (the turn sheet), the five ranks, every kept pose of its stride, a
cast winding up, a death and the cloaked ghost; `line-up.png`, every given look as Grunt and Champion at 1x and 2x side by
side; with `gif`, `walk.gif`, the first eight walking a ring.

`java -Djava.awt.headless=true -cp "$CP" td.ui.enemy.EnemyStrides` prints how each look that is no boss's moves, one line
a look, worst first, read from each look's own gait row and design (the roster sheets take theirs from it too):

- `stride`: the ground one stride covers, in body radii.

- `poses/s` at its lowest and highest rank: how often a second its picture changes as it walks at normal speed, its
  speed over its stride length (body radius times the stride's body radii) times the poses of a stride that differ.
  `(n of m poses differ)`: a design that draws two neighbouring poses alike shows one picture for both.
- `slip`: how far the foot bearing the body (the lowest; of feet as low, the one moving back fastest) moves back
  against the body over a stride, over the distance walked. 1.00 is planted; below 1 the foot slides forward with the
  body, above 1 it slides back. `shown` is the same at the poses the game shows. `n/a (flies)` hovers all stride long;
  `n/a (no feet)` has no ball or limb end near the ground that moves along the stride. The class's Javadoc holds the
  whole rule.

`java -cp "$CP" td.ui.enemy.PoseJumps [LOOK,LOOK,...] [zoom=2.16] [most=3]` prints how far the farthest part of each look,
bosses included, moves on the screen from one kept pose to the next, at 12 poses a stride and at 24, at its lowest and
highest rank, and whether its gait row has the count it needs: 24 where the move at 12 is over `most` pixels. Parts are
matched to the nearest of their kind, never by index, since a design may add them in another order in another pose. What
falls off a body is printed apart (`shed`), and so are `pops`: moves more poses do not shorten, such as a part that ends
where the stride wraps, whose cure is the design. Run it after every change of a stride, and read `<- differs`.

`java -cp "$CP" td.ui.enemy.TurnPrint [LOOK,LOOK,...] [zoom=2.16] [least=3] [lines=8] [gait=0]` prints what jumps in each
look as it turns: between neighbouring facings, the parts that overlap and swap order and the flat planes that change
tone, the largest first, in square pixels of the screen. It names the facings a turn sheet must show; it judges nothing.

`java -Djava.awt.headless=true -cp "$CP" td.ui.enemy.PictureCost [zoom=2.16] [rounds=4]` times what one kept picture of a
body costs: its first sight, by the picture, the megapixel and the mass, placed again, and the first sights of its
outline, a rim, a halo and a heat. Several rounds; read the last. It is timed, so only on a quiet machine.

`java -Djava.awt.headless=true -cp "$CP" td.PictureDemand [<loadout words of the harness>] [zoom=2.19] [perTick=3] [plays=1]`
counts, untimed, the pictures of bodies a played loadout asks for (none named: the judged board, about two minutes): kept
plain and coated in pictures and megapixels against their shelves, dropped ones, poses and outlines, and how many are
first seen in a second of the game. Run it when a look gets more poses, a larger body or a new coat: a shelf that drops
pictures repaints them.

## PreviewIcons - every term's face

`java -cp "$CP" PreviewIcons [out.png]` (default `shots/icons.png`). A contact sheet of every effect, tower
term, trait, ability, affix and perk-line face, each at 40 px and at 20 px with its title under it. Use it to check a
new pictogram or look; the live states (stacks, time sweep, bar, ward) are covered by `TermIconPainterTest`.

## PreviewUpgrades - the upgrade review board

`java -Djava.awt.headless=true -cp "$CP" td.ui.upgrade.PreviewUpgrades [outDir]` (default `target/upgrade-board`), from the
repository root. It is in package `td.ui.upgrade` to reach the Upgrades panel's package-private parts. It writes three things:

- `index.html` (from `upgrade-board.html` here) shows every tower's Upgrades panel, painted by the game on a fresh
  tower, and hovering a node shows its real sheet. Each tower with a `docs/features/FEATURE-next-gen-<type>-tower.md`
  (`<type>` is the `TowerFactory.Type` constant in lower case) also gets an interactive mock of its tier tree. A node's
  hover lists a sheet for each name its text uses: the doc's Terms row, another node, the passive, or the game
  term as it reads today. The notes list every name the tree's text uses, a count of what a player must learn; a
  forked tree counts them per side. A fork gate's mock shows a side's tree dimmed while its fork node is hovered, has
  Jump to buttons that meet the gate and pick a side; from the fork's tier up, the nodes both sides share sit in a
  column of their own.
- `sheets/<type>.png` holds each panel and its sheets. Publish them beside the page.
- `ledger.md` lists what retiring nodes leaves unused. A node is retired when its tower has a next-gen doc and no
  row's Replaces names it. For mechanics, procs, hit bonuses, capabilities, targeting, stats, terms and node
  pictograms, the ledger lists each one that only retired nodes still bring. A term the doc's text mentions counts as
  used. The page shows the same list per tower.

The doc's tables can sit under any heading level, and are found by their heading:

| Heading | Columns |
|---|---|
| Bare tower | Stat, Value, Today (the old value, shown struck), Replaces. Write the row `Passive` as `Name: what it does`; a name that is a term's title gives the passive its glyph. |
| Tiers | Tier (`0`, `I`, `II`...), Gate (`XP 60`, other text, or `-`; above Tier 0, `-` draws a "Gate not set" gate the mock can still meet), Unlock (`$20` or `-`), Colour (one hex, or two for a left-to-right blend), Fork (optional: a cluster of that tier drawn in its gate as a fork gate; every row after a member, directly or not, belongs to that side and shows only once it is picked or hovered). A tier with no rows draws as "not designed yet". |
| Upgrade tree | Tier, Node, Kind (`stat` square / `ability` round), Cluster (rows sharing a name form one pick-one cluster), After (node or cluster names), Glyph (a node id from any tree, a term's title, or a node pictogram key kept after its tower left, such as `sonar.special.wide_band`), Colour, Cost (`3 Sparks`), Replaces (old node ids it carries over; once the tower is built, the row's own id, or the node reads as retired), Does and Notes (`<br>` splits lines). |
| Terms (optional) | Term, Glyph (blank for a game term's own), Means. A new name, or a game term's new meaning. |
| Open questions | A numbered list; `**Topic.**` starts an item. |

The tool stops at an unknown tier, kind, glyph, After or Replaces, and names the file and row.
