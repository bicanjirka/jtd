# The Aerie's visual inventory

Made for `docs/features/FEATURE-tower-visual-polish.md`, which holds the rules. The Test column's words are in
`mortar.md`. "Shows today" is main at `bb9bef094`; files without a path are in `td.ui.tower`. An ID such as E3 is settled
under "Decided". `FEATURE-board-clarity.md`, section 6, settled that the eggs go and the missiles show as a gauge.

## Nodes

| Tier | Node | Kind | Shows today | Test | Verdict | Part |
|---|---|---|---|---|---|---|
| 0 | Freeze | free | The frost missile | explains | shipped | |
| 0, II | Deep Freeze, II | stat | Nothing | none | keep | |
| 0, I | Wide Comb, II | stat | More eggs in the nest (`AerieEffectFrameBuilder:135`) | acts | more pips in the gauge | cues |
| I | Wider hunt, faster missiles | free | Nothing | tier | **add** a longer spire for it, E4 | body |
| I | Release | ability | 14 notches round the socket, on the plain look only (`AerieWorks:113`); white tip and haloed eggs at 13 (`AerieWorks:124`, `NestArt:277`) | acts | keep the tip, on every look; **remove** the notches, E3 | cues |
| I | Sharp Sting | stat | Nothing | none | keep | |
| II | Rime | free | Nothing | tier | **add** hard crystals at the foot, E4 | body |
| II | Ruby | pick | A red spire out of a geode (`AerieWorks:221`), its missile, eggs and birds | apart | redraw; the missile shipped | body |
| II | Shade | pick | A dark horned tower with green slits (`AerieWorks:286`), the same | apart | redraw; the missile shipped | body |
| II | Feeding, High Perch | ability, stat | Nothing | none | keep | |
| III | Accuracy | free | Nothing | tier | **add** a finer, sharper tip, E4 | body |
| III | Ice Wake | pick | A dashed ring with specks round an enemy it froze, frost-blue for every ice (`IceWakeArt:63`) | explains | redraw in the ice's colour | grounds |
| III | Shatter | pick | Ten slivers (`AerieEffectFrameBuilder:217`), the Scorcher's too | explains | redraw once for both: done with the Scorcher's shots (`ShatterArt`) | shots |
| III | Rich Brood | ability | More coloured eggs | acts | in the gauge | cues |
| III | Quick Brood, Sharp Sting II | pick | Nothing | none | keep: alike | |
| IV | Alarm | free | A bell beside the tower and lit lane ends while it sounds (`AlarmArt:34-54`); the lane ends always the plain Aerie's blue | tier | the window lights, E8, E10; **remove** the bell, E17 | body, cues, abilities |
| IV | Moonstone | pick | A white tower with a blue cap and a needle (`AerieWorks:345`); its missile | apart | redraw; the missile shipped | body |
| IV | Bloodstone | pick | The Shade's tower out of the Ruby's geode, a red heart between the horns (`AerieWorks:385`) | apart | redraw | body |
| IV | Eagles | ability | Two gold eagles fly and carry (`AerieEffectFrameBuilder:114`); whether they are ready, nowhere | acts | **add** the pip, A2: done; redraw, E15 | abilities |
| IV | Ice Shockwave | ability | One thin ring over the board (`AerieEffectFrameBuilder:123`); whether it is ready, nowhere | acts | **add** the pip, A2: done; redraw as a front of ice, E16 | cues, abilities |

## Not a node

| Thing | Shows today | Test | Verdict | Part |
|---|---|---|---|---|
| Footing | The shared ladder | tier | keep | |
| Spire | A tall faceted needle, the straightest body of the old set | | redraw flat, close to today's | body |
| Nest | A bowl at the foot with eggs; an empty place is a black hole (`NestArt:31`) | acts | **remove** eggs and bowl, E1; missiles leave from the spire's tip | body, cues |
| Gauge | None | acts | **add** a pip a place in its missile's colour, filling as it loads (settled) | cues |
| Birds | One to four circle the tower always, asleep, jammed and frozen too (`FlockArt:131`); the Ruby's are sparks | none | redraw; they circle between waves and perch in a fight, E2 | cues |
| Tip's glow | Breathes always | none | **remove**, A1 | cues |
| Flash at a launch | The glow jumps to a cell wide and back with every missile, several times a second (`AerieWorks:114`) | none | **remove**, E5 | cues |
| Horns', heart's and slits' halos | Steady (`AerieWorks:262`, `336`) | none | **remove** the halos, keep the bright tone, A1 | cues |
| Missiles and their trails | Flat | | shipped; their start moves with E1 | shots |
| Hit | None of its own: the enemy wears the ice | explains | keep | |

## Findings

