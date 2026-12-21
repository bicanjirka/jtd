# Player spells: draft looks and polish briefs

A draft is what the build phase commits: plain, correct in reach and timing, made of existing role colours. A brief is
what the polish phase starts from; it gives the aim, not the shapes (`.claude/skills/jtd-visual-polish/SKILL.md`,
step 2). `docs/UI.md`'s flat style binds both: a round mark on the ground means an area that acts; a line on the ground
is a hairline over a faint halo.

## Phase 11: aims, marks, tiles (a family; the skill's whole order)

| Look | Draft (phases 3 to 5) | Must say | Stays | Judged by |
|---|---|---|---|---|
| Circle aim | a hairline ring at the true radius, a faint fill | where it reaches, exactly | the radius | told from a zone that already acts; seen on the darkest floor; enemies inside still seen |
| Storm Cloud's aim | the circle, a smaller ring for the snap distance, a tick on the enemy it would take | whom the cloud will follow, or that it will stand | both radii | the taken enemy found in a crowd |
| Line from the tower | a hairline lane of the true width, board edge to board edge through the tower | the whole path and its width | width, heading | told from the Sniper's shot lane and the Scorcher's flame |
| Free line | a dot where pressed, a lane to the cursor, a ring per landing | where each shell lands and how wide it blasts | the landings, the blast radii | landings counted at a glance; the Nuke's mark unlike a shell's; the called Flare's mark unlike both |
| One unit | a ring under the unit under the cursor, its name over it | which one of a crowd | the picking radius | two overlapping enemies told apart; unlike the selection ring |
| Path cell | the cell outlined; a short bar across each lane on it; the stretch its crowd would fill | what it blocks, every lane on the cell | the cell, the spread | a crossing of two lanes read as two |
| The Eagles' stretch | the reachable part of each lane lit | where an enemy must be | the distance | told from the lane's own marks and the Alarm's signs |
| Invalid | the same marks in the blocked role (as a blocked placement) | "this casts nothing" | - | told without colour too (a broken line or a cross) |
| Casting tower | a ring round its footing in the spell's colour | which tower casts | - | found among twenty towers; unlike the selection outline |
| Ready mark | the lit pip, always shown | this tower holds a charge | - | counted across the board in a second; calm (it lasts whole waves); every level's light |
| Spell tiles | three-tone marks, one per variant | which spell, whose | the tile's size, the 40-unit grid, the tower's colour | read at tile size beside the tower tiles; told apart without colour; the three Unchained variants and the two stones unlike |

- "Before" is the commit of phase 5 (the drafts). Films: each aim swept across a board, valid to red and back; the
  ready mark through a wave start and a cast.
- An aim can be held on screen for a whole boss's turn, so judge `--draws`' held-frames table.
- Neighbours to look at: the placement hover and its range ring, the selection outline, the Charge gauge.

## Phase 12: the Rift's (a family of two)

| Look | Draft (phases 6, 7) | Must say | Stays | Judged by |
|---|---|---|---|---|
| The Tether on an enemy | a violet hairline from the enemy to the nearest tear of the Rift, a ring on the enemy | held, marked for every tower, cannot hide | the hold's time | found in a crowd; unlike Priority's and Reveal's own marks, which it wears too; its end told |
| The Tether on a tower | the same thread to a tower, its footing lit violet | faster, for how long | the Frenzy's time | unlike the Beacon's Lit; calm for nine seconds |
| The Breach | a dark disc with a violet rim at the true radius; the taken enemies shrink to its middle over the fall; a ring where each returns | the floor opens, these are gone, here they come back | radius, the fall's time, the time away | the rift, not a blast; who was taken and who was not (a Boss, a flyer left standing); the returned found again at their lane's start |

- The Rift is the darkest floor; the Monolith's round already tears it wider (`GroundSign.SEAM`). The Breach must be
  told from those cracks.
- "Before" is the commit of phase 7.

## Phase 13: the new tower spells (three single looks and one family)

| Look | Draft (phases 8 to 10) | Must say | Stays | Judged by |
|---|---|---|---|---|
| The plane | a flat dart with its shadow, flying the line | a strike is coming along this line | speed, heading | its own look, not a missile nor a bird; each release seen |
| The plane's shells | the Mortar's shells, falling from the plane | these are the Mortar's kinds | every shipped shell, trail and blast | built round the shipped blasts; nothing of them redrawn |
| Lightfall | the Beacon's light record at a second centre, with a rim | the Beacon's light, thrown, for this long | radius, time, what the light's nodes show | told as the same light as its Beacon's; its landing and its end told; unlike a Flare's ground |
| The Menhir | the Obelisk's `MenhirCut` at Tier 0, its rune lit, standing on the cell; three wear steps as cracks | a stone like the Obelisk's blocks here, this worn | the cell, the wear's share, the rune | one style with the Obelisk's own stone; the wear read before it breaks; the crowd behind it still seen; its fall and its break |

- The Menhir is the Obelisk's. It starts only when `polish-obelisk` is on main, and is built round that stone: a change
  to `MenhirCut`'s shape or colours is the owner's yes.
- The Mortar's blasts are the benchmark and are not redone.
- A stone and a thrown light stand through a boss's turn: judge the held frames; a stone goes through `KeptPictures`.
