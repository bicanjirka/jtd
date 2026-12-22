# D2: the speed study for the enemy look polish

State: spikes built, counts made, timed runs waiting for the owner. 2026-12-21.
Everything is on throwaway branches in the worktree `C:\Users\juras\dev\jtd\.claude\worktrees\agent-ada15a9b5e8ac70e0`;
nothing is on `main`.

## 1. What the code says, before any spike

A kept picture is keyed by its art (one pose of one look at one rank, shared by poses a design draws alike), its size
step, the zoom step, its facing, its coat and the light (`td.ui.being.PictureKey`). So more poses, more facings and a new
body look each multiply pictures, on the plain shelf (16 Mpx) and on the coat shelf (8 Mpx), and never the work of a
frame: a body stays one placed picture. That part of the reading holds. Four parts of it do not.

1. **The harness's "kept" line is not what play needs.** The harness paints one frame in twenty ticks, which is one frame
   a second of the game; play paints sixty. It also plays the same frames in every pass. And a picture the paint cannot
   afford (2 ms a paint) is answered by a stand-in and may never be painted. The line reports what got painted, so it
   reads low, and lower the more poses there are. `td.PictureDemand` (new, untimed) paints a play as a player sees it,
   with no allowance and no budget, and counts.
2. **The coat shelf binds, not the plain shelf.** On the judged board (two of every tower, last 6 rounds, 65 enemies) at
   2x play needs 1.2 Mpx of plain pictures and 6.0 Mpx of coated ones at 6 poses (section 4). The coats are the Hexer's
   halos (2.9) and fire's heat (2.8). A maximized window keeps pictures at 2.19x, 1.2 times the pixels: about 7.2 of 8.
3. **The crowd is far past both budgets today.** Counted with nothing held back it asks for 72.6 Mpx of plain pictures
   (16 allowed) and 108 Mpx of coated ones (8 allowed; 100 of them boon rims, each holding a copy of its body). The
   stored "plain 12.5 of 16, 0 dropped" is what the allowance let through. The crowd's worst frames are the allowance
   spent in every paint, bodies with nothing to stand in for them painted past it, and 300 rims a frame.
4. **The crowd does not multiply pictures by affix.** `EnemyCrowd` sends the same script on every lane, so a look at a
   rank is affixed on all of them or on none. A body key for affixes adds almost nothing there. The spike has a mode that
   gives every body one of three looks by its id instead.

Two more facts that shape the answers:

- A body with no stand-in is painted whatever the allowance says (`BeingPictures.waiting`), and a stand-in is only
  another facing of the same pose. With more poses each pose has fewer facings kept, so more bodies are painted past the
  allowance. Counted in the crowd, painted as the harness paints it (one play, counts only): 1,792 bodies painted past
  the allowance at 6 poses, 4,798 at 24. With a stand-in by neighbouring pose (spiked: the nearest kept pose turned the
  same way, then the same pose turned another way, then any kept pose of the stride) it is 504 at 6 poses and 501 at
  24: the pose count no longer matters, and today's crowd would paint a third of what it paints past the allowance.
  On the judged board the same three counts are 166, 274 and 130.
- Five looks have a part that jumps the same distance however many poses a stride has (Relay, Sand Reaver, Sandling,
  Gale, Raincloud; `PoseJumps`): the design is not continuous over the stride. No pose count fixes that; the family's
  redraw must.

## 2. The instruments

| Tool | Timed | What it gives | Who runs it |
|---|---|---|---|
| `td.PerformanceHarness` with switches | yes | a frame's paint, typical and worst, by kind of draw | owner |
| `td.ui.enemy.PictureCost` (new) | yes, 15 s | one picture: first sight, placed again, a rim's first sight, a flat ellipse painted live; picture size | owner |
| `td.PictureDemand` (new) | no | pictures and pixels play asks for, by coat; first sights in each second of the game | done, section 4 |
| `td.ui.enemy.PoseJumps` (new) | no | per look, the largest jump of a part at a pose change in screen pixels, and changes a second, at 6, 12, 24, 48 poses | done, section 5 |
| `EnemyStrides` (D1) | no | slip; reads the pose count from the switch | done |