- **Without eggs and bowl only the birds say "nest", which is what the tower is.** In a fight they must be seen perched.
- **Eleven places and a spell's pip in one gauge:** Moonstone's is the widest of all. Two rows, drafted at 1x.
- **A plain Aerie counts its freezes to a Release round its socket; four looks do not.**
- `docs/GAMEPLAY.md` says why the Aerie wears no gauge; that line changes with the cues.
- Ruby and Bloodstone stand on soft grey lumps, their geode: they read as rubble.

## Done with the body

On branch `polish-aerie`, worktree `C:/Users/juras/AppData/Local/Temp/claude/aerie/work`. Beside it are `before` (commit
`2971c0d5a`), `old/` and `new/` with the sheets, and `brief.md`. The parts every look is cut from are in `AerieCut`; the
looks are in `AerieWorks`.

- **The plain Aerie (E6)** is a spire of frost. Its round shaft of ice carries uneven blades of frost, two of them
  starting partway up. A crown wider than the shaft has icicles hanging from it, and a needle rises out of the crown.
- **The tiers (E4):**
  - Tier I lengthens the shaft and the needle.
  - Tier II grows rime: crystals on the footing in each look's own matter. The Ruby's ruby shards stand in for it.
  - Tier III draws the needle finer and longer.
  - Tier IV adds a dark window up the spire with a sill in the look's light (E8).
- **Ruby:** a six-faced ruby shaft out of a jagged geode of dark rock, tapering into a faceted point, with a shorter
  twin grown against it.
- **Shade:** a square dark tower with its corner to the viewer and blades at its foot. It has a flaring dark crown, two
  horns in its stone's tone that splay and turn in round a pale green point, and green slits on its left face.
- **Bloodstone:** that tower in blood-dark stone. Rubies break out past its walls, and a ruby heart sits between the horns.
- **Moonstone:** a white marble spire, over a greyer footing, on a raised foot, parted by a dark joint and banded in gold at the foot. Four gold prongs
  hold a blue moonstone cut round.
- **E1:** the nest is gone, along with its eggs and its code. The missiles leave every look's point (`TowerAnchors.topAt`).
  Its test of places and eggs went with it; the gauge's test comes with the cues.
- Ice grows in six faces, against the eight of `docs/UI.md`'s rule for a body.
- **Turned down on the way:** a needle with perches, stepped drums after the flat set, and clusters of freeze crystals
  (E6, E7). For Tier IV: a bell, raised masonry and a mark (E8).
- **Accepted:** a front-row spire's point rises into the back row's footing in a block (E9).
- **Not seen:** a sold Aerie sinking into its footing, which only the live game shows; it is for the wrap-up's live pass.
  Asleep is the idle row: the Aerie's bodies do not change with the stance.
- **Left to the cues:**
  - The tip's glow and flash (A1, E5).
  - The notches (E3).
  - The gauge.
  - The birds, which a sheet draws across the Shade (E2, E7).
  - The window lit against a shaking tower whose birds take wing (E8).

## Done with the cues

Films and sheets in `new/` beside the worktree: `land.gif`, `alarm-window.gif`, `alarm-choice.gif` (the two Alarms of E8),
`states.png`, `nodes.png`, `tiers.png`.

- **The tip (A1, E3, E5):** every look's lamp is `Lamp.call` in its own light, dark until a tier waits. The breathing glow, the
  flash at a launch and the plain Aerie's notches are gone. While the next freeze sets off a Release, the tip burns white
  with a wide glow on all five looks.
- **The Alarm (E8, E10):** at Tier IV the window up the spire lights in the look's light while the Alarm sounds
  (`TowerCue.ALARM_RINGING`, a kept mark and a small steady lamp). The bell beside the tower stays for the abilities part.
- **The gauge (settled, E11):** a crystal a place, front first, in its missile's colour, empty ones one neutral hollow
  on every look, so that no dark missile reads as empty, the next to load filling from its foot in the colour it will
  hold (`NestGaugeArt`, `TowerGaugeDraw.Nest`). Past seven places it runs on in a second row, the pips beside the shorter one. A Release's pip (`SpellLook.RELEASE`) comes before the spell's, its rim
  filling with the freezes. It is hidden while there is nothing to tell. Wide Comb and Rich Brood show there, and nowhere else.
- **The birds (E2, E7, E10):** between waves they circle as before. In a fight they come down, one after another, raise
  their wings to fold them and sit still, each on a perch of its own (`WorkAnchors.perches`). Two sit high on the look's own matter: the frost crown's rim,
  the Ruby's front geode points, the Shade's and Bloodstone's horns. The Moonstone's eagles, too large for its top, flank
  the spire on its footing. The rest sit on the footing's front corners. They take wing while the tower stirs: a Release,
  a cast, the Alarm's ticks (`AerieTower.ticksSinceStirBegan`, `ticksSinceStirred`). They stay up a while after the stir,
  then land again. The calm clock they read is shared with every tower (`TowerCalm`).
