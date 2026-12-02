# 0037. Paint is timed by family in the performance harness

- Status: Accepted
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
- The harness paints each sampled frame a third time at 2x through `FramePaintTimer.byFamily`, whose clock adds up the
  nanoseconds per family, and prints one line: each family's median of the passes' p99 against its share.
- The shares are reported on every run. `--gate-shares` makes a family over its share fail the run; the 1x and 2x
  gates stay judged on the untimed paints.

## Consequences
- The family pass reads the clock twice a draw, so its families add up to a little more than the untimed 2x paint.
  A share is judged on the family pass, the 16 ms gate on the untimed one.
- A family's figure is the p99 of that family alone; the p99s of the families do not add up to the p99 of the whole.
- A run paints each sampled frame three times, so it takes longer, and a `--jfr` profile samples the third paint too.
- The game's painter makes one call to a clock that does nothing, and charges each draw to its family, a type
  switch, on every draw.

## Rejected
- *Timing inside the gated 2x paint*: the clock would move the figure the gate judges.
- *Shares from a Flight Recorder profile*: sampled, by method rather than by family, and only on a profiled run.
- *A clock per draw record kind*: a kind's share is a decision of the art, a family's; per kind the report is a
  profile again.