Every switch is a system property read once in `td.util.Spikes`; with none given the build is `main`. The harness
prints the switches in force under its title.

| Switch | Default | Spike branch |
|---|---|---|
| `jtd.spike.plainMpx`, `jtd.spike.coatMpx` | 16, 8 | `spike/pixel-budget` |
| `jtd.spike.gaitPoses` | 6 | `spike/gait-poses` |
| `jtd.spike.facings` | 32 | `spike/facings` |
| `jtd.spike.bob` (body radii), `jtd.spike.shadowApart` | 0, false | `spike/live-bob` |
| `jtd.spike.affixKey` (`off`, `real`, `every3`) | off | `spike/affix-key` |
| `jtd.spike.material=flat` | gouache | `spike/flat-material` |
| `jtd.spike.rimAlone`, `jtd.spike.countCoats`, `jtd.spike.firstSightMillis` | false, false, 2 | `spike/rim-alone` |
| `jtd.spike.poseStandIn` | false | `spike/pose-stand-in` |

With `jtd.spike.countCoats=true`, `PictureDemand` also prints how each picture came to be painted: afforded, or past
the allowance because nothing stood in for it.

The branches are stacked in that order, one commit a spike (`spike/d2-tools` between `flat-material` and `rim-alone`
holds the tools); `spike/d2-all` is the top and the one to build.

## 3. The questions, the candidates, what each costs, what measures it

### Q1 Smooth motion

