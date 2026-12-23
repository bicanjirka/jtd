# The speed study of the enemy look polish

> Measured on 2026-12-21 and 22 on throwaway branches (`spike/d2-all`, one commit a spike), base and spikes in turn,
> no agent alive. The request is `FEATURE-enemy-look-polish.md`; the session that uses it is
> `docs/plans/shipped/visual-polish-session.md`.

## What it decided

- **The flat material is free in a frame** and its first sight is 38 % cheaper (1426 against 2308 us a picture).
- **12 or 24 poses and 64 facings cost nothing measurable** on a board a game has. 24 poses cost the worst crowd (235
  enemies, a board no level has) 14 % of its slowest frames.
- **What more poses use up is the room for coated pictures**, not time: it grows from 8 to 16 Mpx.
- **A stand-in by neighbouring pose and a rim kept as its line alone** cut the pictures painted past the first-sight
  allowance and the rims' pixels.
- **A stride length per design and a planted foot** are numbers only, and a shorter stride also smooths.

## The frame

Paint at 2x, p50 / p99 in ms. The passes of one crowd run spread by about 2 ms at p99.

| What | Judged board | Crowd of 235 |
|---|---|---|
| `main` | 6.19 / 14.09 | 5.50 / 24.76 |
| 12 poses | 6.04 / 12.97 | |
| 24 poses | 6.08 / 13.47 | |
| 24 poses, stand-in by pose | 6.60 / 14.77 | 5.76 / 26.39 |
| 6 poses, stand-in by pose | | 5.53 / 23.15 |
| 64 facings | 6.43 / 14.96 | |
| flat material | 6.05 / 14.36 | |

Every number of the judged board is within its noise. A picture placed again costs 14 us in either material; an outline
1.1 ms, then a rim 0.3, a halo 0.6, a heat 0.6 ms.

The draft's cut material (`draft/enemy-direction`, a Champion Golem, a noisy machine) painted a first sight in 5.2 ms, as
long as today's gouache for the same body, because one cut mass is many faces: about 150 against 9 balls. Its picture is 70 %
larger and its outline takes twice as long. Fewer faces a mass is the lever.

## The pictures

Counted with nothing held back, at 2x, on the judged board (peak 65 enemies). A maximized window asks 1.2 times the
pixels.

| Setting | Plain, Mpx (room 16) | Coated, Mpx (room 8) |
|---|---|---|
| 6 poses, 32 facings (`main`) | 1.2 | 6.0 |
| 12 poses | 1.6 | 8.4 |
| 24 poses | 2.5 | 13.1 |
| 6 poses, 64 facings | 1.5 | 7.2 |
| 24 poses, 64 facings | 2.9 | 14.3 |
| 6 poses, three body looks each | 1.6 | 8.7 |

- The harness's line of kept pictures reads low: it paints one frame in twenty ticks and reports what was painted, not
  what play asks for. Size a shelf by the count (`PictureDemand`).
- The crowd asks for 72.6 Mpx of plain and 108 Mpx of coated pictures, 100 of them boon rims that each hold a copy of
  their body. No budget makes it fit; the allowance and the stand-ins keep its frames short. A rim kept as its line
  alone is 42 % of the pixels.
- A body with no stand-in is painted whatever the allowance says. In the crowd that is 1,792 bodies at 6 poses and
  4,798 at 24; with a stand-in by neighbouring pose it is about 500 at either.

## The step at a pose change

The largest move of a part from one pose to the next, in screen pixels at 2.16x, lowest rank to highest (`PoseJumps`):

| Look | 6 poses | 12 | 24 |
|---|---|---|---|
| Walker | 4.5 | 2.6 | 1.3 |
| Golem | 4.6 | 2.7 | 1.4 |
| Drone | 3.8 to 7.0 | 2.2 to 4.1 | 1.3 to 2.3 |
| Runner | 6.4 to 11.8 | 3.7 to 6.8 | 1.9 to 3.5 |
| Courier | 6.1 to 11.3 | 3.5 to 6.5 | 1.8 to 3.4 |
| Bronze Bull | 5.3 to 8.3 | 3.0 to 4.8 | 1.6 to 2.5 |

A Champion is 1.8 times a Grunt and steps 1.8 times as far, so the count that reads smooth depends on the body's size on
the screen.

**Parts that jump at any pose count.** `PoseJumps` names five looks: Relay, Sand Reaver, Sandling, Gale, Raincloud. It
matches a part with the same part of the next pose, so it also names a part that turns into where its twin stood. Painted
at 24 poses and compared picture by picture (2026-12-22), the busiest 8-pixel block changes at the worst pose against
the usual one:

| Look | Worst | Usual | What it is |
|---|---|---|---|
| Sandling | 29 | 6 | a grain ends at full size and another starts at full size: a real pop, twice a stride |
| Raincloud | 28 | 6 | a streak of rain does the same: a real pop |
| Sand Reaver | 30 | 18 | its grain, half lost in the step of its feet |
| Gale | 98 | 62 | its wisps take each other's place, but at three heights: a small jerk |
| Relay | 29 | 24 | its four arms take each other's place: no jump |

So the Sandling, the Raincloud and the Sand Reaver need grains that grow in and shrink away, the Gale wisps of one height, the Relay
nothing. `films.py motion` shows none of these, since they are a few pixels of a picture.
