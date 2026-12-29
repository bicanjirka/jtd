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
| `key <c>` | Presses a key or chord through `Robot`: `q w e r t y u` build a tower, `space` pause (or play on and send the waiting wave), `h j k` normal/fast/super fast (each sends a waiting wave), `delete` sells the selected tower, `m` menu, `z` the last wave again, `x` the level again and `esc` the settings opened or closed, and once the level is over the results sheet lifted or back, `n` damage numbers Off, Auto, All, `b` bars and gauges On, Selected, Off, `v` sound off and on; with Dev on (below) `ctrl+shift+d` opens the dev panel and `ctrl+shift+w` the wave panel; `alt+<letter>` runs a dev panel control (`alt+h` lists them in the Info pane). A part is one character or a `KeyEvent` name without `VK_` (`enter`, `esc`, `tab`, `space`, `delete`, `period`, `comma`, `left`, `f5`); an unknown name prints `ERROR` and presses nothing. |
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
| `waitfor ready [ms]` | Waits until a wave can be sent. |
| `mark`, `at <n>` | `mark` notes the game tick; `at` waits until `n` ticks after it, for a burst of shots timed from one moment. |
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
ssboard .claude/skills/jtd-run/shots/selected.png 14 0 4 4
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

For a runtime fact that a trace doesn't record, with the IDE open: read `DEBUGGER.md` in this directory first. It says how to give
the Driver a debug port, attach and set a logpoint, which keeps the game at its normal tick rate.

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
`spawn <id> [rank]`, `script <wave script>` (spawns it as the dev spawn box does, so affixes and shapes show, on the first path or the one `path <i>` chose, counted from 0), `crit` (hits every enemy with a crit that takes next to nothing), `effect` and `enemies` (as the Driver's), `zone <kind> <x> <y> [radiusCells] [ticks]`
(a ground zone no tower owns, of any `ZoneKind`: `burning_ground`, `rain`, `jamming_field`...), `wave`, `jump <n>` (clears the board and makes round `n` the next to send, as the dev panel's jump does), `tick <n>`, `kill [id]` (every enemy, or every one of that id), `hurt <percent>` (as the Driver's),
`grid [off]` (the dev cell grid), `ground [floor=RRGGBB] [motif=RRGGBB] [haze=<share>] [air=RRGGBB] [key=RRGGBB] [shadow=RRGGBB]` (loads the level anew, its board empty, with these colours of its ground and light), `hoverplace <tower> <x> <y> [range cells]` (the placement highlight on a cell, with its range circle),
`aim <source> <x> <y> [<x2> <y2>]|off` (the spell of a source, by its word, `MORTAR` or `level.breach`, in the player's hand, aimed at that spot in cells or drawn from the first spot to the second: what the board shows before a cast), `cast` (casts the aim in hand as a click would, on the next tick, and drops it), `click <i>` (clicks alive enemy `i`, which a Beacon's Spotlight then holds in its light), `selfcast off|on` (whether every ready spell casts itself at its own aim, as the balance tools play; on at start, so turn it off to hold an aim through ticks),
`render <path>`, `record <path.gif> <ticks> [frames per tick] [frames=<dir>]` (`frames=` also writes every frame as `<dir>/000.png`..., a film for `films.py`), `zoom <z>`, `crop <x> <y> <w> <h>|off` (board
pixels), `squint [off]`, `numbers <off|auto|all> [word=value ...]` (damage numbers in that mode, with knobs of `DamageNumberKnob`),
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
place sniper 15 2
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

`python .claude/skills/jtd-run/tower_sheets.py <TOWER> <out dir> [sheets=tiers,nodes,states,fire,block] [old=<worktree>] [level=5] [at=13,3] [only=<text>]`,
run from the root of the worktree under work after "Build". It reads the nodes from the tower's own tree, so it fits every
tower, and lays out one picture a sheet (`fire` one for every four strips): tiers and picks; every node alone; every state
and the fullest sets; each pick firing, frame by frame round its busiest moment; a block in a fight, also as `block.gif`.
Whole, it takes about two minutes. It also says which nodes leave the standing tower unchanged and which picks fire alike.

`old=` puts a compiled worktree of an earlier commit above today's in the same fight, on every sheet but `nodes`. `level=` is the level it stands on, `at=` a cell
beside the path with free cells round it. `only=` renders just the tiles or
strips whose name holds the text: use it in a round, and the whole set at a part's end. The single pictures stay in
`<out dir>/raw`. Read the sheets, not those.

## families.py - every polished family on one sheet

`python .claude/skills/jtd-run/families.py <out dir> [floor=<level index>] [only=<text>,<text>]`, run from the root of a
compiled worktree after "Build"; well under a minute. It writes `families-1x.png` and `families-2x.png`: the Mortar's
blasts first, then every family that shipped, the towers' bodies with their picks, the bosses and every enemy as Grunt and
Champion, all at one scale on one floor, the darkest unless `floor=` names another (The Amber Hive's spells are on their own level, which they need). Each cell is a scene of the game at a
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

`EnemyRosterSheets` paints each look from every facing, rank and pose. `EnemyStrides`, `PoseJumps` and `TurnPrint` print what slips,
pops or swaps as it walks and turns; `PictureCost` and `PictureDemand` say what its pictures cost and how many are asked for.
Commands and how to read them: `ENEMY-SHEETS.md` in this directory.

## PreviewIcons - every term's face

`java -cp "$CP" PreviewIcons [out.png]` (default `shots/icons.png`). A contact sheet of every effect, tower
term, trait, ability, affix, status and perk-line face, each at 40 px and at 20 px with its title under it. Use it to check a
new pictogram or look; the live states (stacks, time sweep, bar, ward) are covered by `TermIconPainterTest`.

## PreviewUpgrades - the upgrade review board

`java -Djava.awt.headless=true -cp "$CP" td.ui.upgrade.PreviewUpgrades [outDir]` (default `target/upgrade-board`), from the
repository root: every tower's Upgrades panel with each node's sheet, as `index.html` and as `sheets/<type>.png`. The mock of a
tree still being designed, its doc's tables and the ledger of retired nodes: `UPGRADE-BOARD.md` in this directory.
