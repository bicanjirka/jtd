# 0036. A Nuke's light is kept on the wall clock by the board renderer

- Status: Retired 2026-12-08: a deviation inside one class;
  `BoardLightClock`'s Javadoc and `BoardLightClockTest` hold it
- Date: 2026-12-02

## Context
A Nuke covered the whole board in near-white for 0.3 s of game time. At fast speed that is 90 ms, at super-fast about
one frame, and a Barrage with Fusion or several Mortars made a run of one-frame full-screen flashes: the pattern
photosensitive guidelines warn against (WCAG: no more than three flashes a second). The softened light (effects
request §6) is a rule on the wall clock: at most one board-wide brightening begins a second, Nukes inside that second
share it, and it rises and falls over several frames whatever the speed. A moment the domain stamps lives
`MomentMemory.TICKS`, 0.18 s at super-fast, so no tick stamp can carry a 0.6 s fade, and ADR 0027 rejected the frame
builder remembering moments.

## Decision
- `td.ui.board.BoardLightClock`, owned by `BoardRenderer` on the game-loop thread (as `TowerSheetCache` is), keeps one
  immutable brightening: when it began on the wall clock (`animationSeconds`) and where. Each frame the Mortar's effect
  builder lists the Nukes still showing; the clock tells the new ones by their start tick against last frame's, and
  begins a brightening only if the last began at least a second ago. Its strength eases up and down to nothing within
  0.6 s; the light it gives falls off from white-hot at the blast to at most a quarter far off.
- `RenderFrame.boardFlash` carries the light as a `BoardLightDraw`; `BoardLightPainter` paints it in
  `Java2DFrameRenderer`: thrown shadows under the scene, rims lit toward the blast (the `Lit` coat) and silhouettes
  where it blinds over it, then one even fill and one kept picture of the falloff. Only what stands within the
  falloff's reach takes a shadow or a rim, at most 24.
- The limits are tested on plain values (`BoardLightClockTest`): a harm, a photosensitivity limit, not a look.

## Consequences
- A deviation from ADR 0027: one value outlives a frame in the frame build, in a long-lived renderer, for a rule no
  tick stamp can carry. Nothing else the frame build draws is remembered.
- The light runs on the wall clock: paused, it finishes its fade; a Nuke seen while paused lights the board once.
- A Nuke's light and mushroom no longer depend on the game's speed to stay calm.

## Rejected
- *Limiting in the Mortar*: gameplay code timing a visual.
- *Limiting in the painter*: the EDT skips frames, and a skipped frame would skip a Nuke's start.
- *A tick moment held longer for the Nuke*: at super-fast it would still pass in a fifth of a second.