- **Weakest:** at 1x a sitting tern is a few pixels, and white on the frost crown it shows mostly as its gold beak;
  only larger birds would help, a change to the shipped flock. The Moonstone's sitting eagles are pale on pale marble,
  left to the abilities, which redraw the eagles.
- **Not measured:** the gauge and the sitting birds are kept pictures, and birds that sit cost less than birds that fly.
  The tower's speed run comes after its last drawing part.
- **Left to the shots:** the missiles leave the tip unchanged. **Left to the abilities:** the bell and the lit lane ends,
  in one colour; the eagles and the Ice Shockwave.

## Done with the shots

Films in `shots/` beside the worktree: `draft.gif` (old above new, every kind), `cmp-ruby.png`, `cmp-moon.png`,
`frost-cmp.png`, and `l0-close.png` on the warm floor.

- **The tails (E12):** every layer of every missile's tail lets the floor through (`MissileTails.SHEER`). Where layers lie
  over each other, just behind the stone, the tail is densest; past that it is a mist. The stone is the one solid thing,
  and a volley reads as stones, not as one bright chain. Shapes, colours and timing are the shipped ones.
- **Kept:** the missiles leave every look's point, done with the body (E1). The Shatter's slivers shipped with the
  Scorcher's shots. The hit is the ice the enemy wears.
- **Weakest:** the Ruby's red blades still pull the eye most of the four; the Shade's dark veil is faint on a dark floor.
- **Not measured:** see-through layers over the same areas as before. The tower's speed run comes after its last drawing
  part.

## Done with the grounds

Films in `grounds/` beside the worktree: `draft.gif` (old above new, every ice), `round6.png`, `crowd-final.png` (Bloodstone
wakes overlapping on level 5; `crowd-close.png` and `crowd-groups.png` are the turned-down looks of E14), and the in-play
films in `old/` and `new/` (`film.sh`, `crowd.sh`).

