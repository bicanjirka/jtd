# The Aerie's visual inventory

One row per node and per thing the tower shows whose verdict changed something; what is not listed was kept or had
shipped. Made for `docs/features/shipped/FEATURE-tower-visual-polish-flat.md`, which holds the rules; the Test column's words are in
`mortar.md`. "Shows today" is what it showed before (main at `bb9bef094`); files are in `td.ui.tower`. An ID such as E3
is settled under "Decided". `FEATURE-board-clarity.md`, section 6, settled that the eggs go and the missiles show as a
gauge.

## Nodes

| Tier | Node | Kind | Shows today | Test | Verdict | Part |
|---|---|---|---|---|---|---|
| 0, I | Wide Comb, II | stat | More eggs in the nest | acts | more pips in the gauge | cues |
| I | Wider hunt, faster missiles | free | Nothing | tier | **add** a longer spire for it, E4 | body |
| I | Release | ability | 14 notches round the socket, on the plain look only; white tip and haloed eggs at 13 | acts | keep the tip, on every look; **remove** the notches, E3 | cues |
| II | Rime | free | Nothing | tier | **add** hard crystals at the foot, E4 | body |
| II | Ruby | pick | A red spire out of a geode, its missile, eggs and birds | apart | redraw; the missile shipped | body |
| II | Shade | pick | A dark horned tower with green slits, the same | apart | redraw; the missile shipped | body |
| III | Accuracy | free | Nothing | tier | **add** a finer, sharper tip, E4 | body |
| III | Ice Wake | pick | A dashed ring with specks round an enemy it froze, frost-blue for every ice | explains | redraw in the ice's colour | grounds |
| III | Shatter | pick | Ten slivers, the Scorcher's too | explains | redrawn once for both with the Scorcher's shots (`ShatterArt`) | shots |
| III | Rich Brood | ability | More coloured eggs | acts | in the gauge | cues |
| IV | Alarm | free | A bell beside the tower and lit lane ends while it sounds; the lane ends always the plain Aerie's blue | tier | the window lights, E8, E10; **remove** the bell, E17 | body, cues, abilities |
| IV | Moonstone | pick | A white tower with a blue cap and a needle; its missile | apart | redraw; the missile shipped | body |
| IV | Bloodstone | pick | The Shade's tower out of the Ruby's geode, a red heart between the horns | apart | redraw | body |
| IV | Eagles | ability | Two gold eagles fly and carry; whether they are ready, nowhere | acts | **add** the pip, A2; redraw, E15 | abilities |
| IV | Ice Shockwave | ability | One thin ring over the board; whether it is ready, nowhere | acts | **add** the pip, A2; redraw as a front of ice, E16 | cues, abilities |

## Not a node

| Thing | Shows today | Test | Verdict | Part |
|---|---|---|---|---|
| Spire | A tall faceted needle, the straightest body of the old set | | redraw flat, close to today's | body |
| Nest | A bowl at the foot with eggs; an empty place is a black hole | acts | **remove** eggs and bowl, E1; missiles leave from the spire's tip | body, cues |
| Gauge | None | acts | **add** a pip a place in its missile's colour, filling as it loads | cues |
| Birds | One to four circle the tower always, asleep, jammed and frozen too; the Ruby's are sparks | none | redraw; they circle between waves and perch in a fight, E2 | cues |
| Tip's glow | Breathes always | none | **remove**, A1 | cues |
| Flash at a launch | The glow jumps to a cell wide and back with every missile | none | **remove**, E5 | cues |
| Horns', heart's and slits' halos | Steady | none | **remove** the halos, keep the bright tone, A1 | cues |
| Missiles and their trails | Flat | | shipped; their start moves with E1, their tails see-through, E12 | body, shots |

## Findings

- **Without eggs and bowl only the birds say "nest", which is what the tower is.** In a fight they must be seen perched.
- **Eleven places and a spell's pip in one gauge:** Moonstone's is the widest of all. Two rows, drafted at 1x.
- **A plain Aerie counts its freezes to a Release round its socket; four looks do not.**
- Ruby and Bloodstone stood on soft grey lumps, their geode: they read as rubble.

## Done with the body

The parts every look is cut from are in `AerieCut`; the looks are in `AerieWorks`.

- **The plain Aerie (E6)** is a spire of frost: a round shaft of ice with uneven blades of frost, a crown wider than the
  shaft with icicles hanging from it, and a needle rising out of the crown.
- **The tiers (E4):** Tier I lengthens the shaft and the needle; Tier II grows rime, crystals on the footing in each
  look's own matter (the Ruby's ruby shards stand in for it); Tier III draws the needle finer and longer; Tier IV adds an
  arched window up the spire, a pane in a frame of the look's own matter, alike on all five (E8, E18).
- **Ruby:** a six-faced ruby shaft out of a jagged geode of dark rock, tapering into a faceted point, with a shorter twin.
- **Shade:** a square dark tower with its corner to the viewer and blades at its foot, a flaring dark crown, and two horns
  that rise from it and turn in over a pale green point, crowning it (E18); green slits on its left face.
- **Bloodstone:** that tower in blood-dark stone; rubies break out past its walls, a ruby heart between the horns.
- **Moonstone:** a white marble spire on a raised foot over a darker footing, banded in gold, four gold prongs holding a
  blue moonstone (E18).
- **E1:** the nest is gone, with its eggs and its code; the missiles leave every look's point (`TowerAnchors.topAt`).
- Ice grows in six faces, against the eight of `docs/UI.md`'s rule for a body. A front-row spire's point rises into the
  back row's footing in a block (E9).

