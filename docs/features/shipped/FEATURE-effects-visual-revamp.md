# Feature Request: Effects in the painted hand

Status: **ready for implementation**: every look and regression approved (2026-12-01, five reviews), then raised to
8/10 by a final art review ("Decisions made"). The owner reopened what that review left open (2026-12-01); the
redrawn looks were decided in the same review, and the owner approved the review of the Doom's bite (2026-12-02).
The paint shares were moved onto the 2x paint and the zones simplified after a live measurement (2026-12-02,
section 5).

## Summary

The enemies are painted beings and the towers are about to become painted works (`FEATURE-tower-visual-revamp.md`).
Everything else the board shows still comes from earlier passes: shots as streaks and dots, blasts as discs and
rings, zones as icon-like discs (a snowflake, a trefoil, little flame glyphs), statuses as tints and a row of dots,
enemy casts as rings. This request repaints all of it in the same minimalist, painted hand, so the board reads as one
place, and gives every status and every enemy ability a visible sign, so the player sees what is happening and why. It
also raises the performance budgets this needs, from the game's own timing.

The pictures of that day are in git: `docs/art/shots.png` and `docs/art/grounds.png` at `8567df4b2`.

## Current state (what exists today)

**Who draws what.** Every visual is a record in a sealed family in `td.ui.render`, built on the `game-loop` thread by a
`*FrameBuilder` and painted on the EDT (`docs/ARCHITECTURE.md` section 5):

