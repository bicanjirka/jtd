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
| IV | Alarm | free | A bell beside the tower and lit lane ends while it sounds (`AlarmArt:34-54`); the lane ends always the plain Aerie's blue | tier | **add** the bell to the body, still until it rings, E4; redraw both in one colour | body, abilities |
| IV | Moonstone | pick | A white tower with a blue cap and a needle (`AerieWorks:345`); its missile | apart | redraw; the missile shipped | body |
| IV | Bloodstone | pick | The Shade's tower out of the Ruby's geode, a red heart between the horns (`AerieWorks:385`) | apart | redraw | body |
| IV | Eagles | ability | Two gold eagles fly and carry (`AerieEffectFrameBuilder:114`); whether they are ready, nowhere | acts | **add** the pip, A2: done; redraw | abilities |
| IV | Ice Shockwave | ability | One thin ring over the board (`AerieEffectFrameBuilder:123`); whether it is ready, nowhere | acts | **add** the pip, A2: done; redraw as a front of ice | cues, abilities |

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

## Decided

By the requester on 2026-12-20. A1 to A3 are every tower's, in the feature doc's "Decisions made".

- **E1** No nest: the missiles are in the gauge only and leave from the tip of the spire, which a waiting Release lights. Turned
  down: the bowl on top of the spire, or empty at its foot.
- **E2** Between waves birds circle the tower. In a fight they sit on it, still, and take wing only for a Release, the Alarm or
  the spell. Their number is the cues' draft's. Turned down: no birds; a flock that always circles.
- **E3** The notches round the socket go; the tip calls on all five looks.
- **E4** Tiers: a longer spire, crystals at the foot, a sharper tip, the bell. In place of today's shards and buttresses.
- **E5** No flash at a launch.

## Lore

Moonstone's line changed in `docs/CONTENT.md`: it promised more birds than ever, and has the fewest. Ruby's, Shade's and
Bloodstone's fit. ❔ The base line, "Nest whose birds catch whoever would escape", and the two that name the nest, now that
none is drawn: the body's session proposes new ones, or keeps them for the birds' sake.