- **The Ice Wake (E13, E14)** is frost on the ground round the enemy, in place of the blue ring with specks: an uneven
  rim at the true reach, and three clumps of rime growing in from it. The middle is left to the enemy's own ice. It wears
  the ice the enemy wears (`IceWakeMark`, the Shatter's tones): frost blue, ruby red, shade grey. A stronger ice that takes
  the freeze over turns its wake too. Each cell an enemy stands in picks one of three lies of the rime, so neighbours
  differ.
- **Wakes that overlap are one frost (E14):** every wake on the board is one draw (`IceWakeDraw`). A rim or rime that the
  reach of its own ice or a stronger one covers is left out, so rims never cross, and a stronger ice lies over a weaker.
- **Kept:** it comes with the freeze's hit and goes as the enemy's ice breaks off, without growing or melting (E13).
- **Cost** (`pick=aerie.ice_wake --draws`, every Aerie with the wake): 0.089 ms a frame at 2x, its own p99 0.33, against
  0.045 and 0.25 for the per-wake pictures it replaces. It is drawn live: freezes and thaws in a crowd change the wakes
  almost every tick, so a kept picture of overlapping wakes was drawn again nearly every frame. The run found it no
  slower than its base.
- **Weakest:** without a sheet the rim alone carries the reach; on the warm floor the frost rim is a cool grey.
- **Not checked:** the look checks under every level's light and `squint`.
- **Left to the abilities:** the Ice Shockwave, which leaves no ground of its own.

## Done with the abilities

Films in `abil/` beside the worktree (`abil.sh`: level 0, a tier IV Aerie at the exit, sixteen walkers): `old-close-*.gif`
the old spells, `r5-carry-z.png` the eagles out, carrying and home, `r6-z.png` the front at 2x, `r4-1x.png` at 1x.

- **The eagles (E15)** are the Moonstone's own two, the flock's bronze eagles with white heads: they leave from between
  its perches, so the flock lacks them while they are out, and grow on the way out to their carrying size and shrink on
  the way home, without a pop. Carrying, they hang either side of the enemy, splayed apart, talons down to its top, so it
  hangs between them; home, they turn from that toward the tower. Their wings beat through every pose between up and
  down, so the beat does not strobe. The bronze answers the cues' "pale on pale marble": the white MOON_EAGLES are gone.
- **The Ice Shockwave (E16)** is a front of ruby ice in place of the thin ring: clusters of faceted crystals root behind
  the edge, over a band of dark ice, with a bright edge at the true reach. Crystals show from the first frame and stand
  denser as the front grows long, so it reads at 1x as a wall, not a dial.
- **The Alarm (E17)** has no bell: the window up the spire lights, and the lane ends light in the Aerie's blue.
- **Cost** (`pick=aerie.ice_wake --draws`, against the base before the grounds): the front is 0.07 ms a frame at 2x in play
  and 1.2 ms (p99 1.8) in a boss's held frames, where it stands at its widest on the board. Its edge and band are
  opaque and stroked only where they cross the board. Paint is 16 % faster than the base at p50; the run found nothing
  slower.
- **Weakest:** in a crowd the carried enemy is told by the talons alone, since the eagles' wings cover its neighbours;
  a perched eagle on the Moonstone's spire still reads as a hilt from some headings.
- **Not checked:** the spells on the lightest level; the look checks; a second review round after the fixes to the first.
- **Left to the wrap-up:** the Fable review, which should look at the carrying eagles in a crowd.

## Decided

By the requester on 2026-12-20. A1 to A3 are every tower's, in the feature doc's "Decisions made".

- **E1** No nest: the missiles are in the gauge only and leave from the tip of the spire, which a waiting Release lights. Turned
  down: the bowl on top of the spire, or empty at its foot.
- **E2** Between waves birds circle the tower. In a fight they sit on it, still, and take wing only for a Release, the Alarm or
  the spell. Their number is the cues' draft's. Turned down: no birds; a flock that always circles.
- **E3** The notches round the socket go; the tip calls on all five looks.
- **E4** Tiers: a longer spire, crystals at the foot, a sharper tip, the bell. In place of today's shards and buttresses.
- **E5** No flash at a launch.

By the requester on 2026-12-21, in the body's drafts:

- **E6** Every look is a spire, crafted from its matter, each carrying its lore and the look of its mechanics: frost for the
  Aerie, ruby, the Shade's dark tower, Bloodstone's blood-dark stone, the Moonstone's marble. Turned down: an ice needle
  with crystal branches as perches (it read as a sword); stacked stepped drums after the flat set; a cluster of freeze
  crystals.
- **E7** No perches on the body. E2's birds sit on it in a fight wherever the cues find room.
- **E8** No bell: Tier IV marks the Alarm with a window up the spire for now. In cues, a window lit while the Alarm rings is
  filmed against the whole tower shaking while its birds take wing, and the requester chooses. Turned down: a bell (it did
  not read as one); raised masonry round the foot; a mark on the face.
- **E9** A front-row spire's point may rise into the footing behind it in a block: tall bodies under the board's camera
  do, as today's did. Shorter spires would work against the tiers reading taller.

By the requester on 2026-12-21, in the cues' draft:

- **E10** The Alarm lights the window up the spire, and the birds take wing. Turned down: the whole tower quivering, and
  both together. The birds keep today's numbers by tier. Turned down: two at most; one more each.
- **E11** The nest's places are upright crystals, and the gauge counts the freezes toward a Release as a pip of its own.
  Turned down: round pips like a spell's. The Release's pip was the requester's ask; its look is the cues' draft's.

By the requester on 2026-12-21, in the shots:

- **E12** The missiles' tails were too dominant: each tail layer is see-through, at 40% of the floor hidden. Turned down:
  fainter still, a fainter Ruby alone, a milder change.

By the requester on 2026-12-21, in the grounds' draft:

- **E13** The Ice Wake is frost on the ground: a faint sheet to its reach, rime in clumps from the rim, in the colour of
  the enemy's ice. It shows and goes with the freeze. Turned down: today's ring, recoloured; a wake that grows and melts,
  which would need the engine to record when each freeze began.
- **E14** Overlapping wakes are one frost: one rim, nothing crossing, a stronger ice over a weaker. The sheet goes, since
  merging it cost more than the Aerie's whole share of the paint. Turned down: the sheet kept and merged; merged rims over
  sheets that still double; the overlap left as it was.

By the requester on 2026-12-21, in the abilities' draft:

- **E15** The Moonstone's Eagles are the tower's own two: they leave its perches, which stay empty while they are out,
  fly straight to the enemy, hang over it with their talons down while they carry it back, and fly home, growing to
  their carrying size as they leave and shrinking back to the flock's as they return. The flock and the spell wear one
  eagle, bronze-gold with a white head, so that it shows on the white marble. Turned down: the spell's white and blue.
- **E16** The Ice Shockwave is a front of ruby ice: clusters of crystals growing out to its true edge, with a thin bright
  line on it. Turned down: today's thin ring.
- **E17** No bell by the tower: the lit window and the birds taking wing tell that the Alarm sounds, and the lit lane
  ends, in the Aerie's blue whichever look sounds it, tell why. Turned down: the bell in the lanes' blue.

## Lore

Moonstone's line changed in `docs/CONTENT.md`: it promised more birds than ever, and has the fewest. Ruby's, Shade's and
Bloodstone's fit. With the body, the three lines that named a nest now name the spire of ice (requester, 2026-12-21).
