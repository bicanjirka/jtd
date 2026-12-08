# 0037. Paint is timed by family in the performance harness

- Status: Retired 2026-12-08: a dev tool's option;
  `td.PerformanceHarness`'s Javadoc and `docs/ARCHITECTURE.md` §8 hold it
- Date: 2026-12-02

## Context
The harness gated the paint as one total, at 1x and at 2x. The visual revamps give each family of board visuals (the
ground and its fields, what stands on zones, towers, enemies, shots with impacts and fire, signals) a share of the 2x
budget, so that one family cannot eat another's room. A total says the paint is over, not whose share is; a Flight
Recorder profile says where, but by method, and only on a run made to profile.

## Decision
- `td.ui.render.PaintFamily` names the families. `PaintFamily.of` charges each `BoardDraw` kind to one in an
  exhaustive switch, beside `DrawHeight.of`; the compiler asks a new kind for both.
- `Java2DFrameRenderer` takes a `PaintClock` and tells it, family by family, what it paints: the ground, the path
  marks with the cell highlight, and the zone patches as one block each, the scene draw by draw, the board's flash as
  one. The game and the gated paints use `PaintClock.none()`.
- On `--shares` the harness paints each sampled frame a third time at 2x through `FramePaintTimer.byFamily`, whose
  clock adds up the nanoseconds per family, and prints one line: each family's median of the passes' p99 against its
  share. `--gate-shares` does the same and makes a family over its share fail the run; the 1x and 2x gates stay judged
  on the untimed paints.
- A plain run does not time the families: the paint is most of a run's length, and the third paint was more than a
  third of it, on every run of every loadout, for a figure only a paint change needs.

## Consequences
- The family pass reads the clock twice a draw, so its families add up to a little more than the untimed 2x paint.
  A share is judged on the family pass, the 16 ms gate on the untimed one.
- A family's figure is the p99 of that family alone; the p99s of the families do not add up to the p99 of the whole.
- A run with shares paints each sampled frame three times, so it takes longer, and a `--jfr` profile with shares
  samples the third paint too.
- The game's painter makes one call to a clock that does nothing, and charges each draw to its family, a type
  switch, on every draw.

## Rejected
- *Shares on every run*: tried first; it made every run of every loadout half as long again.- *Timing inside the gated 2x paint*: the clock would move the figure the gate judges.
- *Shares from a Flight Recorder profile*: sampled, by method rather than by family, and only on a profiled run.
- *A clock per draw record kind*: a kind's share is a decision of the art, a family's; per kind the report is a
  profile again.