| Family | Records | Painted by |
|---|---|---|
| Shots in flight | `BulletDraw`, `TracerDraw`, `CannonballDraw` (stones and every shell kind, with its `ShellTrail`), `MissileDraw`, `SmokeDraw`, `SpellOrbDraw`, `CurseDraw`, `BeamDraw` (arcs, reveal ray, spotlight), `LaserDraw`, `ThunderboltDraw` | `SniperShotArt`, `ProjectilePainter`, `ShellTrailArt`, `MissileArt`, `SpellArt` |
| Impacts | `BlastDraw` and `BlastGroundDraw` (eight `BlastLook`s), the Nuke's mushroom and the board's whiteout, `SplashDraw`, `RingDraw`, `SpellBlastDraw`, `ShockDraw`, `ExecutionDraw`, `CritSparkDraw`, `MissMarkDraw` | `BlastArt`, `NukeBlastArt`, `SpellArt`, `SniperShotArt`, `TowerStrokePainter` |
| Fire | `FlameDraw` (every stream of a frame in one pass, with the enemies caught in it), flames on burning ground | `FlameArt`, `GroundArt` |
| Ground zones | Field patches (13 `ZoneLook`s, from the Mortar's payloads to the enemies' healing and haste grounds and the Obelisk's fields), `ZoneDetailDraw`, `ZoneGroundPieceDraw`, `ShadowDraw`, `WardOutlineDraw`, `IceWakeDraw`, `LightEdgeDraw`, `LitEnemyDraw` | `ZonePainter`, `KeptPatches`, `GroundArt`, `TowerMomentArt`, `BeaconLightArt` |
| Enemy statuses | `EnemyTintDraw`, `EnemyEmissionDraw`, `EnemyIceDraw`, `EnemyRingDraw`, `EnemyEggDraw`, `HexAuraDraw`, `DoomHeadDraw`, `TollMarkDraw`, `SilenceMarkDraw`, `EnemyDotsDraw` (one dot for each group of effects with no picture) | `EnemyEffects`, `EnemyMarkPainter`, `HexArt`, `BeingSprites` (the cloak) |
| Enemy abilities | `CastReleaseDraw` (one ring shape for each of seven `CastFamily`s), `EffectPulseDraw`, `EnemyBurstDraw`, the cast bar; the being's own wind-up pose (enemy revamp) | `EnemyMomentFrameBuilder`, `EnemyPulsePainter`, the beings |
| Signals | `EnemyBarsDraw`, `RankBadgeDraw`, `AffixPipsDraw`, `UpgradeArrowDraw`, `TowerStatusDraw`, `RefundMarkDraw`, `TowerGroundDraw` (shadow, range), the selection, path marks | `EnemyMarkPainter`, `RankBadgeArt`, `GroundMarkPainter` |

**Statuses on an enemy today** (36 `EffectKind`s; `EnemyFrameBuilder.dotFor` decides the dots):

| How it shows | Statuses |
|---|---|
| A picture of its own | Chill (a cold tint, flakes), Burn and Soulfire (flames), Freeze (a block of ice in the missile's kind, shards as it thaws), Shield (an egg round the body, a pop as it breaks), Invisible (the body ghosts), Heal (plus signs, from any regeneration), Poison (a green tint, bubbles), Bleeding (drops, while it walks), Dazed (stars, the body sways), Exposed (a still glint), Silenced (a struck speech mark), Toll (a ring of five segments), Doom, Blight and Backlash (auras, while a Hexer holds them) |
| One shared dot for a group | Debuff: Vulnerable, Sundered, Cracked, Singed, Tarred, Unraveled, Irradiated, Withered. Spotted: Priority. Boon: Sprinting, Hastened, Spellproof, Unyielding, Resolve |
| Nothing | Scorched, Sickened, Revealed, Anchored, Dragged, Dead Zone; a hex no Hexer holds |

Toll holds up to ten stacks and its ring shows five. The marker colours (`MarkerLook`) tone the info panel's text and
icons; most are not used on the board at all.

**Enemy abilities today** (50 `AbilityTerm`s):

- **A release ring** marks every ability that fires on a live caster: one of seven shapes, one for each cast family
  (Heal a ring and pluses, Ward a double ring, Boon a ring and spokes, Summon a ring drawn inward, Shove three arcs,
  Rewind a ring of turning ticks, Hex a jagged ring). Fifty abilities share the seven.
- **A cast bar** under the caster while an ability with a cast time winds up.
- **A wind-up pose** on 23 of the beings (the Mender's lantern, the Keeper's sand, the Eclipse's moon...); the Walker,
  Knight, Courier, Skirmisher, Golem, Mite, Warden and the rest ignore it, so the Knight's Brace or the Warden's Aegis
  shows only the ring.
- **Nothing at the caster** (read from the code, not seen in play): abilities that fire on death (Last Rites, Brood,
  Split, Lay Egg, Last Ward, Blinding Burst, Vengeance) and those that replace their caster (Hatch, Pupate, Reforge).
  What they leave shows: a spawn's pulse, a shield's egg, a patch.
- **Gust** shoves its allies along the path and nothing shows on them.
- **Support auras** (Shield Wall, Aegis, Ward, Mend, Shroud, Spell Ward, Command) show a ring only while the caster is
  selected; a jamming aura's ring always shows.
- **What a boon gives** (Sprint, Haste, Spellproof, Resolve) shows as the shared boon dot.

**Ground zones today.** The payload grounds (burning, tar, frost) are painted live with icon-like pieces: flame
glyphs, fern strokes and shards, bubbles; fallout is three turning pie blades, a trefoil. Healing ground, haste
ground, the blinding field and three of the Obelisk's four fields are a patch and nothing else. A ward mine is a
casing with a blinking red light; the Gravity field a gradient well.

**Signals today.** The range ring is a hard-coded pink; the selected cell a grey rectangle; the miss a line of text;
the crit a fixed 12-pixel star.

**Kept or live.** Kept pictures already carry the path marks, a tower's shadow, the upgrade arrow, a shell's body,
every puff and every flame piece (`Stamps`), every soft glow (`Glows`), the zone patches that are not payload grounds
(`KeptPatches`), and the deaths, the cloak and the hex auras (`BeingSprites`). Everything else is filled anew every
frame: every effect on an enemy, the bars, badges, dots and rings, every cast, the payload grounds, every shot and
trail, the blasts but for their puffs, the flame streams and the enemies in them, the Beacon's light.

**What earlier features already settled.** The board's ground, its light per level, the saturation band, gradients
for fields and hairlines on the ground (`docs/UI.md` section 8, from the board look revamp); the enemies' bodies,
gait, wind-up poses and deaths by material (the enemy revamp); the hex auras and the Doom's head (hex auras, shipped
2026-12-01). The tower revamp repaints the towers' own puffs, dust and flashes and leaves "tracers, bolts, shells,
blasts and the flame" to later: this request is that later.

**The art sheets** of today's look are `docs/art/shots.png`, `marks.png`, `grounds.png` and `theme.png`.

## What this feature adds

### 1. One hand for everything that happens

What the enemy and tower revamps did for what stands, this does for what happens: every shot, impact, flame, zone,
sign and cast is painted in the same hand. Their rules carry over:

- **Few masses, flat tones, a halo for light.** A flash is a lamp-toned shape with a soft halo, a puff a few flat
  planes, a flame a few overlapping tongues. No outlines, no texture, no icon glyphs, no sprays of dozens of dots.
- **Lit like the board.** What stands (a flame on burning ground, a shard on frost ground, a mushroom cloud) is lit
  from the top left in the level's light and shadow colours; what lies on the ground (a scorch, a field, a ring) stays flat and
  takes a gradient (`docs/UI.md` section 8, rule 9).
- **Moments loud, states calm.** What happens once (a shot, a blast, a cast, a crit) may go to full chroma and ends
  quickly; what lasts (a status, a zone, a flame on the ground) stays in the saturation band and moves slowly.
- **Calm motion.** One motion vocabulary (`Easing`, `MomentLength`); nothing jitters, flickers fast or strobes.
- **Readable at 1x.** Every sign reads at 1x as one shape and one colour; 2.5x only adds what a closer look rewards.

### 2. Every family, repainted

| Family | Today | What it becomes |
|---|---|---|
| Shots in flight | Streaks and discs: a tracer line, round cannonballs with streaked trails, rows of smoke dots behind missiles, glowing orbs, a curse's rune as its head, arcs as thin zigzag lines | Small painted things: a bullet a short lit sliver with a soft wake (each round its own: crit, fourth shot, hollow point, silver); a stone a stone (flint, spiked, hard by node), a plain or hard one with a light top plane so it reads on a grey floor (final art review); each shell kind a shell with its colour band and a trail of a few painted puffs in its colour; the Aerie's missiles small faceted crystals like its spire, Shade's pale wisps, a trail of a few puffs; a spell orb a lamp-toned ball with a short tail; a curse its hex's colour in flight; sparks and souls flying home a lamp bead with a short tail; lightning between enemies flat ribbons of a few straight segments with a halo; the laser a hairline over a faint halo; the Thunderstrike bolt one broad painted stroke from a small storm; shrapnel, shatter and ricochet fragments slivers of their material |
| Impacts and explosions | Discs, rings and splats; a mushroom of gradients; a board whiteout | A flash shape, a few painted puffs and thrown chunks, then a flat scorch; each kind its own: napalm splashes fire, cryo bursts into shards, tar splats, shrapnel throws slivers, concussion rings out in one low ring of dust (final art review); the bare stone cracks into a few chunks that bounce out, a dust puff and a hairline ring for its reach; the storm's blast a white flash shape with a few short forks, the hex's a soft bloom in its colour with its mark shown once; the shock keeps its cartoon skeleton, painted; the execution a blade's crescent, then the body breaks as its material dies; the Nuke a mushroom of fire drawn as the Scorcher's flame is (flat layers from deep red to a white-hot core, no shaded
smoke): a fireball rising on a stem of flame into a cap bright on top and red beneath, a pale collar round the stem, a
mound of fire rolling out at its foot almost to the blast's edge, so what is drawn is nearly the ground it hits,
cooling from the inside to a dull ember, the mound on the ground fading well before the cap (final art review); the cap about two cells across; its flash softened (section 6) |
| Fire | The Scorcher's stream as layered tongues, the enemies in it as silhouettes; little flame glyphs on burning ground | A stream of a few long tongues round a middle and a core whose bands follow its nodes as today (the Core grows both and heats the core white, Blue Flame turns the middle white and the core blue); every stream of one fire merged into one flame, as today. An enemy in it **burns as today**: darkened, ringed by a rim as hot as the fire (orange, yellow, white, then blue in the hottest), flame licking round both flanks, heat pooling on the side the fire comes from, embers, and the burn's own flames standing on it, which stay after it leaves the fire. The same burning on an enemy a Napalm blast catches (the rim flashes) and on one standing in burning ground. Flames on the ground stand and are lit like the board; burning ground's own field is a dark ember brown in the saturation band, its standing flames carrying the hot colour (final art review); overlapping grounds stay one patch with one edge, as today |
| Ground zones | Gradient fields with a thin edge; on the payload grounds, icon-like pictures (a snowflake, a trefoil, flame glyphs, bubbles) | Fields keep their rule; what stands on each is painted: flames on burning ground, slow bubbles on tar, ice on frost ground, motes rising over fallout, the flare's light, light rising off healing ground, streaks of wind over haste ground, a rune stone for a ward mine, a few large magenta-white glints over a quiet blinding field in the enemies' disruption colour (R34). Frost ground lies a value step under the ice, a Cryo blast's lasting disc a step under that (final art review). The Obelisk's fields, the Sundial's shadow, the Ward's ring, the Ice Wake and the Beacon's light in the same hand |
| Enemy statuses | Tints, emissions, ice blocks, rings, auras; the rest one dot each | Every status shows as itself (section 3) |
| Enemy abilities | A ring for each cast family; a wind-up pose; some show nothing | Every ability shows when it fires (section 4) |
| Tower moments the tower revamp keeps | The Sniper's casing, the carried shell, the frenzy embers, the muzzle's smoke, the Aerie's birds (a tenth of the paint, filled live) | A brass casing tumbling, the carried shell in the new loader's arm, a few ember flecks, painted puffs; the birds painted, larger and fewer, always there, kept a picture per wing pose, which also cuts their cost. The nest is the tower revamp's (its eggs) |
| Signals | Bars, rank badge, affix pips, the Toll ring, the silence mark, a "miss", a crit star, the upgrade arrow, corner marks, the selection, the range (a hard-coded pink), the placement hover, the path marks | **Every signal repainted** in the same hand: bars, badge, pips, marks, the selection, the range and the hover as painted things that still read at 1x; a jammed tower glows in the enemies' disruption colour round its outline, as a hex shows on an enemy, its lamp guttering (R14, reopened by the owner, 2026-12-01); the rank badge a small rounded token standing upright over the head (a chevron, two, a star, a crown), its heights drawn against the board's lift so it keeps its true shape; the crit and the miss become painted moments |

### 3. Every status shows as itself

A player deciding where to put a tower needs to see what an enemy already carries. Each status gets a sign of its own,
painted on or round the body:

- **A status that changes what the enemy is** (frozen, shielded, invisible, dazed) changes how the body looks: ice,
  a bubble, a fade, a sway.
- **The ice is seen from above.** A frozen enemy sits in a hexagon of ice drawn flat in screen space, never through
  the board's angle: six facets round a flat top, each toned by how it faces one fixed light from the top left, the
  body seen through it, in its kind's colour (Frost, Ruby, Shade). It thaws by breaking along those facets: the top
  melts, the facets spring off, fall to its feet and melt there.
- **A status that hurts over time** (burn, soulfire, poison, bleeding, irradiated) sends something off the body in
  its colour, as today's emissions do, few and large enough to find at 1x: a hazard-green mote or two in a soft halo
  for irradiated, a drop or two for bleeding (final art review).
- **A slow or a hold** (chilled, tarred, anchored, dragged) shows in how it walks or what clings to it: frost, one dark
  glossy pool of tar at its feet with a light caught on it (final art review), a heavy ball and chain, tendrils of the field holding it back.
- **A weakness or a mark** (vulnerable, sundered, cracked, singed, unraveled, withered, exposed, priority, revealed,
  scorched, sickened, dead zone, toll) takes a small sign of its own on the body or the ground under it, one shape
  each, so two read apart at 1x.
- **A boon** (sprinting, hastened, spellproof, unyielding, resolve, healing) shows on the body in the boon's colour,
  so a player sees which enemy an aura or a cast has made harder. It is a thin crisp rim of light on the outline, the
  body's lit top edge, an open crest, never a soft glow outside it, since **a soft glow round the outline is a hex's
  aura alone; a boon is a crisp rim on it** (reopened by the owner, 2026-12-01). The layers are the hex auras': washes
  stay inside the body, rims sit on the outline, the hex's aura outside everything. A boon's rim is pale and crisp, a
  hex's glow saturated and soft, so the two part by value at 1x.
- **No status is left as a shared dot or as nothing.**

**Layers round an enemy.** The revamp keeps the shipped hex auras' rule, "Stacking stays legible"
(`shipped/FEATURE-hex-auras.md`), and gives every border its layer: inside the body, the washes (chill, poison, the
ice kinds' tints); on the outline, the boon rim, the chill's pale rim, the fire's heat rim and the shock's arcs;
enclosing the body, the shield's egg and the block of ice; outside everything, the hex's aura alone, as shipped.
Drawn beside a hex (`statuses.png`, "A hex beside every other border"), three borders were changed so the aura keeps
its look and each stays apparent (reopened by the owner, 2026-12-01): the boon rim sits on the outline's inner edge,
where the aura's glow never covers it; the chill loses the cold breath it had round the body, a soft glow outside the
outline that is the aura's alone; and the ice is drawn over the aura, so its facets stay crisp and the aura glows
through and round it. A hidden enemy shows no aura, as shipped. The Doom's head is drawn above everything round its
enemy, the ice included, as shipped (`statuses.png`, "A Doom's bite beside the revamp"); for the bite's few frames
the shield's egg fades toward it, so no lip of the egg shows under the shut jaw (the final art review of
the Doom's bite; approved 2026-12-02).

**Many signs on one enemy.** The worst case is an elite with a shield, two hexes, Toll, Sunder and a burn, on a lane of
up to 101 enemies. Clarity comes from a fixed place for each kind of sign, a cap on each place, and focus:

| Place | What goes there | How many |
|---|---|---|
| The body itself | What the enemy *is*: ice in its kind (Frost, Ruby, Shade), a shield's bubble, the ghost, the sway | Every one: each tells something else (R20). The ghost follows whether towers can see it, so a burn or a reveal makes it solid |
| Rising off it | What hurts or heals over time: burn, soulfire, poison, irradiated, heal's plus signs, and bleeding's drops while it walks | Every one, each as strong as it is: flames by the fuel left, bubbles likewise, plus signs by how fast it heals (R21, R22, R24) |
| A belt at its feet | Weaknesses and marks: Sunder, Crack, Toll, Expose, Vulnerable, Priority... | Three symbols in a fixed order, then a small pile of beads |
| A rim of light | Boons: sprinting, hastened, spellproof, unyielding, resolve | One crisp rim in the strongest boon's colour on the outline's inner edge, about 2 px at 1x, the boon's hue at full brightness lifted toward white so it is the brightest stroke on the enemy, from the lit top over the brow, open; no glow outside the outline, which is the hex's aura's layer. Sprinting and Hastened keep their motion streaks and wear the rim too. Unyielding amber, apart from the shield's cream; Resolve a neutral steel-white, apart from Unyielding (final art review); Spellproof a clear lilac, apart from Resolve by hue and from Doom's saturated violet by value and by being crisp, never a glow (reopened by the owner, 2026-12-01), lifted toward white so it is the palest stroke inside a Doom's aura (the final art review of the Doom's bite; approved 2026-12-02) |
| Over the head | The rank badge, the affix pips, and Silenced's struck speech bubble, as today (R23) | |
| Round the outline | The hexes, as they shipped: a soft glow just outside the outline in each hex's colour, wider and more solid the stronger the hex, over the fire's flames | Every hex: an equal sector each, Backlash flaring as it strikes (`FEATURE-hex-auras.md`) |

- **Focus follows the selection.** A selected tower's own statuses come forward on every enemy (the caps never hide
  them) and the belt's other signs dim; what the enemy is (ice, shield, fire, the ghost) never dims (R26). A selected
  enemy shows every sign uncapped, and the Info pane lists them with their stacks.
- **The belt's signs are symbols** for the player, not things on the board: drawn flat facing the viewer, in one fixed
  light, with a crisp dark edge, the same on every level. Each is one bold silhouette with no inner detail finer than
  its edge, so it is told by outline and hue at its smallest: 10 px tall at 1x, a fifth of a cell from about 2x. So are the rank badge, the pips, Silenced's bubble, the plus
  signs and the bars.
- **Quiet unless new.** Lasting signs stay small and in the saturation band; only the moment a status lands pops,
  briefly and brightly, so news is seen and what is old stays calm. A sign about to run out fades.
- **Zoom.** At 1x on a crowded lane the belt is coloured beads; the full signs show from 1.5x and on the selected
  enemy.

**Stacks** show twice: on the board as **one sign drawn stronger** as the status stacks, never as several copies of
it, and exactly in the Info pane, which already shows "Stacks n / max" for the selected enemy. One rule for every
stacked status, so its silhouette never changes: the sign fills up from below, bright in its colour, over a
near-black trace of it, a quarter for each of four steps (light, some, heavy, at the cap), so all four read apart at
2.5x and light, heavy and the cap at 1.5x (final art review), and at the rule's cap, where most decisions
sit (Toll at its cap feeds the Knell, Expose at three), it is full, edged white and glows. The intensity gives a read at
a glance on every enemy with no text on the board; the exact count stays where a player looks closely. A sign stands upright with its true shape, its heights drawn against
the board's lift.

### 4. Every ability shows when it fires

Each enemy ability that does something shows the moment it takes effect: the caster's wind-up, then the release in
its cast family's colour and a shape that says what it did. On top of today's:

- **Every release keeps its family's ring shape** from today (Heal a ring and pluses, Ward a double ring, Boon a ring
  and spokes, Summon a ring drawn inward, Shove three arcs, Rewind a ring of turning ticks, Hex a jagged ring),
  repainted as a hairline over a faint halo, on every cast, a cast on the caster itself too. The shape tells the
  family without its colour; the bloom and what the cast did come on top. The ring lives only in the release's beat:
  it grows to the ability's reach early in it and is gone by its end, so no ring lingers over what the cast did
  (final art review).
- **A cast takes the colour of the effect it gives** (R67, reopened by the owner, 2026-12-01), the game's own rule: Heal
  a warm leaf green toward yellow-green, apart from Sprint's mint (its plus signs and healing ground too); Ward the shield's cream; a Boon its own boon's colour (Sprint mint, Hasten its teal, Spell Ward Spellproof's
  lavender-white), Hide the ghost's pale grey; Summon violet; Shove the wind's white-teal, as the Gale; Rewind a
  clear blue glass, as the Timekeeper's, apart from Hide's neutral grey, deeper and more violet than the player's Frost
  and Ice Wake; Hex the disruption magenta.
- **Every caster winds up**, not only the 23 beings that have a pose today: a gathering on the caster under a cell
  wide, so a lane of casters stays calm; the release keeps its size (final art review).
- **An ability that fires on death or replaces its caster** shows its release where the caster was.
- **What an ability does shows on whoever it reaches**: the shoved allies of a Gust, the hastened, the warded, the
  resolved (section 3).
- **Fifty abilities are not seven rings**: within a family the release still says which ability it was where the
  player decides on it (a shield on self or on allies, a heal or a rewind, a summon or a split).
- **A support aura breathes**, as the Beacon's light edge does: every few seconds it swells from its caster to its
  reach, briefly lighting the lit top of the allies it covers in its colour (a crisp rim on the outline, as a boon's), then fades;
  its swell peaks well under a release ring's strength, so a lane of auras stays quiet (final art review). Each caster keeps its own
  phase, so a lane never pulses in step; it also breathes when it first covers an ally, and shows steadily while its
  caster is selected or hovered. Between breaths the covered allies keep their boon rim (section 3).

### 5. The budgets it needs

**The game's clock.** The simulation ticks 20 times a second at normal speed, 66.7 at fast and 333 at super-fast
(`TickRate`, `TickSpeed`). The `game-loop` thread builds a frame at a flat 60 fps (`GameLoop`: a frame every 16.7 ms)
whatever the speed. The EDT paints the last frame built and skips a repaint while one is still running, so painting
that runs long drops frames and never slows the game. The two threads run side by side: each frame's 16.7 ms is spent
once on each.

**The budgets before this request** (`PerformanceHarness`, p99, on the built-in level with the most buildable cells, every one a
tower): tick 1 ms, frame build 1 ms, 512 KB allocated per frame build, paint 10 ms headless at 1x.

**Measured on 2026-12-01** (at `e34bf604`, a 20-thread machine):

| Loadout | Tick | Build | Alloc | Paint (1x) |
|---|---|---|---|---|
| Every tower (186 towers, 101 enemies at peak) | 0.77 ms | 0.57 ms | 458 KB | 8.9 ms (passes 8.4 to 11.7) |
| Ground zones (106 zones at peak) | 0.29 ms | 0.61 ms | 367 KB | **10.9 ms, over** |
| Hexes (61 hexed at peak) | 0.45 ms | 0.33 ms | 368 KB | 8.5 ms |

Where the paint goes (a `--jfr` profile of the full board, measured for the tower revamp the same day): the flame 33% (the silhouettes of enemies in
the cone alone 30%), enemy overlays 15%, the towers' kept pictures with their idle lights 15% (the lights alone 10%),
the Aerie's birds 9.5%, rings 7%.

**What each thread has room for.**

- *The game-loop thread* runs, at super-fast, 5.6 ticks and one build in each 16.7 ms frame. At the tick budget that
  is 5.6 ms of ticks; a 1 ms build brings it to 6.6 ms, 40% of the frame. Measured, it is 4.9 ms. A 2 ms build keeps
  the thread under half busy at super-fast; 3 ms still leaves 8 ms idle.
- *The EDT* paints and runs Swing in the same 16.7 ms: the side panel's live stats, the header's pulse, the wave
  panel, the info sheet, hover and tooltips. The harness paints headless at 1x, but the live board is zoomed to fit
  its window (from 0.5x up), and what is filled live costs the square of the zoom. On 2026-11-03 the live game painted
  at a quarter of 60 fps while the tick and build budgets read green, which is why paint is gated at all.
- *Allocation* at 60 frames a second: 512 KB a frame is 30 MB a second of short-lived garbage, which G1 (Java 25's
  default) collects young. The full board already uses 89% of it.
- *Kept pictures* cost memory, not frame time: towers and beings may each keep 12 million pixels (48 MB), `Stamps`
  4096 pictures, `Glows` 256.

**The budgets, approved 2026-12-01:**

| Budget | Before | Approved | Why |
|---|---|---|---|
| Tick | 1 ms | 1 ms | It decides the game, and at super-fast a tick comes every 3 ms; no visual needs it |
| Frame build | 1 ms | **2 ms** | Effects are records built every frame, and this adds many (a sign for each status, puffs, pieces standing on zones). 2 ms keeps the game-loop thread under half busy at super-fast |
| Allocation per build | 512 KB | **1 MB** | 60 MB a second, still young garbage; the full board is at 89% before a single new effect |
| Paint, headless | 10 ms at 1x | **12 ms at 1x, and the same frames at 2x within 16 ms** | 12 ms leaves 4.7 ms of a 60 fps frame to Swing at 1x. The 2x gate measures what the player sees on a large window, which the 1x figure hides; 16 ms is one 60 fps frame |
| Paint by family | one total | **Each family within a share of the 2x paint** (below; revised 2026-12-02) | The flame alone is a third of the paint today; shares keep one family from eating another's room |

**Shares of the 2x paint** (16 ms in all; revised 2026-12-02 from shares of the 1x paint, which the 2x gate makes
too generous, see "Measured live" below): the ground and zone fields 2 ms; what stands on zones 1.5 ms; towers and their
life 4 ms; enemies and their signs 4 ms; shots, impacts and fire 3.5 ms; signals 1 ms (moved from what stands on zones
on 2026-12-02, decided by the orchestrator under the owner's delegation: signals are some 800 cheap placements a
frame, while what stands on zones measured 0.4 ms on the zones loadout). The 1x gate stays at 12 ms and
no longer binds.

The tick and build figures come from the game's own clock; the paint figures are judgement on top of the measures
above, and the live game at real zoom stays the tiebreaker (`run-jtd`, a live JFR).

**In the harness since 2026-12-01**, before any of the revamp's code: the tick, build and allocation budgets and both
paint gates. There, at 2x, the full board paints at 17.0 ms and the `zones` loadout at 26.6 ms, over the 16 ms the
revamp is to bring them under (`TODO.md`); at 1x every loadout is within 12 ms. The shares are not gated yet: they need
the paint timed by family, which the implementation adds.

**Measured live on 2026-12-02**, to see whether the headless 2x gate is too strict: the real window on a 1920 × 1080
screen at Windows' 100% scale, the harness's loadouts at super-fast with a wave sent as soon as one may go, the board's
own paint timed on the EDT for 15 to 20 s at a time, once the pictures a zoom needs were painted (the first seconds
after a resize paint them, and read higher):

| Loadout | Board zoom | Paint p50 | Paint p99 | Frames a second |
|---|---|---|---|---|
| Every tower | 1.05x | 5.5 ms | 11.2 ms | 60 |
| Every tower | 1.99x | 9.7 to 10.8 ms | 17.7 to 24.2 ms | 58.7 to 60 |
| Ground zones | 1.05x | 5.5 ms | 13.0 ms | 60 |
| Ground zones | 1.99x | 12.8 to 15.2 ms | 28.6 to 31.9 ms | 53.5 to 59.9 |

- **The gate is not too strict.** At the same zoom the live paint's p99 is 1.0 to 1.4 times the harness's (17.7 to
  24.2 ms against 17.0 on the full board, 28.6 to 31.9 against 26.6 to 27.6 in zones), as the waves on the board vary:
  the game-loop thread and Swing run beside it, and live waves overlap more (up to 156 zones at peak against 106). What
  the harness measures is the least a player sees.
- **No switch makes zoom cheap.** With Java's Direct3D pipeline off (`-Dsun.java2d.d3d=false`) every figure is the same
  within noise: the board's antialiased fills and translucent pictures are drawn by the CPU either way, and what is
  drawn costs the square of the zoom. Less live fill is the only cure.
- **2x is the usual case, not the worst.** A maximized window draws the board at 2.16x on a 1920 × 1080 screen and at
  about 3x on 2560 × 1440.
- **The 2x gate binds.** The 2x paint is 2.1 times the 1x on the full board and 2.6 times in zones (2.1 and 2.7 live),
  so 16 ms at 2x means about 7.6 ms at 1x on the full board and 6.1 ms in zones, far under the 12 ms 1x gate. The family
  shares are therefore set on the 2x paint.

**Where the zones loadout's 2x paint goes**, live (Flight Recorder profiles of 20 s of play at 1.99x, the board's
paint only, before the revamp; a range where two stretches of play differ):

| Share | What | Family |
|---|---|---|
| 12 to 21% | Blast rings, each a soft line | Shots, impacts and fire |
| 10 to 20% | Puffs | Shots, impacts and fire |
| 9 to 13% | Shell trails | Shots, impacts and fire |
| 15 to 17% | A zone's patch painted anew: a disc in its last share shrinks every tick, so its kept patch never lasts | Ground and zone fields |
| 6 to 7% | The pieces lying on burning ground, painted live | What stands on zones |
| 0 to 8% | The Flare's sparks, a glow each, and the glows on burning ground | What stands on zones |
| about 5% | Tower and being pictures painted on first sight: a tier opened, an enemy look new to the game, a new zoom | Towers; enemies |
| 3 to 4% | Enemies burning | Enemies |

The loadout needs about 42% off. The zone grounds and what stands on them are 22 to 32% of this paint, so the zones
simplified (below) cannot carry it alone: the Mortar's blasts, puffs and trails, 31 to 54%, are the larger part, and
the shots and impacts must fit their share by how they are drawn.

**The zones simplified for the 2x paint** (the owner, 2026-12-02: the zones' look may give way to the budget; R69 to
R74):

- **A zone running out keeps its ground to its end** (R74, over R69's steps): a zone works on its whole disc until it
  ends, so the ground drawn is the ground that pulses, and what stands on it dies down over its last share to say the
  end is near. A patch then changes only when a zone lands on it or one ends.
- **A payload ground's still layer is kept**: its field, edge, rime, sheen and the pieces that lie on it are painted
  once into a kept patch and placed. A kept picture composites translucent fills slightly differently from painting
  them in place, and that change is accepted.
- **What stands on a zone is few and kept**: flames, bubbles, motes, ice and the Flare's light are `Stamps` or
  `Glows`, capped per patch by its area, and overlapping patches don't add up their pieces. The Flare's light is a
  handful of glints a patch, not a glow per spark.

### 6. The Nuke's flash, softened

Today a Nuke covers the whole board in near-white at 88% for 0.3 s of game time, with a glow and a dark silhouette on
every enemy. It is softened because:

- **At speed it strobes.** 0.3 s of game time is 90 ms at fast speed and about one frame at super-fast; a Barrage with
  Fusion or several Mortars make that a run of one-frame full-screen white flashes, the pattern photosensitive
  guidelines warn against (WCAG: no more than three flashes a second).
- **It erases the board** at the moment the most is happening.
- **It breaks the board's own rule**: loud colour where something happened, and a Nuke happens in one place.
- **It costs most at the worst time**: a full-board fill and a silhouette for each of up to 101 enemies land on the
  frame of the mushroom.

What it becomes: **light, not paint.** A white-hot flash a few cells wide at the blast; the light falls off across the
board to a gentle brightening, at most about a quarter; whatever stands takes a rim lit toward the blast and a shadow
thrown away from it for the moment, in the Beacon's vocabulary of light. The silhouettes stay only near the blast,
where the light blinds. At most one board-wide brightening a second (Nukes inside that second share it), and it rises
and falls over several frames whatever the speed, never a jump.

### 7. The concept art

Twelve sheets in [`effects-visual-revamp-art/`](effects-visual-revamp-art/README.md), drawn by a lab on the game's own
being painter, beside the game's enemies and the tower revamp's towers:

| Sheet | Family | What to judge |
|---|---|---|
| `statuses.png` | Enemy statuses | Does each of the 36 read as itself at 3.5x, and is it still told apart at 1x |
| `signs.png` | Many signs on one enemy | The places, the caps, focus by selection, beads on a crowd at 1x, one sign growing stronger with its stacks |
| `shots.png` | Shots in flight | Rounds, stones, orbs, bolts, shells with their trails, missiles |
| `impacts.png` | Impacts | Sixteen blasts and hits in six frames each, the crit and the miss as moments |
| `fire.png` | Fire | The four streams with enemies burning in them; the bands by node (bare, Core, Blue Flame); two streams merging; the burn after the fire; a Napalm blast catching enemies; two burning grounds merged |
| `zones.png` | Ground zones | The payload grounds without glyphs, the enemies' grounds, the Obelisk's fields, the Beacon's light |
| `nuke.png` | The Nuke | The mushroom; today's whiteout against the softened light; the brightness curve at each speed |
| `abilities.png` | Enemy abilities | Wind-up, release with its family's ring shape, what it did, for the seven families and the death casts; an aura breathing |
| `signals.png` | Signals | Bars, the upright rank badges, affixes at 2x and 1x; selection, reach, placement, path marks, upgrade, refund; a jammed tower by how hard, beside a Backlash Hexer |
| `moments.png` | Tower moments kept | Casing, carried shell, embers, muzzle smoke |
| `birds.png` | The Aerie's birds | Today's birds against the third review's and the proposed; each flock in its wing poses; how many by tier, at 2x and 1x |
| `wave.png` | A busy late wave | Two boards at 1x with every family at once, and a 2x crop: is the board legible, and what floods first |

![Statuses](effects-visual-revamp-art/statuses.png)
![Signs](effects-visual-revamp-art/signs.png)
![Shots](effects-visual-revamp-art/shots.png)
![Impacts](effects-visual-revamp-art/impacts.png)
![Fire](effects-visual-revamp-art/fire.png)
![Zones](effects-visual-revamp-art/zones.png)
![Nuke](effects-visual-revamp-art/nuke.png)
![Abilities](effects-visual-revamp-art/abilities.png)
![Signals](effects-visual-revamp-art/signals.png)
![Moments](effects-visual-revamp-art/moments.png)
![Birds](effects-visual-revamp-art/birds.png)
![Wave](effects-visual-revamp-art/wave.png)

**What the sketches leave to implementation.** They are drawn at fixed frames by lab code; timing, easing and every
size at other zooms come from `MomentLength` and the board's scale. An enemy carrying a shield and every other sign at
once is muddled under the shield.
The Shove's dust and the Rewind's ghost are sketches of a motion, not its look frame by frame.

**Visual regressions.** What today's board shows that the proposal drops, shows less or changes in a way a player
relying on it would notice. The second review (2026-12-01) approved most; R5, R6 and R18 were sent back, and today's
look is kept for them.

| # | Family | Today | Proposed | Approval |
|---|---|---|---|---|
| R1 | Ground zones | Payload grounds carry icon-like pieces: flame glyphs, fern strokes and shards, bubbles | Painted things standing on the field: flames, rime and a few shards, a glossy pool with one slow bubble | approved |
| R2 | Ground zones | Fallout shows a turning trefoil of three pie blades | Hazard-coloured motes rising slowly off the field; no trefoil | approved |
| R3 | Ground zones | A ward mine is a casing with a blinking red light | A rune stone whose rune glows slowly; no blinking | approved |
| R4 | The Nuke | 88% white over the whole board for 0.3 s of game time, every enemy a dark silhouette | Light falling off from the blast, at most a quarter far off, eased over 0.6 s of wall time, one a second; silhouettes only near the blast | approved |
| R5 | Enemy abilities | Each of the seven cast families has its own ring shape (pluses, double ring, spokes, inward ring, arcs, ticks, jagged) | A bloom in the family's colour and a plain hairline ring, the ring only for an ability with a reach; the family is told by its colour and by what it does to whom, not by a shape | sent back: today's seven ring shapes kept, repainted (section 4) |
| R6 | Enemy abilities | A cast on itself (Brace, Recover, Bolt) shows a release ring | No ring: the wind-up, a bloom, then what it did on the caster (a rim, rising threads, a sheath, streaks) | sent back: a cast on itself keeps its family's ring |
| R7 | Enemy abilities | A jamming aura's ring shows all the time | It breathes now and then like every support aura; steady only while its caster is selected | approved |
| R8 | Enemy statuses | Eight debuffs, Priority and five boons share one dot each, always shown | Each its own sign; past a place's cap, and on a crowd at 1x (beads), some show only on the selected enemy and in the Info pane | approved |
| R9 | Enemy statuses | Toll's ring shows five of its ten stacks | One bell drawn stronger in four variants (still, lit, swinging, ringing at the cap); the exact count only in the Info pane | approved 2026-12-01 (one bell in four strengths) |
| R10 | Signals | The cast bar is a bar of its own under the caster | A thread in the cast's colour under the health bar, never under about 2 px at 1x (final art review), a bead at its end | approved |
| R11 | Signals | Bars on a dark box with a hard outline | A slim capsule on a soft shadow; less contrast on the brightest floors (to check on The Amber Hive) | approved |
| R12 | Signals | The range ring is one pink on every tower | A hairline in the tower's own colour over a faint halo; a dead zone a darker field | approved |
| R13 | Signals | The selected cell is a grey rectangle | The tower's footing softly lit; the cell's edges no longer drawn | approved |
| R14 | Signals | A jammed tower and a lit tower carry a filled marker in their corner | A jammed tower shows its jam as a hexed enemy shows its hex: a soft glow of the disruption colour (235, 90, 200), the HEX cast family's, hugging its outline, wider and more solid the harder it is jammed, and never wider than about 1.3 times its footing, so a long barrel does not drag it along; its lamp gutters (the tower revamp's rule 4), low and now and then flaring, which reads at 1x; at most one small pale spark. The Hex cast that jams it leaves the same glow (`abilities.png`). A lit tower shows its light through the tower revamp's own look; no corner markers | approved; reopened by the owner, 2026-12-01 (the sparks were hard to see and near Backlash's rose and the frenzy embers): redrawn as the glow and decided in the final art review (2026-12-01; `signals.png` "Jammed", beside a Backlash Hexer; `wave.png`, a jammed Sniper on Iron Crossing) |
| R15 | Signals | The miss is a line of text | A painted moment beside the body (`impacts.png`); the word is gone | approved |
| R16 | Signals | The crit is a star of a fixed 12 pixels | A painted burst at the body that scales with the zoom, so smaller at 1x than today | approved |
| R17 | Signals | Path marks are steady | Soft chevrons of the lane's colour that pulse gently along it; fainter at their low point | approved |
| R18 | Fire | An enemy in a stream is a dark silhouette ringed by a rim of its heat, flame licking round it, embers | The enemy darkened by a flat fill, no rim, no licks | sent back: today's burning kept, and Napalm now burns the same way (section 2) |
| R19 | Enemy statuses | A hidden enemy is a pale silhouette, no light or shadow, its whole edge drawn; it crossfades as the cloak comes or goes; its badges stay faint; a burn shows in full | The painted body faded to a third with a cool wash, no edge | sent back: today's ghost kept (`signs.png`, "Hidden") |

