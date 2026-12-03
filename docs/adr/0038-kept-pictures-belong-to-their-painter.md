# 0038. Kept pictures belong to the painter that keeps them, reached through the paint it opens

- Status: Accepted
- Date: 2026-12-03
- Amends: [0033](0033-beings-are-painted-by-one-hand.md), [0034](0034-a-tower-is-a-painted-work.md)

## Context
Kept pictures had two owners. The ground and the zone patches were instances the renderer held; the stamps, the
glows, the enemies' and the towers' `BeingPictures` and their memos were static, shared by every painter in the
process, against "no static mutable fields" (`docs/DESIGN.md` §3). `BeingPictures` said it was the EDT's, documented
methods safe on any thread, and mixed confined fields, locked shelves and concurrent maps; every caller was on the
painting side. One allowance for pictures first seen was a static as well, opened by each `BeingPictures` and closed
by whichever warmed first. The performance harness builds three renderers, which shared one set of budgets.

Some sixty files of art reach the stamps from static methods, through some 250 methods that take a `Graphics2D`.
Handing a store to each of them adds a parameter that all but the last pass on untouched.

## Decision
- `td.ui.paint.KeptPictures` is everything one painter keeps from one paint to the next: each `Part` a look keeps
  (the stamps' shelf, the glows, the beings' pictures and the memos that name their arts) and the one allowance a
  paint of the board spends on pictures first seen. A look declares its part as a constant
  (`KeptPictures.Part.of(...)`); the store makes it the first time a paint asks for it. A part above `td.ui.paint`
  (`BeingPictures`, an enemy's or a tower's memo) is still the store's, so the layer map is unchanged.
- The painter owns the store and paints through it: `Java2DFrameRenderer` holds one and opens it with `paint` (a still
  render) or `paintBoard` (a loop that paints the board frame after frame: the allowance, then wanted pictures in the
  time it left). A panel that shows the board's art holds one too (`GlyphPainter`, `PanelEnemy`).
- Inside the paint the store is reached through a `ScopedValue` bound for that paint (`KeptPictures.current()`), on
  the thread that opened it; outside one it throws. Every store asserts that all its paints run on one thread, the
  first that painted with it (`Threads.assertOn`): the EDT in the game, a tool's own thread headless.
- So everything in a store is confined to one thread and nothing in it is locked. A static may hold only what never
  changes, or a memo of a pure function that both threads read, which is concurrent: the works built per pose
  (`TowerWorks`), which the frame build reads for anchors.
- An art is a being and the seed its paint comes from (`BeingPictures.art(being, seed)`), so a picture's key holds
  everything its drawing reads by construction; a placement no longer carries a seed.

## Consequences
- Each renderer has its own budgets and its own allowance: the harness's three renderers no longer evict each other's
  pictures or share an allowance.
- A painter that paints the board's art outside a paint fails at once with a message, rather than writing to a
  shared cache. A new way into that art from a panel goes through a painter that holds a store.
- A panel's pictures are kept apart from the board's: an icon is painted once per panel that shows it.
- The art keeps its static entry points; a stamp costs one `ScopedValue` read and one map lookup more.
- An art's id is never dropped while a picture of it may be kept, so the arts a store has named are not bounded: past
  a count far above what the game makes, it logs once that a look hands new beings for what it draws alike.

## Rejected
- *A store parameter on every painting method*: a parameter threaded through some 250 methods that do not read it,
  in every art file, for what one binding per paint carries.
- *One store per thread (`ThreadLocal`)*: a static by another name; the harness's renderers would share it again, and a
  frame build that reached for a picture would silently get a store of its own.
- *Locking each cache*: every caller is on the painting thread; a lock would say otherwise.
