# `td.path` (+ `smoothing`)

Pixel geometry of a path: nothing here knows a wave, an enemy or the world.

- `Point` = integer cell coordinates (level authoring, `PathCoverage` results). `Vec2` = pixel
  coordinates, the only thing a `Path` stores. Convert only in `PathBuilder`/`PathCoverage`.
- Corners → `PathBuilder.build` → `PathSmoothing` → `Path`. Consecutive corners may be any
  distance and angle apart (one straight leg).
- `ArcLengthPath` is the single answer to "where is distance *d*"; enemy movement and the path
  markers both use it. `of` returns empty for a path under 2 points or of zero length. `poseAt`
  clamps rather than extrapolates.
- Buildability comes from the final geometry (`PathCoverage.unbuildableCells` supersamples),
  not the authored cells. It takes scale/width/height, not the cell array. Multi-path levels
  use the union.
- Smoothing: `PathSmoothing.none()` is the identity, never `null`. `cornerPull` is a fraction of
  the shorter leg, capped at 0.5; degenerate corners stay unrounded. A new rounding is a
  `CornerCurve` handed to `CornerSmoothing`: it supplies only one corner's curve.
- `PathColor` is level content (RGB, no AWT), not a `Palette` role.
- `FinishLine` is the one answer to "about to leak"; never compare a path share to a number elsewhere.