Found by an audit after the second review (2026-12-01): what the concepts dropped or weakened without listing it. The
recommendation for each is to keep what today tells.

| # | Family | Today | Proposed | Approval |
|---|---|---|---|---|
| R20 | Enemy statuses | The ghost, the shield egg, the ice and the daze all show at once; the ghost follows whether towers can see the enemy (a burn or a reveal makes it solid) | The body place shows one sign by priority, so a shielded or frozen hidden enemy looks solid and a shielded one loses its daze; the ghost follows the Invisible status | approved 2026-12-01 as proposed: fix as today (`statuses.png` "All at once"; `signs.png` "Hidden", last frame) |
| R21 | Enemy statuses | Burn, Soulfire, Poison and Bleeding all show | Two rising signs at most | approved 2026-12-01 as proposed: fix, every one shows (`statuses.png` "All at once") |
| R22 | Enemy statuses | Healing is plus signs of its own, more as the heal is faster, at full for a while after a Rewind | A boon of three fixed beads in the one boon place, near Sprinting's green | approved 2026-12-01 as proposed: fix, plus signs by heal rate (`statuses.png` "How strong") |
| R23 | Enemy statuses | Silenced (a struck speech bubble), Exposed and Toll are pictures of their own, always shown | Signs in the capped belt: Silenced is first to go to the pile; at 1x as beads Silenced matches Spellproof, nears Revealed and Unraveled, and Toll nears Priority | approved 2026-12-01 as proposed: fix Silenced, over the head as today; accept Toll and Expose in the belt (first in its order, and forward when their tower is selected); Priority red and Revealed white so the beads that decide stay apart |
| R24 | Enemy statuses | A chill's wash, pale rim and flakes grow with the slow; a fire's flames and poison's bubbles with the fuel left | A fixed wash, no rim, a fixed count | approved 2026-12-01 as proposed: fix (`statuses.png` "How strong") |
| R25 | Enemy statuses | Frost, Ruby and Shade ice each have their block, tint and thaw shards | One ice and one thaw for all three | approved 2026-12-01 as proposed: fix, each ice its own (`statuses.png` "All at once"; thaws on `impacts.png`) |
| R26 | Enemy statuses | Selecting a tower dims nothing on enemies | Every sign outside its focus dims, the shield, ice and fire too | approved 2026-12-01 as proposed: accept, narrowed: only the belt dims; what the enemy is never dims |
| R27 | Signals | The cast bar has a hollow or filled diamond (walks or stands while casting), flashes white on release, drains grey when broken | A thread and a bead | approved 2026-12-01 as proposed: fix (`signals.png` "Cast bar"); the diamond shows from 1.5x, too small at 1x to tell hollow from filled (final art review) |
| R28 | Enemy statuses | The shield egg's rim flares on each hit it absorbs | A steady bubble | approved 2026-12-01 as proposed: accept: the shield bar drops with every hit it absorbs, so the flare tells it twice; revised 2026-12-01: it flares on a large hit only (R66) |
| R29 | Enemy statuses | Bleeding drips only while the enemy walks, which is when it hurts | Drips always | approved 2026-12-01 as proposed: fix (no art: the drops stop while it stands) |
| R30 | Signals | A sliver of shield fills at least a little of its bar; a release ring grows to the ability's real reach; a hidden enemy's badges stay faint; a caster in daylight shows no aura at once | Not stated or not drawn: no floor, a fixed ring size, the faint badges and daylight unsaid | approved 2026-12-01 as proposed: fix all four: the shield floor (`signals.png` "Bars"), each ring to its reach (`abilities.png`), the faint badges (`signs.png` "Hidden"); a caster in daylight never breathes its aura |
| R31 | Impacts | A blast rings its full-damage core and, fainter, its edge; a spell blast runs a ring to its core, then one to its edge | One ring for the reach; Napalm, Tar and Cryo none, their fields short of the reach | approved 2026-12-01 as proposed: fix (`impacts.png`, rows marked R31): a bright core ring and a faint edge ring, the payload grounds out to the edge |
| R32 | Signals | The placement hover is green, amber where credits fall short, red where nothing builds; reach on every hovered cell; guide lines along row and column | Green or red; reach only where it builds; no guides | approved 2026-12-01 as proposed: fix (`signals.png` "Placing") |
| R33 | Ground zones | The Beacon's edge leans to each lit tower's mark colour toward it; a lit enemy carries a fringe of the marks; light eases in at the edge | A plain warm pool and rim | approved 2026-12-01 as proposed: fix (`zones.png` "Prism") |
| R34 | Ground zones | The Knight's Ward mine is blue, the Blinding field violet | The mine violet as the Obelisk Ward's silence, the Blinding field cream beside Flare and the Beacon: hostile and own grounds collide | approved 2026-12-01 as proposed: fix, today's blue and violet (`zones.png`); reopened by the owner, 2026-12-01 (the violet collided with the Obelisk's own fields): redrawn and decided in the final art review: the mine stays blue; the Blinding field takes the disruption colour of the HEX cast family it belongs to, three or four large magenta-white glints, which carry the sign, over a quiet magenta field in the saturation band, and a tower inside it has its lamp guttering as a jammed one does, so everything the enemies do against towers (jam, blind, the hex casts) shares one colour apart from the player's violets (`zones.png`; `wave.png`, a field over a Mortar on Iron Crossing) |
| R35 | Signals | Path marks: a dim dash trail tracing the whole course, bright chevrons travelling along it | Chevrons pulsing in place, no trail (R17 called today's marks steady) | approved 2026-12-01 as proposed: fix (`signals.png` "Path marks"); R17 reopened by it |
| R36 | Shots | A curse in flight is its hex's glyph in a turning rune ring | A kernel in the hex's colour: told by colour alone | approved 2026-12-01 as proposed: fix (`shots.png`, the Burst's curses, and "Curses without their colour") |
| R37 | Impacts | The shock's skeleton shows only on a crit or a Thunderstrike | Bones on every shock | approved 2026-12-01 as proposed: fix (`impacts.png`, a shock without bones, then one on a crit) |
| R38 | Ground zones | The Sundial's shadow shows while the stone casts it, fades as it runs out, reaches past the field with a lit leading line | An always-on turning wedge, clipped, only on Umbra, no line | approved 2026-12-01 as proposed: fix (`zones.png` "Sundial", and Umbra) |
| R39 | Shots | The reveal ray and the Spotlight beam show which enemy was uncovered and which the Beacon holds; a Normal shell trails its payload share thinly; a fast shell streaks | Not drawn on the sheets | approved 2026-12-01 as proposed: fix (`shots.png`: the payload shares, "Fast shell", "Reveal ray", "Spotlight") |
| R40 | Tower moments | The Aerie's flock (terns, embers, crows, eagles) shows its second missile; a halo when Release is ready | Terns only, no halo | approved 2026-12-01 as proposed: fix (the four flocks now on `birds.png`; the Release halo on the eggs is the tower revamp's) |
| R41 | Ground zones | One dashed outline round every overlapping silencing field; a zone shrinks over its last quarter as it runs out | A ring per stone; the shrink unsaid | approved 2026-12-01 as proposed: fix (`zones.png` "Two Wards, one rune line", "A zone running out") |

Choices made while redrawing the signals and the gaps (2026-12-01), each a change of look of its own, for approval.

| # | Family | Today | Proposed | Approval |
|---|---|---|---|---|
| R42 | Enemy statuses | Priority's mark is orange | Red, so its bead stays apart from Toll's orange | approved 2026-12-01 |
| R43 | Enemy statuses | Revealed is a dot of the light's colour; the concepts drew a violet mote | A near-white eye, apart from Unraveled's and Spellproof's violet | approved 2026-12-01 |
| R44 | Enemy statuses | Silenced is a struck speech mark over the head; the concepts moved it into the belt | Over the head as today, a struck bubble drawn as a symbol | approved 2026-12-01 |
| R45 | Enemy statuses | Healing is plus signs; the concepts made it a boon of three beads | Plus signs rising as today, drawn as symbols, more as it heals faster | approved 2026-12-01 |
| R46 | Signals | The belt's marks are small fixed pictures; the concepts drew lit tokens in an arc before the feet | Flat symbols with a crisp dark edge in one fixed light, in a straight row before the feet; each stacked status in four strengths | approved 2026-12-01 |
| R47 | Signals | The rank badge is a strip; the concepts drew lit upright tokens | Flat symbols: chevrons pointing up, two, a star, a crown with a red gem | approved 2026-12-01 |
| R48 | Signals | The upgrade arrow is green; the concepts made it gold | Green as today, a flat symbol bobbing over the tower; the refund coin stays gold | approved 2026-12-01 |
| R49 | Enemy statuses | A hidden enemy's badge row stays faint | Every sign on a hidden enemy faint, its fire in full (once it burns it is solid anyway) | approved 2026-12-01 |
| R50 | Enemy abilities | A release ring grows to the ability's real reach | Drawn so; the reaches on `abilities.png` are stand-ins, the game uses each ability's own; it grows and fades within the release's beat, gone before what the cast did (final art review) | approved 2026-12-01 |
| R51 | Shots | A curse in flight carries its hex's glyph | The glyphs drawn as the Doom's own demon head (its brow and two swept horns, jaw shut, two pale slit eyes, a dark mass rimmed in violet, its horn tips breaking out through the rune ring), a drop (Blight), a broken heart (Backlash) in a dark kernel, inside a turning ring of six runes; below 2x every curse drops its ring and its kernel and glyph grow into the room, and the Doom's horns splay out past the kernel, so at 1x the Doom curse is a wide dark V, apart from the drop and the heart's rounded lobes by shape as well as colour (its eyes and the glyphs' detail are not seen at 1x) | approved; reopened by the owner, 2026-12-01 (Doom's skull said one thing at the cast and the head another at the bite, and bones already mean "struck through" on the Stormcaller's crit): the curse that flies is the head that bites (`shots.png`, the three curses at 3.5x and 1x); the horns through the ring and the ring dropped below 2x approved 2026-12-02 |
| R52 | Impacts | Only the Normal and Flare shells ring their core and edge | Every blast with a core and an edge rings both, the Heavy and the payload shells too (proposed: accept, the same rule everywhere) | approved 2026-12-01 |
| R53 | Impacts | The Stormcaller's blast rings crackle; the Hexer's blast draws a pentagram line by line | Plain rings and a bloom (proposed: keep the crackle, which tells lightning without its colour; accept the bloom, as the hex's colour and its curse already say the Hexer) | approved 2026-12-01 |
| R54 | Ground zones | Haste ground is mint | The concepts turned it cyan, beside the Ice Wake's ring and Frost ground, the player's own (proposed: fix, back to today's mint) | approved 2026-12-01 |
| R55 | Ground zones | A lit enemy stands in a beam falling from the top left, a pool at its feet | The concepts' "Lit enemies" panel rims it on the side toward the Beacon (proposed: fix, today's beam and pool, as the Prism panel draws them) | approved 2026-12-01 |

Fourth review (2026-12-01): the ice and the belt's symbols redrawn at the owner's request.

| # | Family | Today | Proposed | Approval |
|---|---|---|---|---|
| R56 | Enemy statuses | A frozen enemy sits in a block of ice, lit like the board | A hexagon of ice seen from above, drawn flat in screen space in one fixed light (section 3), so it no longer takes the level's light | approved 2026-12-01 |
| R57 | Impacts | The ice thaws into shards that drop and melt | The hexagon breaks along its facets, which spring off, fall to the feet and melt there; flat, as the block was drawn | approved 2026-12-01 |
| R58 | Enemy statuses | Toll's ring shows five of its ten stacks; R9 approved one bell in four pictures (still, lit, swinging, ringing) | Every stacked sign keeps one silhouette and fills up from below a quarter a step, full, edged white and glowing at the cap; no sign swings, sheds or breaks apart as it stacks | approved 2026-12-01 |
| R59 | Signals | The belt's signs as drawn on the third review | One bold silhouette each: Sunder a shield with a corner broken off, Crack a square plate cracked across, Unravel a spool of thread (its thread wound fat and a loose end curling off it, so it never reads as a letter; final art review), Singe a flame, Scorch a ragged splash of char (near-black with an ember line inside its dark edge, apart from Singe's orange; final art review), Dead Zone a ring struck through in a lighter grey; the bell, glint, split disc, flag, drop, leaf and eye kept, simpler | approved 2026-12-01 |
| R60 | Signals | Belt signs 8 px tall up to about 2x | 10 px tall at 1x, a fifth of a cell from about 2x | approved 2026-12-01 |
| R61 | Enemy statuses | A shield is an egg round the body; the concepts made it a faint sheer bubble | The egg kept, drawn in screen space as a bubble looks from every side: clear in the middle and denser to its edge, a crisp bright rim never under a pixel and a half, a highlight on the top left, a glint running slowly round the rim; a frequent ability, so it reads at 1x on a crowd | approved 2026-12-01 |
| R62 | Enemy statuses | Anchored draws nothing; the concepts drew a thin chain to a small weight | A heavy iron ball on a short chain from a shackle at its foot, behind it on the ground | approved 2026-12-01 |
| R63 | Enemy statuses | Dragged draws nothing; the concepts drew a tether of light to the stone | Two tendrils of the field's colour rise from a glow on the ground behind it, arc over and clutch it; no line to the stone, which read as a shot | approved 2026-12-01 |

Fifth review (2026-12-01): the Aerie's birds (`birds.png`) and the shield's flare. The nest went to the tower revamp:
the owner chose crystal eggs in a ring round the tower's foot (`FEATURE-tower-visual-revamp.md`).

| # | Family | Today | Proposed | Approval |
|---|---|---|---|---|
| R64 | Tower moments | Birds seen from above, stroked wings and a slim body, turned along their heading; the third review drew lit diamond wings round a glowing bead, which read as glyphs | Seen from above and turned along their heading as today, painted: wings in two flat tones with darker trailing feathers, a body, a head and a tail of their kind (terns a forked tail and a black cap, embers glowing with a few sparks, crows slate with fingered tips, eagles broad with a fan tail and a white head), a soft shadow on the ground below; four wing poses, a raised or lowered wing shorter | approved 2026-12-01 |
| R65 | Tower moments | Birds come once a tower has been quiet a while and scatter, climbing, when it fights; 2, 3, 4 terns or embers by tier, 3, 4, 5 crows, 1 to 3 eagles | Always there: they come once when the tower is placed and circle on while it fights, wide and high, clear of the eggs at its foot. Each bird is larger than today's (about 1.7 times the span, so two flat tones read at 1x), so one fewer: 1, 2, 3 terns or embers, 2, 3, 4 crows, one eagle and two at Tier IV (proposed) | approved 2026-12-01 |
| R66 | Enemy statuses | The shield's rim flares on every hit it absorbs; R28 made it steady | It flares on a large hit only: one that takes a quarter or more of the shield's full amount (proposed); the breaking hit pops it as before | approved 2026-12-01 |

Reopened by the owner after the final art review (2026-12-01): the cast colours.

| # | Family | Today | Proposed | Approval |
|---|---|---|---|---|
| R67 | Enemy abilities | Heal and Rewind share one green; Boon and Shove share a mint beside it, so a Hide, a Boon, a Heal and a Gust read alike | Each cast in the colour of what it gives (section 4): Heal moves to a warm leaf green (its cast, ring, plus signs and healing ground), apart from Sprint's mint; a Boon its boon's own, Hide the ghost's grey, Shove the wind's white-teal, Rewind a clear blue glass, apart from Hide's grey and from Frost; the ring shapes stay (R5, R6) | decided in the final art review the owner reopened (2026-12-01; `abilities.png`, the families side by side at 1x beside the player's Frost ground, Ice Wake and Haste ground) |

Proposed by the final art review of the Doom's bite (2026-12-01): the shipped head (`shipped/FEATURE-hex-auras.md`)
drawn beside the revamp.

| # | Family | Today | Proposed | Approval |
|---|---|---|---|---|
| R68 | Enemy statuses | The Doom's head as shipped: one flat near-black fill inside an even violet stroke that reads as an outline, a regular saw of teeth, bigger the stronger the Doom, and at the bite a violet flash over it that turns it lilac | The same masses, dive, jaw timing and quick bite, painted as a being is: a near-black violet base, darker than any tower's purple, so its swept horns are the only such points among the purple shapes, one dusky-violet light plane on the brow, one deeper shade plane bottom-right on the jaw; each horn a mass a third of the brow wide at its root, tapering as it sweeps out and up as the shipped horns do, with a lit top-left plane (wide on the left horn) and a shade plane, so the horns draw the head's outline with no outline round it; with its jaws open the upper fangs hang over the enemy and the lower jaw, a solid mass with a lit upper rim and its fangs up, sits under its feet, so the enemy stands in its mouth; three uneven fangs above and three below; a soft uneven glow behind it, a breath from the jaw and the mouth, none round the brow or at the horn tips, its reach about a third shorter, a lethal Doom's at most a quarter further than a weak one's; brow to jaw never taller than about 1.6 times the body, the horns past it; a stronger Doom shows in brighter eyes and a bigger flash, not in its steady glow or its size; at the bite the shut head is the open head with its jaw closed, its horns and its brow's light plane kept, dark, its eyes flaring and a short violet burst behind it fading (`statuses.png`, "A Doom's bite beside the revamp", the shipped head in its last panel; `wave.png`) | approved 2026-12-02 (final art review of the Doom's bite) |

Taken by the owner for the 2x paint (2026-12-02, section 5): the zones may give way to the budget. Each is judged on a
`PreviewBoard` render as it is built.

| # | Family | Today | Proposed | Approval |
|---|---|---|---|---|
| R69 | Ground zones | A zone shrinks smoothly over its last quarter as it runs out (R41) | It shrinks in a few steps over the same time | approved 2026-12-02 |
| R70 | Ground zones | A payload ground's field, edge, rime and sheen are painted in place every frame | Kept as one patch and placed; its translucent fill composites slightly differently | approved 2026-12-02 |
| R71 | Ground zones | Every piece standing on a zone is drawn, overlapping patches each adding theirs; the Flare a glow for every spark | A cap of pieces per patch by its area, none added where patches overlap; the Flare's light a handful of glints a patch | approved 2026-12-02 |
| R72 | Ground zones | Burning ground glows and throws embers over its field | Burning ground is its field alone, no glow or embers over it: a draw over a field forces its patch back to a whole refill on every change (measured 0.4 ms at 2x on the zones loadout) | decided by the orchestrator under the owner's delegation, 2026-12-02 |
| R73 | Ground zones | Overlapping Flare pools and Gravity wells add up their light | A field's pools are part of its one union of discs: where pools overlap the nearest heart decides the depth (zones 2x p99 13.4 to 9.0 ms) | decided by the orchestrator under the owner's delegation, 2026-12-02 |
| R74 | Ground zones | A zone's ground shrinks in a few steps over its last quarter (R41, R69), while it still works on its whole disc | Its ground stays whole until it ends; what stands on it dies down over the last quarter (`zones.png` "A zone running out" still shows the shrink) | decided 2026-12-02 by the orchestrator at the owner's request |
| R75 | Fire | An enemy in the fire strides as it burns, darkened and rimmed (E§2, R18 kept) | The heat coat is the still pose laid over the walking body, so the dark rimmed body does not stride; licks in two flickers and 16 bearings (plan A1) | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R76 | Impacts | Scorches, fields, blast rings, the concussion's dust band and the shadow strike's ring grow smoothly | They grow in 8 steps, each a kept mark | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R77 | Enemy abilities | Release rings and aura breaths grow smoothly to their reach | They grow in 16 steps, each a kept ring | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R78 | The Nuke | The mushroom grows and cools smoothly; the light rises in 0.12 s | 13 kept growth pictures, finer early, not cross-faded; the light rises in 0.2 s, eased, so no frame at 60 fps steps it by more than a fifth | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R79 | The Nuke | Whatever stands takes a rim lit toward the blast (E§6) | Enemies only, the nearest 24 within 6 cells; towers throw their shadow but take no rim | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R80 | Impacts | The Heavy's blast flashes large and white (`impacts.png`) | Every blast's flash is at most 0.18 cell, so the large flash is smaller | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R81 | Impacts | A Thunderstrike lands as a white ground flash and a ring | A smaller storm, a modest glow and a small white glow, no ground ring, as `shots.png` draws it | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R82 | Fire | The Scorcher's stream a narrow jet (`fire.png`) | Its tongues fan to the game's cone, so the fire drawn is the fire that burns | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R83 | Ground zones | The Beacon edge's travelling highlight in three soft layers | The two narrower layers; the pool and its rim step by radius | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R84 | Enemy abilities | An aura breath is a faint field with a hairline (E§4) | The hairline only | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R85 | Ground zones | A field's band is a hard second ring inside its edge | The band eases in from the edge; a patch drawn under a transform is painted as plain shapes | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R86 | Enemy statuses | A breaking shield cracks into panes that fall and fade (`impacts.png`) | Today's pop, rim arcs flying out and a flash, as R66 keeps it | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R87 | Enemy abilities | An aura breathes when it first covers an ally (E§4) | Not drawn: the game keeps no moment an aura begins to cover an ally, and the board shows only what the game knows | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R88 | Enemy abilities | A support aura shows steadily while its caster is selected or hovered (E§4) | While it is selected only: the frame knows no enemy under the mouse, and the engine's channel to the board is not widened for a look | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R89 | Enemy statuses | The shield's egg and a daze's beads sit under a frozen enemy's ice | They draw over the ice, as `statuses.png` shows; a back enemy's egg may paint over a front enemy's body, the trade the ice made over a hex's aura | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R90 | Ground zones | The Sundial's shadow painted live: a crisp lit leading line, its fade in the layers' own steps | One kept picture turned to its heading: the lit line a touch softer, the fade smoother | decided 2026-12-02 by the orchestrator under the owner's delegation |
| R91 | Impacts | A shock's dark body, bones and rim fade each on its own; lightning and the storm's forks drawn from each blast's own seed | Body, bones and rim fade as one layer from one stamp; lightning fades as one; the forks come from four kept sets and reach out in the crackle's steps | decided 2026-12-02 by the orchestrator under the owner's delegation |

### Out of scope

- Tower bodies and enemy bodies: their own features.
- The ground, the path and the level's light: the board look revamp shipped them.
- The interface chrome and the info panel's pictograms: they keep `docs/UI.md`'s ramp.
- Any rule or number: what an effect does stays; only how it looks changes.

## Interconnections

- **The tower revamp** (`FEATURE-tower-visual-revamp.md`) repaints the towers' puffs, dust and flashes and sets the
  word "painted puff"; this request uses the same puff for every smoke, steam and dust left, and must match it. It
  keeps every `TowerEffectDraw` as today (the casing, the carried shell, the embers and the birds among them);
  this request is where those change, and it draws them on the revamp's towers. The nest is the exception: its eggs
  round the tower's foot are the revamp's, and the birds here circle clear of them. Its paint budget (the kept pictures)
  shares the towers' 4 ms share of the 2x paint here.
- **The board over budget at 2x** (a `TODO.md` entry, closed when the revamp met every gate; what is left is "Paint
  families over their share at 2x"): the owner took both of that entry's look decisions (section 5, "The
  zones simplified for the 2x paint"), and this request repaints those grounds, so it settles that entry.
- **An enemy in the fire as a silhouette** (a `TODO.md` entry, closed when the fire shipped): an enemy standing in
  burning ground burns as one in a stream does (section 2's fire).
- **The Obelisk's missing cues** (a `TODO.md` entry, closed when the Obelisk's works shipped): a ripple per Toll
  stack, a flash where the Sundial's shadow hits, Deep Toll's rune glowing past the plain cap; section 3's stacks and the Obelisk's field are where they land.
- **The enemy beings** (the shipped enemy revamp): a wind-up for every caster means a cast pose on the beings that
  have none today, which is their designs' work, done in their hand.
- **The hex auras**, shipped 2026-12-01, are already a sign that shows as itself; they set the pattern for section 3
  rather than being redone.

## Constraints and open risks

- **The flame is a third of the paint today**, and most of that is the enemies burning in it. The burning look is
  kept (the second review), and now also on Napalm's enemies, so its cost must come from how it is drawn: the outline
  from the body's kept picture, two licks an enemy, one fill per layer of the stream. Whether it fits the fire's
  share of the 2x paint is measured in the harness, and a miss is the owner's call, not a quiet cut.
- **A kept picture composites translucent fills differently from painting them in place** (`TODO.md`, the zones
  entry): moving a live fill into a kept picture changes its pixels, so it is a look change to judge, not a free
  speed-up.
- **Signs on enemies crowd.** An elite with a shield, two hexes, Toll, Sunder and a burn carries six signs at once;
  101 enemies can be alive at once. What shows when many apply, and in what order, is a readability question.
- **The saturation band** (`docs/UI.md`, rule 5) holds for every lasting sign and zone; moments may exceed it.
- **Hidden information.** A sign must never show what the player may not know: an invisible enemy's statuses, an
  ability before its wind-up, a zone's numbers.
- **Visual timing stays out of gameplay code** (the board look revamp): durations are `MomentLength` steps; the
  domain only reports what happened and when.
- **Vector only** (ADR 0003): no image files.
- **Visual regressions need the owner's approval**: anything shown today that this drops or shows less is listed
  and approved before it ships, as the tower revamp did.
- **The harness paints headless at 1x and 2x**; it misses the threads beside the paint (1.0 to 1.4 times its p99
  live, section 5), larger zooms and HiDPI scaling, which only the live game shows.

## Decisions made

- **Everything that remains, in one request** (2026-12-01): shots, impacts, fire, zones, enemy statuses, enemy
  abilities and the signals, in the painted, minimalist hand of the enemy and tower revamps.
- **Budgets may rise, from the game's own timing** (2026-12-01), and the figures in section 5 are approved: tick 1 ms,
  build 2 ms, 1 MB a build, paint 12 ms at 1x plus the same frames at 2x within 16 ms, and the family shares.
- **Concept art for every family first** (2026-12-01): a lab draws each family before implementation, and the owner
  approves its looks and its visual regressions family by family.
- **Signals are repainted too** (2026-12-01): every signal on the board, not only the ones that clash.
- **Many signs on one enemy** (2026-12-01): a place for each kind, a cap per place, focus by selection, quiet unless
  new, beads at 1x on a crowd (section 3).
- **Support auras breathe** now and then, like the Beacon's light edge, not all the time (section 4).
- **Stacks**: a stepped sign on the board and the exact count in the Info pane (section 3).
- **The Nuke's flash is softened** to light falling off from the blast, at most one a second (section 6).
- **Second review** (2026-12-01): shots, impacts, zones, the Nuke's light, abilities, signals and tower moments
  approved, and R1 to R4, R7, R8 and R10 to R17. Sent back and reworked: the mushroom (a cap rolled into a ring over a
  tapered stem); the rank badge (upright, not flattened); stacked signs (one sign drawn stronger, four variants each,
  never copies); the burning in the fire (today's rim, licks and flames on the body kept, and Napalm burns alike); the
  release rings (today's seven shapes kept, R5 and R6). The stream's bands follow the Core and Blue Flame as today,
  and streams of one fire and overlapping burning grounds merge as today.
- **Third review** (2026-12-01): the reworked looks (rank badge and signals as flat symbols, stacked signs, burning,
  release rings), R9, and R20 to R55 approved as proposed, fixes and accepts alike. Hidden enemies keep today's ghost.
  The Nuke keeps its previous size, its foot reaching almost to the blast's edge; its look is chosen between A and B.
- **Rings that mark an exact reach are true circles** (2026-12-01): the board shortens heights only, so the ground
  keeps its plan, and a range, a blast's core and edge and an ability's reach are circles. What is only ornament may
  lie tilted: the selected enemy's ring, and the flourishes of a cast; a release ring grows to its ability's reach
  and is round.
- **Signals are symbols, not things on the board** (2026-12-01): the rank badge, affix pips, bars, cast bar, the
  symbolic signs in the belt, the upgrade arrow and the refund coin are drawn flat in screen space, without the
  board's camera angle (no shortened heights), in one fixed light the same on every level, and in a painting of their
  own. The rings that lie on the ground round an enemy, the selected enemy's and the abilities' release rings, stay
  tilted with the board as drawn (the owner's choice). The angle and the level's light belong to what exists on
  the board: towers, enemies, shots, blasts, fire, zones and what physically happens to a body.
- **Every shot, stone, shell, missile, blast and tower moment left** is in this request (section 2), including what the
  tower revamp keeps as it is.
- **The Nuke is a fire mushroom** (2026-12-01): warm throughout, gold on top and red beneath, each puff in three flat
  tones, fire in the gaps, dying to a dull red (direction A; B, fire cooling into smoke, was not taken).
- **The ice is seen from above and drawn flat** (2026-12-01, the owner's preference): the board's tilt malformed it.
- **Final art review** (2026-12-01; an independent critic, scored against an 8/10 bar for beauty, one hand with the
  beings and towers, clarity at 1x, meaning and calm; from 7 to 8): a busy late-wave sheet added (`wave.png`); a
  soft glow round the outline is a hex's aura alone, a boon a crisp rim on it (reopened by the owner, 2026-12-01: the
  lab had drawn the hexes as a stand-in ring, and now draws them as they shipped; Spellproof's rim a clear lilac,
  apart from Doom by value and from Resolve's steel-white by hue), Unyielding amber and Resolve silver; burning ground,
  frost, the Cryo disc and the wind-up halo calmed; release rings and aura breaths pass quickly; stacked signs fill
  bright over a near-black trace; Unravel, Scorch, Tarred, Irradiated, Bleeding, Dazed, the stones, the tar shell and
  the concussion made to read at play size; the cast bar about 2 px at 1x. What it left to the owner was reopened by
  the owner (2026-12-01) and is resolved: jammed shows as the hex aura shows a hex, a glow round the tower in the enemies' disruption colour, its lamp
  guttering (R14); the Blinding field takes the same disruption colour, apart from the Obelisk's violets (R34); each cast
  family takes the colour of what it gives, so Hide, Boon, Heal and a Gust part (R67), the ring shapes kept (R5, R6).
- **The Doom's bite in the painted hand** (approved 2026-12-02 by the owner, after a critic's review): the curse in
  flight carries the demon's silhouette, not a skull, and below 2x every curse drops its ring (R51); the shipped
  head is repainted in the beings' hand and capped in size (R68), so implementing it changes the shipped hex auras'
  head; it is drawn above everything round its enemy, the ice included, the shield's egg fading under the bite.
- **The paint shares are set on the 2x paint** (2026-12-02): measured live, the headless 2x gate is no stricter than
  the game (section 5), so the 16 ms at 2x stays and binds; the shares move from 12 ms at 1x to 16 ms at 2x, and the
  1x gate stays at 12 ms.
- **The zones simplify for the paint** (2026-12-02, the owner): a zone running out shrinks in steps, a payload
  ground's still layer is kept, and what stands on a zone is few and kept (section 5; R69 to R71).
- **A zone's ground stays whole to its end** (2026-12-02, the owner's request: a zone need
  not shrink, and the board should show what the engine does): the engine never shrank a zone, so the shrinking
  ground showed less than the ground that pulsed, and each step drew the cluster's patch again. The ground now holds
  its reach until the zone ends and what stands on it dies down instead (R74, over R41's shrink and R69's steps).

## Open questions

None: every look and regression is approved.