| | Technique | Rules | Cost in principle | Measured by |
|---|---|---|---|---|
| a | More poses for all (12, 24) | inside | pictures on both shelves, up to in proportion; first sights in proportion; nothing a frame while they fit | `PictureDemand`; harness S1, S2 |
| b | Poses by zoom and size: as many as keep the largest jump under a limit of screen pixels (6, 12, 24, 48) | inside; the pose's key gains the count | as (a), only where a body is large on the screen | `PoseJumps` + `PictureDemand` |
| c | A stride length per design (Q2) | inside, numbers only | none; a look whose feet slip 0.5 changes pose twice as often at the same count | `EnemyStrides` |
| d | A foot that moves evenly while it bears (linear, not a sine) | inside, a helper on `BeingPose` | none; the largest jump falls by about a third at the same count | `PoseJumps` after the foundation |
| e | 64 facings at 2x | inside | about a quarter more pixels on both shelves | `PictureDemand`; harness S4 |
| f | A stand-in by neighbouring pose | inside | none; a crowd's stride gets coarser for a moment instead of its frame longer | section 1's counts; harness S2 against S3, C1 and C2 against C0 |
| g | A live offset of the whole picture (bob, sway, a flier's hover) | inside while the shadow moves with it; with the shadow kept apart it is one more kept picture a body | nothing alone; one more placed picture a body with the shadow apart, and body pictures 17 % smaller | harness C3; `PictureDemand` |
| h | Room for coats: a larger coat budget | inside, a number | 4 MB a megapixel | `PictureDemand` |
| i | Coats on a coarser stride than the body (a halo on the standing pose, heat on six) | inside, but changes a shipped look a little | coats stay at today's count whatever the body's | on paper, from the split by coat |
| j | A coat kept as what it adds alone (a rim's line without the body under it) | inside | 42 % of a rim's pixels, a smaller picture to place | `PictureDemand`; a harness run with `jtd.spike.rimAlone=true` if wanted |
| k | The second half of a stride as the mirror of the first | inside, but every design must be symmetric and lit from above | halves a stride's pictures | on paper |
| P1 | Feet as flat ellipses painted live under the kept body | **needs the rule changed** | two small fills a body a frame (`PictureCost`'s live ellipse), no stride pictures at all; outlines, halos and rims would not hold the feet | on paper, priced by `PictureCost` |
| P2 | Legs as a second kept picture under the body | **needs "one placed picture a body" changed** | one more placed picture a body; pictures: the torso once, the legs times the poses | on paper |
| P3 | A shaded part painted live | **needs the rule changed** | one mass's first-sight time a body a frame (`PictureCost`, "us a mass") | on paper |
| P4 | Two poses cross-faded | inside | two placed pictures a body with alpha, and double feet | rejected on its look |

### Q2 Feet that fit the ground

One `STRIDE_RADII` (2.4) serves designs whose feet sweep 0.05 to 1.4 radii a stride. The foundation must offer two
things, both numbers only:

- **a stride length per design** (body radii a stride), declared beside the design and read by
  `BeingSprites.strideLength`; and
- **a planted foot on the pose** (`BeingPose`): where a foot is along the stride while it bears (moving back evenly, as
  fast as the body moves on) and while it swings (lifted, coming forward), scaled by that same stride, so a design
  cannot sweep its feet by another number than it walks by.

Cost: nothing at paint and nothing kept. A shorter stride changes pose more often at the same count, so it also
smooths. `EnemyStrides` is the check: slip 1.00 for every walker.

### Q3 Affix looks

| Candidate | Cost | Verdict in principle |
|---|---|---|
| One more key of the body (the pose carries the look, the design draws the piece) | one more set of pictures for each look, rank and affix look on the board at once; nothing a frame | the candidate; spiked |
| A `Coat` | lands on the tight shelf; a coat is made from the outline and cannot place a helm; heat and rims hold the plain body and would cover it | no |
| A tint (a flat coat over the body) | one more placed picture a body a frame, and reads as a status | no |

Measured by `PictureDemand` with `affixKey=every3` (every look and rank in up to three looks at once, the worst case of
"at most one body look an enemy"); no timed run of its own.

### Q4 The flat material

A material is a property of a mass (`BeingPart.Material`), so "the being chooses" is one more constant there and one
more case in `BeingPainter.form`; the pictures' key holds it already through the being. It can change only a first
sight's time, never a placed picture's. `PictureCost` with and without `jtd.spike.material=flat` gives both, and the
picture's size.

### Q5 Ranks

The rank keys the art (`BeingSprites.Pose`) and the size keys the picture. Nineteen bodies already have a size for
each rank, so each rank is its own set of pictures today whatever it draws: free. Where every rank has one size (the
Walker, the Golem) a rank that draws differently from its neighbour is one more set. "Three bands at 1x, five steps at
2x" needs no key: the design draws five, and 1x cannot show the small ones. Priced with the affix look, by the same unit.

### Q6 "Smooth" as a number

Proposed number: **the largest jump of any part between two shown poses, in screen pixels**, with the changes a second
beside it. It does not depend on speed. `PoseJumps` prints it per look. Section 6 says how the films should show it.

## 4. Counts (`PictureDemand`, untimed, 2x, every picture painted, no budget)

The judged board (two of every tower, last 6 rounds, peak 65 enemies), one frame a tick. Sixty frames a second add 10 to
20 % at 6 poses and more at 24; a maximized window multiplies pixels by 1.2.

| Setting | Plain pictures, Mpx (16) | Coated pictures, Mpx (8) | Halo / Heat / Rim Mpx | First seen a second, plain: mean, p90, most | coated |
|---|---|---|---|---|---|
| 6 poses, 32 facings (today) | 275, 1.2 | 882, 6.0 | 2.9 / 2.8 / 0.4 | 2, 5, 25 | 7, 17, 50 |
| 12 poses | 391, 1.6 | 1430, 8.4 | 4.0 / 3.8 / 0.5 | 3, 9, 36 | 11, 28, 73 |
| 24 poses | 605, 2.5 | 2472, 13.1 | 6.4 / 5.9 / 0.7 | 5, 15, 52 | 19, 52, 116 |
| 6 poses, 64 facings | 373, 1.5 | 1131, 7.2 | 3.2 / 3.5 / 0.5 | 3, 7, 27 | 9, 23, 59 |
| 24 poses, 64 facings | 741, 2.9 | 2753, 14.3 | 6.5 / 6.8 / 0.9 | 6, 16, 52 | 21, 53, 120 |
| 6 poses, shadow apart | 275, 1.0 | 911, 5.8 | 2.9 / 2.4 / 0.3 | 2, 5, 25 | 7, 17, 50 |
| 6 poses, three body looks each | 542, 1.6 | 1684, 8.7 | 4.0 / 4.1 / 0.5 | 4, 13, 41 | 13, 37, 83 |

The crowd (peak 238), one frame every other tick:

| Setting | Plain | Coated | Of it |
|---|---|---|---|
| 6 poses (today) | 33,951 pictures, 72.6 Mpx | 42,144 pictures, 108.0 Mpx | rims 100.3, heat 7.8; ghosts 25.4 of the plain |
| 6 poses, rim alone | the same | 42,144 pictures, 49.8 Mpx | rims 42.1, heat 7.8 |

First seen in a second of the crowd, today: plain 178 on average, 558 at p90, 1120 at most; coated 221, 701, 1422. The
allowance pays for 2 ms a paint, 120 ms a second of play.

What the counts say already:

- Pictures grow less than in proportion to poses: 24 poses cost twice the pixels of 6, not four times, because a body
  under fire is seen in few of them.
- The plain shelf has room for anything on the list in a real round. The coat shelf has none: 12 poses fill it, 24
  need about 16 to 20 Mpx with the window maximized.
- 64 facings cost a quarter more pixels. A shadow kept apart gives back a sixth of the body pictures.
- Three body looks for every look and rank at once cost a third more plain pixels and half more coated ones.
- A boon's rim kept as its line alone is 42 % of the pixels of one that holds its body, and still five times the coat
  budget in the crowd: no budget and no trimming makes the crowd fit. What keeps its frames short is the allowance and
  the stand-ins, so those are what more poses must not break.

## 5. The jump at a pose change (`PoseJumps`, 2.16x, walking east)

Largest jump in screen pixels, lowest rank to highest, and pose changes a second at normal speed, for the three pilots
and the worst walkers:

| Look | radius px | 6 poses | 12 | 24 | 48 |
|---|---|---|---|---|---|
| Walker | 8.0 | 4.5 px at 8/s | 2.6 at 16 | 1.3 at 32 | 0.7 at 64 |
| Golem | 8.2 | 4.6 at 5 | 2.7 at 11 | 1.4 at 22 | 0.7 at 44 |
| Drone | 7.4 to 13.6 | 3.8 to 7.0 at 9 to 5 | 2.2 to 4.1 | 1.3 to 2.3 | 0.6 to 1.2 |
| Runner | 7.4 to 13.6 | 6.4 to 11.8 at 9 to 5 | 3.7 to 6.8 | 1.9 to 3.5 | 1.0 to 1.8 |
| Courier | 7.4 to 13.6 | 6.1 to 11.3 at 20 to 11 | 3.5 to 6.5 | 1.8 to 3.4 | 0.9 to 1.7 |
| Bronze Bull | 7.8 to 12.3 | 5.3 to 8.3 | 3.0 to 4.8 | 1.6 to 2.5 | 0.8 to 1.2 |

Looks of 35 whose jump stays within a limit, lowest rank / highest rank:

| Limit | 6 poses | 12 | 24 | 48 |
|---|---|---|---|---|
| 1.0 px | 3 / 2 | 6 / 5 | 16 / 12 | 28 / 20 |
| 1.5 px | 4 / 4 | 11 / 9 | 24 / 17 | 29 / 25 |
| 2.0 px | 7 / 6 | 16 / 12 | 28 / 20 | 29 / 29 |
| 3.0 px | 12 / 11 | 24 / 17 | 30 / 25 | 30 / 29 |

A Champion is 1.8 times a Grunt and jumps 1.8 times as far at the same count: the count that reads smooth depends on
the body's size on the screen, which argues for candidate (b). The five looks that never come under 5 px are the
discontinuous ones of section 1.

The full prints: both tools, by the commands in section 7.

## 6. How the films should show "smooth"

1. Real time, real size, real speed: 50 frames a second (a GIF holds no more; say so on the sheet), 2.16x with no
   enlarging after, the body walking at its normal speed over a ground with marks, so a sliding foot shows. A slowed or
   enlarged film makes every count look like steps and proves nothing.
2. One film a pilot with 6, 12, 24 and continuous side by side, in step, each labelled only with a letter; the key
   (count, jump in pixels, changes a second from `PoseJumps`) is in a file beside it. The owner says which letters are
   smooth before reading the key.
3. The same for a Grunt and a Champion: the Champion is the harder case.
4. One film of a turn at 32 and 64 facings on the level's tightest bend.
5. The number the owner's answers give is the largest jump he calls smooth. My expectation, to be proved or thrown out:
   a pixel or less cannot be told from continuous; up to two reads smooth above some fifteen changes a second; three or
   more reads as steps at any rate.
6. Beside the films, the live game with the old art: `-Djtd.spike.gaitPoses=12` or `24` and `-Djtd.spike.facings=64` on
   `td.Main` from the spike build show the real thing in a minute.

## 7. The timed runs

All from the worktree, on `spike/d2-all`, pinned as usual, nothing else alive. Tonight's two bases are copied into the
worktree's `perf/`, so each run prints beside them. S0 and C0 use no switch: they prove the build is `main` and give
this sitting's noise; every other run is read against them.

```
cd C:\Users\juras\dev\jtd\.claude\worktrees\agent-ada15a9b5e8ac70e0
git checkout spike/d2-all
```

Short runs (35 s each): `mvn -q compile exec:java "-Dexec.mainClass=td.PerformanceHarness" <switches>`

| Run | Switches | Decides |
|---|---|---|
| S0 | none | parity with the base (`WITHIN`, game `as the base`) |
| S1 | `"-Djtd.spike.gaitPoses=12"` | whether 12 poses alone move the worst frame (p99) on a real board |
| S2 | `"-Djtd.spike.gaitPoses=24"` | the same for 24: bodies with no stand-in painted past the allowance |
| S3 | `"-Djtd.spike.gaitPoses=24" "-Djtd.spike.poseStandIn=true"` | whether the stand-in by pose takes that back: S3 against S2 is its worth |
| S4 | `"-Djtd.spike.facings=64"` | whether 64 facings move the worst frame |
| S5 | `"-Djtd.spike.material=flat"` | that the flat material leaves a frame as it was (Q4) |

Crowd runs (2 to 4 min each): `mvn -q compile exec:java "-Dexec.mainClass=td.PerformanceHarness" "-Dexec.args=enemies --draws" <switches>`

| Run | Switches | Decides |
|---|---|---|
| C0 | none | parity; how far the crowd's p99 moves between two sittings |
| C1 | `"-Djtd.spike.poseStandIn=true"` | what the stand-in by pose is worth today, at 6 poses: `Paint (2x)` p99 and the `(first sights)` row against C0 |
| C2 | `"-Djtd.spike.gaitPoses=24" "-Djtd.spike.poseStandIn=true"` | what 24 poses then cost in the worst crowd: p50, p99, the `(first sights)` and `EnemyBodyDraw` rows against C1 |
| C3, only if a bob or a hover over a still shadow is wanted | `"-Djtd.spike.bob=0.08" "-Djtd.spike.shadowApart=true"` | what one more placed picture a body costs: the `EnemyBodyDraw` row against C0 |

Not asked for: 24 poses in the crowd without the stand-in (it would only put a time on section 1's count; S2 shows it
on the judged board), and a run for the affix key or the rim alone (counts answer both; the switches are there).

Picture cost (15 s each):

```
mvn -q compile exec:java "-Dexec.mainClass=td.ui.enemy.PictureCost"
mvn -q compile exec:java "-Dexec.mainClass=td.ui.enemy.PictureCost" "-Djtd.spike.material=flat"
```

Read the last "Round" line of each kind. It decides Q4 (first sight, size, placed again), prices a first sight for the
counts of section 4 (first sights a second times this against 120 ms a second), and prices P1 and P3.

Order: S0, C0 (stop if either is not as the base), the two `PictureCost`, S1 to S5, C1, C2, then C3 if wanted. About
15 minutes without C3.

Send back, for each run: the `Spikes:` line, `Paint (2x)`, `Frame build`, `Frame alloc`, the `Enemy bodies kept` line,
the verdict; for the crowd runs also the rows `EnemyRimDraw`, `(first sights)`, `EnemyBodyDraw`; for `PictureCost` its
last round lines.

Untimed, for anyone: `java -cp "target/classes;$(cat target/runtime-classpath.txt)" td.ui.enemy.PoseJumps`, and
`tmp/d2/count.sh <name> <switches> -- [enemies] perTick=1` for `PictureDemand` (its logs are beside this file:
`short-*.log` and `crowd-*.log` the counts with nothing held back, `sampled-*.log` painted as the harness paints).

## 8. What the numbers will decide

| Number | If it is | Then |
|---|---|---|
| S1, S2 p99 against S0 | within a tenth | more poses cost only memory and first sights on a real board |
| S3 against S2 | lower | the foundation adds the stand-in by pose with the pose count |
| C1 against C0 | p99 and first sights lower | the stand-in by pose goes into the foundation whatever the pose count, and gives the crowd back some of its margin |
| C2 against C1 | p50 equal, p99 within a tenth | 24 poses are affordable in the worst crowd too; if not, the count is capped by what C2 shows |
| `PictureCost` first sight | under 1 ms | a real round's first sights at 24 poses (p90 about 70 a second) fit the allowance; over it, 12 poses or a cheaper first sight |
| `PictureCost` flat against gouache | faster, same size, same placing | the flat material is free or better (Q4) |
| `PictureCost` live ellipse | a few microseconds | P1 is cheap enough to put before the owner as a rule change; else it is closed |
| the films | the largest jump called smooth | the pose count by size and zoom (candidate b) |

## 9. The timed runs, as read (2026-12-22)

Raw lines: `numbers.txt` beside this file; full logs in `timed/`. S0 and C0 ran on a machine reading 1.19-1.31x slow and
gave no verdict; from P0 on it read 1.03-1.10x. C3 (the shadow apart) was not run.

| Run | What | Paint 2x p50 / p99 (ms) | Reading |
|---|---|---|---|
| base | main, short board | 6.19 / 14.09 | |
| S1 | 12 poses | 6.04 / 12.97 | within noise |
| S2 | 24 poses | 6.08 / 13.47 | within noise |
| S3 | 24 poses, stand-in by pose | 6.60 / 14.77 | no gain on this board; machine 1.06-1.10x |
| S4 | 64 facings | 6.43 / 14.96 | within noise |
| S5 | flat material | 6.05 / 14.36 | within noise |
| C0 | main, crowd | 5.50 / 24.76 (passes 23.65-25.20) | 1442 coated pictures dropped |
| C1 | crowd, stand-in by pose | 5.53 / 23.15 (passes 21.75-25.62) | 0 dropped; the p99 gain lies inside the passes' spread |
| C2 | crowd, 24 poses, stand-in | 5.76 / 26.39 (passes 26.37-28.05) | +14 % on C1 at p99, a real loss; body draws mean 1.77 against 1.44 ms |

`PictureCost`: a body's first sight 2308 us in gouache, 1426 us flat (same 2798 px); placed again 14.3 and 14.1 us; an
outline 1.1 ms, then a rim 0.3, a halo 0.6, a heat 0.6 ms; a live flat ellipse the size of a foot 3.4 us.

What they decide: flat is free at a frame and 38 % cheaper at first sight; 12 and 24 poses and 64 facings cost no time
on a board a game has; 24 poses cost the worst crowd its slowest frames; the room for coats, not time, is what more
poses use up (section 4: 6.0, 8.4 and 13.1 Mpx asked for over a play at 6, 12 and 24 poses, against 8 kept). The harness
paints one frame in twenty and so asks for fewer poses than play does (6.3 Mpx at 24 poses): the count in section 4,
not the harness's kept line, is the one to size the shelf by.