## Done with the cues

- **The tip (A1, E3, E5):** every look's lamp is `Lamp.call` in its own light, dark until a tier waits; while the next
  freeze sets off a Release the tip burns white with a wide glow on all five looks.
- **The Alarm (E8, E10):** the window lights in the look's light while the Alarm sounds (`TowerCue.ALARM_RINGING`), crisp,
  with a small steady lamp.
- **The gauge (E11):** a crystal a place, front first, in its missile's colour, empty ones one neutral hollow on every
  look, the next to load filling from its foot (`NestGaugeArt`, `TowerGaugeDraw.Nest`). Past seven places it runs on in a
  second row. A Release's pip comes before the spell's, its rim filling with the freezes. Wide Comb and Rich Brood show
  there, and nowhere else.
- **The birds (E2, E7, E10):** between waves they circle; in a fight they come down one after another, fold their wings
  and sit, each on a perch of its own (`WorkAnchors.perches`): two high on the look's own matter, the Moonstone's eagles
  on its footing either side, the rest on the footing's front corners. A sitting bird has a dark edge, a tail past its
  perch, and the two of a pair sit in two poses (E18). They take wing while the tower stirs: a Release, a cast, the
  Alarm's ticks; the calm clock is every tower's (`TowerCalm`).

## Done with the shots

- **The tails (E12):** every layer of every missile's tail lets the floor through (`MissileTails.SHEER`); the stone is
  the one solid thing, and a volley reads as stones. The Shatter's slivers shipped with the Scorcher's shots; the hit is
  the ice the enemy wears.

## Done with the grounds

- **The Ice Wake (E13, E14)** is frost on the ground round the enemy, in the ice the enemy wears (`IceWakeMark`): an
  uneven rim at the true reach, lit over shaded (E18), and four clumps of rime growing in from it. Each cell picks one of
  three lies of the rime. Every wake on the board is one draw (`IceWakeDraw`): what its own ice or a stronger covers is
  left out, so rims never cross and a stronger ice lies over a weaker. It is drawn live, since freezes and thaws change
  the wakes almost every tick.

## Done with the abilities

- **The eagles (E15)** are the Moonstone's own two, the flock's bronze eagles with white heads: they leave their perches,
  which stay empty while they are out, grow on the way out to their carrying size, fly high abreast, and hold their
  enemy at the shoulders on short talons, splayed either side so that it hangs between them; home, they shrink and settle
  onto their own perches, never across the spire (E18). Their wings beat through every pose between up and down.
- **The Ice Shockwave (E16)** is a front of ruby ice: clusters of faceted crystals root in a band of dark ice behind the
  front and point out the way it goes, the longest to a bright edge at the true reach (E18). Redrawn on 2026-12-22 as a
  swell that goes over what it passes (E19).
- **The Alarm (E17)** has no bell: the window lights, and the lane ends light in the Aerie's blue.

## Wrap-up

- **The review** (Fable, from ready films and sheets: tiers, nodes, states, firing, a block, fights at 1x on the lightest
  and the darkest level, both spells close up) found twelve things. The owner took seven (E18). Three are left in
  `TODO.md`, "Weak spots of the polished Aerie". Two were faults of the films, not the game: spells filmed before the
  abilities' redraw, and birds that never sat on the dark level, which a second level loaded in one preview run caused
  (`TODO.md`). One asked for moments no film had, now filmed: the eagles at 1x on a dark level, a Shatter in a crowd.
- **Speed** (`--full`, every Aerie node on the board): within every limit; the nearest is the side panels' paint, at
  79 % of it, which the Aerie does not touch. Tick p99 0.32 ms, frame build 0.50, paint at 2x 5.9 (p99 13.8), held
  frames at 2x 4.0 (p99 9.1).
- **Art sheets** rendered again: the Aerie's column, picks, tier tiles and tails changed, nothing else; every look check
  passes under every level's light.
- **Live:** the buy tile and the Info pane show the tower's flat mark and agree with the board; the Alarm's pictogram is
  still a bell (`TODO.md`). A sale gives its credits back; the body sinking into its footing passed between shots.
- **Weakest:** at 1x a perched bird is still a few pixels; the Moonstone's gauge is wider than its cell.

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

By the requester on 2026-12-21, from the wrap-up's review:

- **E18** Seven of its twelve findings taken: one framed window alike on all five looks, lit crisp with a small glow; a
  blue moonstone over a darker footing; the dark towers' horns crown their gem rather than splay like arms; a sitting
  bird gets a dark edge, a tail and a pose of its own beside its pair, crows darker than their horns; the ice front
  breaks outward from a band of ice; the eagles fly high, hold their enemy at the shoulders and come home onto their
  perches; the wake's rim and rime have body in two tones. Left in `TODO.md`: the ruby red that carries four things, the
  plain spire that reads as a rocket, and a gauge wider than its cell.

By the requester on 2026-12-22, on the Ice Shockwave alone:

- **E19** It is a nova in the way of World of Warcraft's fire and frost novas, a wave that swallows everything it passes,
  in the ruby, the Shade's green and dark, and the Bloodstone's blood red. The crystals may go for it, and went. In place of
  E16's front of crystals. A ring whose round ends rolls on off the board, spent, instead of vanishing.

## Lore

Moonstone's line changed in `docs/CONTENT.md`: it promised more birds than ever, and has the fewest. Ruby's, Shade's and
Bloodstone's fit. With the body, the three lines that named a nest now name the spire of ice (requester, 2026-12-21).
