# `td.path` (+ `smoothing`)

- `ArcLengthPath` is the single answer to "where is distance *d*"; enemy movement and the path markers both use it.
- A lane may change in play (`Lane`, ADR 0044). Walk, draw or aim by the path as it runs now; what is measured once and
  kept means the lane as authored.
- `FinishLine` is the one answer to "about to leak" and to where a lane's end begins; never compare a path share to
  a number elsewhere.
