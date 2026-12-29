# Known gaps, future work and feature ideas

All the work still open, in one place. The source carries no inline `TODO`; a gap is an entry here.

- **A known gap** is a section under its area with **Where** and **Approach**. Closing it deletes the entry.
- **A feature idea** is one line under "Feature ideas": what it is for and where it stands, with a link to its
  brainstorm or feature request once one exists. It leaves the list when its feature request ships.

## Feature ideas

- **Statistics per tower per node**: what each ability or node of a tower did over the level, in the tower panel and
  the end sheet of `docs/features/shipped/FEATURE-level-end.md`, so a player sees what a node is worth in their play. Needs a
  rule for who is credited with damage a node only raises (a crit, a debuff). Idea only.
- **Casts that shorten with rank**: a Boss winds up faster than a Grunt. Idea only.
- **The host's eyes** (`docs/features/shipped/FEATURE-champion-rank-and-type-bosses.md`, "The board's mood"): the eyes of the
  host whose hood the dark of a boss's phase is, waiting for how the bosses look. Idea only.
- **Call-to-arms banner**: wherever an enemy will call reinforcements (a Relay, a Knight boss, a Keeper), a banner on
  the board, clickable for what will come and when, with a bar to the next call and a count of the calls left.
  Idea only.
- **Boss ideas offered and not taken**, kept to be looked at again:
  - Walker: can't die while another enemy lives; a second lap; the Champion ability of the last enemy killed.
  - Knight: promotes a nearby enemy a rank every few seconds; immune to holds while its Knights live; a shield per
    Knight killed.
  - Runner: swaps places with the leading enemy; slows stored and released as speed; three Runners on one health pool.
  - Ghost: hides in an enemy until it dies; enemies killed near it rise as weak ghosts; a tower that hits it loses
    sight of it.
  - Mender: a cleansed debuff jams its tower; takes its allies' wounds; raises the dead.
  - Relay: calls the next round's first group early; turns towers to the last enemy; a mast new enemies enter at.
  - Juggernaut: a front plate; rams a tower; eats ground zones for a shield.
  - Salamander: two health bars emptied close together; resists the nearest tower's kind; burns heal it.
  - Yeti: no breath while it burns; grows as it walks and big hits knock it off; freezes every tower of a kind.
  - Magma: a frozen crust one big hit cracks; stored magic damage erupts; stops and erupts Embers.
  - Golem: pieces that touch merge; boulders block empty cells; each piece armors the others.
  - Skirmisher: a duel with one tower; three, one real; a last phase on a map of its own.
  - Templar: safe until a sworn enemy dies; its shield flips type at each break; takes its allies' hits.

- **More affixes** (`docs/features/shipped/FEATURE-affix-families.md`, "Out of scope"), each an idea only:
  - Splitting: dies into two smaller copies of itself.
  - Deadly (a leak costs more lives) and Harmless (a leak costs none).
  - The auras Hiding (allies near it are invisible) and Hurrying (allies near it Sprint).
- **An affix sheet in the enemy power report**: each affix's power, unprepared and against its best answer. Idea only.
- **A calmer round strip in the header** (`RoundStrip`, `StatusIcon`): a dot per round, filled once it is over and a red
  cross where an enemy escaped, and a skull only for a round with a Champion or a Boss. It drops three skull styles that
  differ mostly by colour. The tooltip's grid of skulls could then go. The owner kept the skulls for now (2026-12-23). Idea only.
- **Names in a round with one crowded lane** (`RoundRows`): on a level of three lanes, a lane of seven kinds takes the
  names from the other two as well. No round sends that today; crowd lane by lane once one does. Idea only.
- **Pinning the round in play in the Waves panel**: a click on its count keeps that round shown, so its enemies' stats can
  be hovered. Today they are read by clicking an enemy on the board. Idea only.
- **A round's shared affix in the Waves panel**: the affix a round's enemies share, shown on its row. Idea only.
- **Affixes as kept overlays**: an affix as a small kept overlay placed on a per-pose anchor, so an affixed body costs
  its plain pictures plus one overlay. It would always lie on top of the body and breaks the rule that a new part goes
  into the kept picture, so it needs an ADR. Idea only.
- **A walk's XP shared among the towers it reached**: a narrow defence would open its tiers sooner than one of every tower,
  which holds two to three times as much for a credit as any named team at Tier IV. It would move every gate. Idea only.
- **Agility after Tier IV**: only the Sniper's and the Aerie's shots can still be dodged. Idea only.
- **A jammed Obelisk's shadow**: a jam does not touch the shadow, which follows the shared clock; decide whether it
  should hit weaker. Idea only.
- **Names for three free Tier IV nodes**: "Slow Fade", "Full Bars" and "Double Crack" are working names. Idea only.
- **The Aerie's Alarm beside Alarm Pheromone**: the tower's Alarm and the Drone's ability share a word; rename one if
  players mix them up. Idea only.
- **A frozen bonus for the Yeti's cold**: the Yeti's Breath hurts a frozen enemy no more, where the Mortar's frost
  ground hurts it three times as hard. Idea only.
- **Sound for the other two levels** (`docs/features/shipped/FEATURE-sound.md`, Q1): each level's own music and its
  boss's fight, as The Storm Ridge, The Last Hour and The Rift have them (what The Amber Hive still lacks is in `docs/features/sound/amber-hive.md`), and an ambience where the place asks for one; what it costs is in `docs/plans/shipped/sound.md`, "What the next
  change costs". The menu's theme leads into any level that has music by one bar in D: a level's music starts from
  there, or brings a way in of its own. Idea only.
- **Music for the Caldera's fight**: the owner likes the beat of `boss.caldera.opens` and could imagine it as
  the music of its fight (`docs/features/sound/verdicts/2026-12-26.json`). Idea only.
- **No trumpet as a boss's fight begins**: it disturbs the owner there, who may drop it one day; most likely it is
  `sig.wave.start`, the call of every wave, so it could stay silent in a boss's round alone. Idea only.
- **A click for every button** (`ui.click`): left out since keys bypass the buttons. Idea only.
- **A crowd that grows louder instead of being dropped, and a loop that grows with the number of its sources**: today
  a crowd sound past its limit is dropped and a loop sounds once a kind. Idea only.
- **A sound for a refused building place**: by the request's Q13 sound is never the only signal, so it needs a sign on
  the board first. Idea only.
- **Shots and hits that differ from tower to tower**: the first set treats all towers alike in what a shot and a hit
  are. Idea only.
- **A sound for a hit that armour absorbs**: no state holds such a hit; it would take one kept mark in
  `td.enemy.MobMoments`, written where the hit's reduction is known, and one read in `EnemySoundings`. Idea only.
- **A sound for a downgrade**: selling back a node is silent. Idea only.

## The board's look

What is left of the visual polish.

### A tower's landing and its change of look are not flat

A tower placed throws up the older painted dust, and a pick's old look squashes and fades under the one that rises, each
showing through the other.

- **Where:** `WorkLifeArt.dust`; `WorkSprites.paintSinking` and `Squash`.
- **Approach:** dust from `FlatPuff`; the old look let down behind the new one as a sold tower is
  (`TowerDepartureArt`), without the opening, since the footing stays.

### Weak spots of a tower's own moments

- the white band round a selected tower is broader while enemies hold it, and with the pink inside it is the loudest
  thing in a block;
- a crit's three spikes stand before the face of a small enemy walking right and can be taken for a cry.

- **Where:** `TowerHoldArt` (`SELECTED_OVER_HELD`), `CritSparkDraw` (`toward`).
- **Approach:** a narrower band over a held tower; the fan turned further up.

### Weak spots of the polished Aerie

Left by the owner after the wrap-up's review (`docs/features/shipped/tower-visual-polish/aerie.md`):

- a Ruby missile that crosses an Ice Shockwave is ruby on ruby, lost for a moment;
- an Ice Shockwave at its largest is the dearest effect to paint, and two at once in a full fight, which no run has timed,
  may pass the paint limit;
- the plain spire reads as a rocket on its pad: a straight shaft, a nose cone, blades splayed like fins;
- a Moonstone's gauge of seven places is wider than its cell, a block hides the gauges of the towers behind, and a row
  that empties as it loads is seven dark beads;
- seen in the live pass: the Alarm's pictogram is still a ringing bell, which the board no longer has; the lit window
  and the birds taking wing say it there. The Nest's crystals still stand in a bowl;
- a Ruby's ember bird flying diagonally with its wings half folded is a small notched shape at 1x for a moment;
- a Ruby's ember bird passing in front of the spire is orange on ruby and parts from it least there.

- **Where:** `IceWakeArt`, `IceFrontArt` and the Ruby's missile; `AerieWorks.aerie` (`FROST_BLADES`, the crown);
  `NestGaugeArt` and where `TowerGaugeFrameBuilder` places a gauge; `TowerTermPictograms` (`tower.alarm`, `tower.nest`);
  `EmberCut` and `FlockArt`.
- **Approach:** frequent and rare told apart by more than size; blades and crown uneven enough to read as grown ice;
  the gauge is every tower's and so the owner's decision, with the Sniper's above. For the Alarm, the owner decides
  whether a bell still names it; if not, a lit arched window.

### Weak spots of the polished Sniper

Seen while its looks were redrawn (`docs/features/shipped/tower-visual-polish/sniper.md`), none of them hides what the player acts on:

- in a block a tower's gauge lies on the tower below it, every type's, and the Sniper's two rows worst;
- a Grudge's bands, and a Frenzy's red, go out at once with the shot that ends them;
- the hit of a Silver Round is a white star; whether it still parts from a crit's, now gold spikes, is not judged;
- when a spell's shot is the Fourth, it flies as the spell's, so the round the gauge promised is not seen;
- the rifle ends its turn within the tick it fires.

- **Where:** `TowerGaugeArt` and the place `TowerGaugeFrameBuilder` gives a gauge; `SniperWorks.dressed`; `SniperHitArt`;
  `SniperEffectFrameBuilder.roundOf`; `SniperPoses.headingOf`.
- **Approach:** the gauge is every tower's and so the owner's decision: a dark plate behind it was drafted, and beside each other the
  plates of a block read as one black bar. The others only if the owner asks.

### Weak spots of the polished Mortar

Seen while its looks were redrawn (`docs/features/shipped/tower-visual-polish/mortar.md`): a Nuke on its way from the crate to the
barrel looks like a lollipop, a ball on the arm's thin rod.

- **Where:** `td.ui.tower.TowerMomentArt` (the carried shell).
- **Approach:** only if the owner asks: a shorter rod or a hand under the shell.

### Weak spots of the polished Scorcher

Left after the touch-up round (`docs/features/shipped/tower-visual-polish/scorcher.md`): a Daemon aiming down the screen has
its face covered by the gun.

- **Where:** `ScorcherBodies` (the Daemon).
- **Approach:** lower its head or turn it aside, only if the owner finds it in play.

### Weak spots of a Scorcher's loose captives

- a tower sold while its captive is loose sinks, but the captive is gone in one frame;
- the Daemon at 1x with few souls is violet on violet, and the flame of a burning prey lies over its feet;
- the Yeti covers the crown of the frozen enemy it stands on.

- **Where:** `LooseCaptiveFrameBuilder`, which sees only towers that stand; the domain's end of a loose captive;
  `LooseCut`, `CaptiveArt`.
- **Approach:** a short end as a fact the frame reads, together with the Menhir's ("Weak spots of the player spells'
  looks"). The others only if the owner finds them in play.

### Burn and Soulfire hide the face of what they burn

Both draw a crown of flame over the face, which grows with the body, so on a boss it hides the head; and in a Scorcher's
stream the scorch darkens the whole body and rims all of it, so an enemy loses its colours. The stream itself lies under
every body. The owner likes the way below (2026-12-24) and put it off.

- **Where:** `EnemyRisingArt.crown`, placed by `MarkShape` and `EnemyRisingFrameBuilder`;
  `EnemyStateFrameBuilder.aboveFire`, which lifts the badge over the crown; `PicturePainter.heat`.
- **Approach:** two flames on the lower flanks, partly behind the body, rooted just above the belt's signs, on a boss
  at its real feet; the scorch and its rim fading out toward the top. The flames' height still tells the fuel left and
  the rim's colour the heat; Soulfire the same in blue, one flank each when both burn. Tried in a rough still draft
  beside most other effects: nothing else takes the face, and the crown also hides a Poison bubble and part of a boon's
  rim. Across the feet does not fit: Burn always adds its Scorch there, and flames and signs run into each other from
  three signs on. To solve: smaller flames on the smallest bodies, and a fire that hugs a flier and the Last Lap. Not yet
  seen beside it: Bleed, Doom's bite, burning ground. A moving draft goes to the owner first.

### Weak spots of the redrawn Obelisk

- the stone of Tier 0 is still the faintest on the dark floors;
- the cord of a jam comes and goes in one frame;
- if a wave ends during a backward day, the notches snap to their waiting count;
- at 1x the Stillness rune reads as a small figure, not as wedges;
- the plain field's rim is clearer than those of its kin;
- the pale crown of Tier IV reaches over the footing above;
- the crown's light widens to a full collar in one frame, seen only enlarged;
- the Menhir spell's pip is still a slim pointed stone, not the round menhir.

- **Where:** `ObeliskWorks` (the cord, the notches), `MenhirCut` (`litGrooves`, the runes, the tiers), `ZoneLooks`
  (`FIELD`), `SpellLooks` (`MENHIR`).
- **Approach:** the light runs from the front round to the sides over a few steps; the pip takes the menhir's outline.
  The others only if the owner finds them in play.

### Weak spots of the redrawn Stormcaller and Hexer

- at Tiers I and II the Stormcaller's ball and dish are a pale round top on a darker body under squint; only at true
  size do the turns of the coil show;
- at Tiers III and IV the Stormcaller's ball lies over the footing above, as before the redraw;
- the outline of Choking Hexes at Tier IV is a low dome, the nearest to the plain Hexer's; the brass before the glass
  tells the two apart.

- **Where:** `StormcallerDesign` (`Coil`, the dish), `HexerDesign` (the Choking shutter).
- **Approach:** a smaller ball or a darker dish inside at the low tiers, the height kept; shoulders drawn in so that the
  Choking tips meet in a point, inside the present height; judge both on the tiers sheet at 1x and squinted.

### Weak spots of the player spells' looks

Left after the player spells' polish (`docs/plans/shipped/player-spells/looks.md`; the aims' and the Rift's are in
`docs/features/shipped/FEATURE-board-clarity.md`, sections 9 and 10):

- every Menhir cracks alike, and its last wear step darkens it more than its rune's light explains;
- a Menhir, like the Obelisk's own stones, is gone at once when a wave ends or its Obelisk is sold.

- **Where:** `MenhirArt` (cracks per seed, the wear steps); the domain's end of a stone, which no frame sees.
- **Approach:** a stone that ends gets a short sinking as a domain fact the frame reads, the same for the Obelisk's own
  stones (the owner left it for a later polish, 2026-12-22); the cracks vary by the stone's seed.

### Weak spots of the hive spells' looks

Left after two rounds of review:

- whom the Honey Wall takes loses its rank badge and signs in one frame and has them back in one;
- the Pond Splash's swell leans toward a shockwave in its first moments, since its true reach is a circle;
- the splash's tile shows a crown of water, its pip a drop over ripples, so the two do not match.

- **Where:** `EnemyFrameBuilder` (it does not know when a body was taken or set down); `SplashArt`; `SpellTileMarks` and `SpellLooks`.
- **Approach:** the honey's mark tells the enemy frame build whom it holds and since when, as `Drenching` tells it of the splash; the tile
  redrawn after the pip.

### A Scorcher's gun stands upright when it aims straight up the screen

Aimed up the screen, its gun is drawn turned aside so that it never stands on its body like a candle's wick; but the turn
eases from one side to the other, so within a few degrees of straight up it still stands. Any turn that changes smoothly
with the aim must pass there; avoiding it needs either a jump or memory of the side it came from, and a frame keeps none.

- **Where:** `ScorcherPoses.drawnHeading`.
- **Approach:** the side it was last turned to, kept on the tower in the domain as a fact the frame reads (an aim's sign
  that changes only past a margin), if the owner finds the moment worth a field.

### Weak neighbours on the sheet of every family

Seen with every polished family on one floor at one scale, and in no package of the polish session:

- the Flare's lit ground is very faint beside the other blasts;
- sundered, exposed and backlash are hard to tell apart on a Golem at 1x;
- the Ruby's and the Bloodstone's bodies are dark on a dark floor: under a fifth of what stands over the footing clears
  the floor.

- **Where:** `FlareArt`; `EffectMarkerLooks` and `SignShapes`; `AerieWorks` and `ScorcherWorks` for the two bodies. `python .claude/skills/jtd-run/families.py <dir>` lays the sheet.
- **Approach:** each by `jtd-visual-polish`, old beside new; for the two bodies a mid tone under a pale rim, as the
  Obelisk got.

### Weak spots of the spells' pips

- Lightfall's pip, ready at 1x, reads as a plus over a line;
- Backlash's arrowheads are clear only at 2x;
- Lightfall, Arc and Soul Hunt are weak at 1x until they are ready;
- Arc has two pictures: its node and term show two balls joined by lightning, its pip the Stormcaller's coil;
- Thunderstrike's pip is a bare bolt, its term and node a cloud with a bolt;
- Fourth Shot's node (three rounds and a spark) and its term (a round in a ring) are two pictures.

- **Where:** `SpellLooks`, `PerkPictograms` (`burst.arc`), `TowerTermPictograms` (`tower.arc`).
- **Approach:** for Arc, cut the pip from its node's art; the others only if the owner asks.

### Weak spots of the Walker's, the Golem's and the Drone's look

- the Walker's Soldier differs least from its Grunt at 1x;
- from the side the Golem's face at Elite and Champion is less cute than it was;
- in a turn a Golem's crag passes behind the badge for a facing or two at Elite and Champion;
- a Golem Champion's head is among its fists;
- a Drone of a low rank is less bright than the old bee, and a dense swarm a little softer;
- walking down, a Champion Drone's sting stands as a tall spike behind the crown;
- a Drone Grunt has hardly a pixel of floor over its veil in one facing.

- **Where:** `td/ui/enemy/HostSoldierBeings.java`, `HostBeastBeings.java`, `HiveBeings.java`.
- **Approach:** only if the owner finds one in play; the owner accepted the three as the bar.

### Weak spots of the soldiers' look

Left after the soldiers' redraw, none of them hides what the player acts on:

- the Knight walking right or left shows its lid as a long pink oval, with the slit a dark gap between it and the
  shield;
- the Knight Champion is about twice as bright at 1x as before;
- the Knight from behind shows its shield as a thin bar past the shoulders;
- the Relay's wheel stands about one body radius over its head at Elite, past the two thirds the pick allows;
- in a down-right bend the crown lies over the Champion Relay's wheel;
- walking down, the crown covers the gold tip of the Runner Champion's hood;
- walking right, the Courier's quill lies flat on the satchel, so Elite differs from Veteran by little but size, and a
  Champion's gold is a dot not seen at 1x;
- the Templar's slit is only a grey line at 1x;
- at 1x the Juggernaut's Grunt and Soldier are a small step apart;
- under ice the Knight's shield, the Relay's arms and the Skirmisher's blade stick out of the block.

- **Where:** `td/ui/enemy/HostSoldierBeings.java`.
- **Approach:** turn or shorten the part in the facing named (the Courier's quill straight back, the Runner's tip lower,
  the Relay's mast nearer its back), and tone down the Knight's lid; only if the owner finds one in play.

### Weak spots of the beasts' and the Bronze Bull's look

- turning upward, a Ghost Champion's hand lies behind its crown, which covers much of the badge's field;
- a Ghost Veteran is told from a Soldier by its broader blue hem and size only;
- the Yeti's horns walking straight up part like a roof and read less as a ram's; from the side the near horn's lower
  turn touches the belly;
- at 1x walking down, the Magma's two fires on their chimneys can be taken for eyes on stalks;
- in a bend the crown lies over one of the Magma Champion's chimneys;
- the Bronze Bull's horns walking up read as raised arms;
- walking up, the Bull's head and its badge cover each other, as before;
- the Bull's snort as it casts is two solid grey balls, not breath.

- **Where:** `td/ui/enemy/HostBeastBeings.java`, `td/ui/enemy/BronzeBeings.java`.
- **Approach:** a small flame or a dark mouth in place of the Magma's flat discs, horn tips that show a hook from
  behind, and a snort that leaves the muzzle and thins as it grows.

### Weak spots of the hive's look

- turning up from the left, the Hornet crosses the floor between body and veil: a Champion touches it, an Elite nearly;
- walking down, the Hornet Champion's lance runs behind the crown; the barbs still tell the rank;
- in a corner the crown covers much of a Champion Brood Nurse's bonnet, and less of a Hive Guard's fork;
- walking down, the Hive Guard's fork flattens into a bar under its eyes;
- walking down, the Nurse's cross lies well before her feet, so in a crowd it can lie over the enemy ahead;
- a Cocoon's Soldier differs from its Veteran by one coil of silk only;
- the Larva's spines nearly run into one stripe from the front;
- the spinning Larva's silk turns into the whole case in one step.

- **Where:** `td/ui/enemy/HiveBeings.java`.
- **Approach:** a shorter Champion lance mends both Hornet faults; the fork's points should rise less than they reach
  forward, and the case's coils could be wound in the last part of the spinning.

### A flier's shadow falls into the next lane's row

In the Waves panel a flying enemy's shadow lies as far under it as on the board, so on a level of many lanes it is drawn
over the line and beside the enemy of the row below.

- **Where:** `td/ui/hud/RoundGrid.java`, where a round's bodies are placed.
- **Approach:** give a flier's row the room of its shadow when the bodies are placed, once a round, not a clip while painting.

### Weak spots of the sands' look and the Keeper's body

- the Timekeeper's dial turns with its body, so walking sideways its eyes stand one over the other, and from behind it
  reads as a clock first and a face second;
- in a corner a Timekeeper Champion's bell passes under the badge for a facing or two;
- at 1x the Timekeeper's Grunt, without bells, is a white face first and a clock second;
- the Glass Sentinel's Soldier and Veteran blades are small from behind, and from the side its ranks differ by one
  blade's height;
- the Sand Reaver is about twice as bright at 1x as before, and a Champion stays a broad bright beast in a dense crowd;
- walking up, the crown covers about a third of the Reaver Champion's horn, as before;
- the gold at the Reaver's horn point is close to the horn's cream and is hardly seen;
- the Sandling's sand mound can pass for a cap on the down diagonals, and at 1x Soldier differs from Veteran mostly by
  size;
- the Keeper walking sideways shows its far eye as a dot;
- the Keeper walking straight up shows its crown as a plain ring.

- **Where:** `td/ui/enemy/SandsBeings.java`.
- **Approach:** darker hands for the Grunt's dial, a deeper gold on the horn, the Keeper's eyes closer with two low
  points at the crown's front; each needs a look from every facing, since the closer eyes were tried once and changed
  the front face.

### The Rift's torn cracks do not follow its crust

As the Monolith's fight opens the ground, long cracks run over the crust's plates, though the crust has gaps of its own between them.

- **Where:** `GroundMotifs.fissures`, `GroundTears`; the gaps are `td.ui.place.Crust.gaps()`.
- **Approach:** tear the gaps wide from the middle out, and keep the hole they meet in. It changes a shipped look, so a draft goes to the owner first.

### Weak spots of the storm's, the rift's and the forge's look and the Colossus's and the Core's bodies

- the Eclipse Champion and the small Gales stand over their veils with hardly a pixel of floor;
- walking up, the Raincloud Champion's bolt lies beside the veil like a yellow bow; walking down only two pixels of it
  show;
- walking down, the crown covers the point of the Herald Champion's cap;
- the Mirage Champion's near ear is hidden but for its gold tip, a loose gold drop on the first echo;
- a Mirror Image's Soldier looks like its Grunt;
- in grey at 1x the Grunts of the Raindrop, the Ember and the Mirror Image are small drops alike in outline;
- in ice, a Champion's horns, echoes and streamers stand out of the block;
- the Core walking sideways has its far eye small and near the rim, and walking up shows its eyes as slits at the top
  edge;
- an Ember passing the Core presses its health bar onto the Core's;
- the Colossus's fist moves several pixels a pose, so its walk steps;
- the Colossus's open door is a thin sliver walking right and up;
- the Colossus's shaded side is still close to its grate's bars in tone, where its lit planes stand clear of them;
- the ground right under the Molten Core is a deep red, so its face reads, and the pool has lost its white heat: its
  last phase reads as clearly as its first, no greater.

- **Where:** `td/ui/enemy/StormBeings.java`, `RiftBeings.java`, `ForgeBeings.java`; `ColossusAura`, `MoltenCoreAura`.
- **Approach:** lift the Eclipse's horns and the Gale's wisps off the veil and lay the Herald's cap point lower; a
  smaller swing of the Colossus's fist; a light of the Core's last phase that grows clear of its body.

### An affix is told by its pip alone on the smallest bodies

At 1x the part an affix lays on a body is not read on these, and the pip over the enemy tells it:

- Iron: Mite, Raindrop, Ember, Salamander, Larva; a Grunt Hornet, Drone and Hive Guard;
- Armored: Mite, Raindrop, Mirror Image, Sandling, Raincloud; a Grunt Gale, Juggernaut and Drone; a Timekeeper walking
  down; a Golem Champion walking sideways;
- Exalted: Raindrop, Mirror Image, and hardly a Grunt Skirmisher;
- an Iron Templar Grunt loses its ivory to the helm and is told by its shield;
- seen from behind, a Champion Skirmisher's and a Champion Relay's plate jumps before the part they carry in one step of
  a turn;
- an Armored Shade walking sideways or down;
- the Regrowth's tail draws no affix at all.

- **Where:** `td/ui/enemy/AffixLooks.java` and the seat each look gives it.
- **Approach:** leave the pip to tell it there, or the overlay under "Feature ideas"; a larger part would hide the
  body's own.

### A boss's skull often sits on its body

The badge stands over the head of a common enemy, but on many bosses, burning or not, it lies on the body: on the
Grandmaster's, the Immaculate's and the Untouchable's head, on the Blackout's chest, on the Last Lap's back.

- **Where:** `Being.SIGNS_LIMIT`, which caps how high over its point a body's signs stand (`BodyExtent.signs`) so that a
  long tail or antenna doesn't lift them; `EnemyFrameBuilder.liveBody` places the badge by it.
- **Approach:** a boss's badge over the top of its head, judged on every boss, in one job with "Burn and Soulfire hide
  the face of what they burn".

### The bosses' fight effects predate the flat style

The weak spots of each boss's fight were redrawn flat; what is left was judged to hold beside the flat style, or was on
no sheet the judge saw, and is still cut from the older shared shapes:

- Caldera: lava, crust. Citadel: plan, fall. Long Winter: winter, the board's frost, spikes, and the ice on towers, its
  trail and the blizzard. Landslide: land, links, lamps, stars, mountain, forest. Untouchable: scores, fall, the cut
  through towers. Vigil: panes, the fall's candles. Grandmaster: board, shield. Pilgrimage: lights, thread, lanterns.
  Regrowth: tails. Last Lap: tail, burst, fall. Haunting: seams. Blackout: arms, lost arm, light, beam, pulse, touch,
  wreck, and towers going dark and their wake. Immaculate: lotus, petals. Keeper: scorch, wind dial. Minotaur: thread,
  horn, charge, impact. Monolith: stones, seams. Warden: comb, thread, drop, flight.
- With them: what breaks off a boss (`BossDebrisArt`) and the marks a boss's level lays in its ground (crack, star,
  soot plate, sand, stand; `GroundSignPainter`).

- **Where:** each boss's `*Art` in `td.ui.enemy` (`KeeperArt`, `BlackoutArt`, ...), `FrostArt`, `TowerDarkArt` and
  `TowerCutArt` in `td.ui.tower`, `BossDebrisArt`, `GroundSignPainter`.
- **Approach:** only a draw found weak in its fight, at its darkest phase, by `jtd-visual-polish`, built round its
  boss's light and body; the Landslide's within its turn's paint budget below.

### Weak spots of the Keeper's fight

- at 1x the head of the pin on the health bar is about two pixels, and in the last phase the lock often covers the pin;
- enemies rising side by side in sand merge with their pools into one gold patch for a moment at 1x;
- the sand it spills as it lands at its stand goes in one frame;
- behind it and its frame, the burst of sand as it stands is quiet.

- **Where:** `EnemyBarArt`, `KeeperArt` (`paintPool`, `paintBurst`), `KeeperStandFrameBuilder`.
- **Approach:** no inner sand on the pool of a rise; the landing's burst sinking over a few more frames; the pin only if
  the owner finds it in play.

### The Warden is hard to find under her brood

In a full round her Nurses, with their eggs, bars and stars, lie over her in every phase, so the player may not find the
boss to aim at; sealed, the file of Nurses covers the lower half of the seal.

- **Where:** `WardenEnemy` (where her Nurses walk), `WardenArt`, `EnemyCrowdFrameBuilder`.
- **Approach:** no drawing of hers mends it; decide whether her company walks apart from her or lies under her.

### Weak spots of the Warden's amber

- as she breaks out, the walking queen becomes the smaller bare queen in one frame, under the burst of light;
- in the hold that follows she reads a little as an emblem;
- at some facings the first crack touches her waist or a wing tip;
- at some facings her abdomen under the amber turns a greyish mauve.

- **Where:** `WardenBeing` (`uncovered`, `cracked`), `AmberLump`.
- **Approach:** only if the owner asks, and without making her louder than the amber.

### The twins' arc closes into a saw

When the standing twin comes close to the fallen one, the arc keeps all its joints and closes up to a small even zigzag,
like a saw blade.

- **Where:** `StormTwinsArt`.
- **Approach:** fewer, uneven joints as the arc shortens, without a jump of shape between frames; it needs the arc to
  keep its joints' state.

### Weak spots of the Haunting's last phase

- exactly from the side the dark of its hood ends in a bare straight edge, like a black visor;
- from the side the near sleeve can pass for a booted leg at 1x;
- on a slanting bend the mist shows a few stepped lumps;
- on a lane along the board's top edge the strip over the edge cuts off the tip of its hood while it faces the viewer.

- **Where:** `HauntingShroud.cowl` and `arms`, `HauntingMistArt`.
- **Approach:** the band round the dark painted with `sheet()` in place of `face()`, untried, looked at in every facing;
  the cut hood by a rule in `MobHaunt` that begins no stretch so near the edge, which changes where it is fought;
  the others only if the owner finds them in play.

### Weak spots of the Grandmaster's squares

The squares that took a colour come to the ledger's shares, which a test holds; how they come to it is rough:

- as a second damage type first lands, the squares of the first give back some colour, so the ground's colour does not
  grow at that hit;
- between hits the coloured ground shrinks a little as the knights walk off a square;
- a half-turned square is not told as orange or blue at once;
- the squares of the second phase are a touch dimmer than before.

- **Where:** `GrandmasterArt`, `GrandmasterFrameBuilder`.
- **Approach:** ease each damage type by itself, or hold each one's shown part at its highest while the order lives;
  paler taken squares only if the lane's dashes still read through.

### Weak spots of the Vigil's and the Citadel's fights

- on black floor the arm of the cross along the lane is a dim warm band;
- from straight aside the hood of the Vigil's last phase is a dome with no point;
- the Bulwark's last step of wear is hardly read in the second phase;
- on some burning tracks the three cracks make a clean Y like an arrow, on a lane whose own signs are arrows.

- **Where:** `VigilArt.cross`, `VigilBeing`, `CitadelArt.standing`, `CitadelSiegeArt.burning`.
- **Approach:** a paler rim on the lane's arm; the hood's point further back; panes of unlike least height; three unlike
  cracks.

### Weak spots of the Last Lap

- the room its bar and signs stand clear of is held by a mark that is never painted, since the extent is measured on
  the first lap's body alone;
- the arrow of the first lap is a small dark chevron at 1x;
- the lines of the second and third laps are plain, without streaks;
- the second lap's body still has soft rounded limbs beside two bodies cut flat.

- **Where:** `LastLapBeing`, `LastLapLineArt`.
- **Approach:** a boss of several bodies measures its extent over all of them, or a being states its room; an arrow that
  follows the band's width.

### Weak spots of the Pilgrimage and the Caldera

- from the back diagonals one lid of light stands clear of the Pilgrimage's hood as a loose stick;
- a side eye goes in one step with the hood's dark, which is painted whole or not at all;
- on the last mile the toll runs faster than in the other phases and can read as hurried;
- at a square corner the Caldera's lava still covers part of the lane's middle.

- **Where:** `PilgrimageBeing.sidelong`, `BeingPainter`, `PilgrimageFrameBuilder`, `CalderaTrailArt`.
- **Approach:** only if the owner finds one in play.

### Weak spots of the Minotaur's walk

- in the slow walk at full health a pose is held long enough that a hoof rides along with the body and is then put back;
- in a charge a brown bump shows over the hump for a few poses seen from the front, and the narrow face of a shin
  lightens for a pose or two.

- **Where:** `MinotaurBeing`.
- **Approach:** only if the owner finds it in play; more poses than a look keeps would be needed for the hoof.

### A cut bar turns in one step as it tips over

A limb whose sides are laid anew as it swings past a fixed slope jumps by a few pixels, and a face of it can change its
tone for one pose; seen in the Minotaur's forearms in a charge and its upper arm as it stumbles.

- **Where:** `BeingSketch.cut`, `CUT_LYING`.
- **Approach:** let the sides turn over gradually round that slope, or let a design pass the way a limb's sides face;
  compare every look that uses `cut` before and after, towers included. Then the bend `MinotaurBeing.arm` puts into the
  elbow's swing can go.

### Some bosses move a part too far from one pose to the next

Even at the most poses a look keeps, a part of these moves so far between two of them that the walk steps.

- **Where:** `LastLapBeing`, `MinotaurBeing`, `RegrowthBeing`, `RegrowthTailBeing`; `PoseJumps` prints each.
- **Approach:** a smaller or slower swing in the design; Regrowth's tail curls by several radii a stride.

### Weak neighbours of the bosses' fights

- the white blurred disc under a health bar as a cast is released is larger and softer than anything round it, at the
  boss's feet;
- the ground's violet tears are one violet on every level, also in the Molten Core's orange fight, and on the Rift they
  are busier than the boss on them;
- the Regrowth's body, the leaves lying round it and its light are nearly one lime, so at 1x its legs and back run into
  the leaves and only its head reads.

- **Where:** `EnemyBarArt`, `GroundTears`, `RegrowthAura`.
- **Approach:** a small flat flash at the bar; the tears' tone taken from the level or the boss's fight; the leaves nearest
  the Regrowth darker and clear of its outline.

### The benchmark looks have faults of their own

Two critics who did not know which picture was the benchmark found these on the Mortar (2026-12-27); new art must not copy them.

- Barrage aimed straight up or down the screen reads as a face: two round eyes over a mouth, one of them with a Heavy's cream band.
- Napalm's cooling pool can fall into four round lobes, a flower; it depends on the seed.
- A Heavy's cloud over an upright crack can read as a tree, also by the seed.
- Tar's blob covers the enemy under it for most of its blast.
- Tiers II and III differ at 1x by a slightly wider footing and its colour alone.

- **Where:** `MortarBattery` and `MortarBody` (the barrels, the tiers), `NapalmBlastArt`, `FireballArt` and `FireGroundArt` (the crack),
  `TarBlastArt`; `docs/art/mortar.png` and `docs/art/blasts.png` show them.
- **Approach:** a round of `jtd-visual-polish`: the three barrels set unevenly, the pool in an odd number of uneven lobes, the crack never
  upright under the cloud, the tar lower or thinner sooner, Tier III's second pump large enough to read at 1x.

### Enemies on top of each other in a vertical file cannot be counted

**Where:** `td.ui.enemy`: small enemies packed on a lane that runs up or down the screen (late rounds of Iron Crossing). Their
chevrons fade and bars side by side step apart (`EnemyCrowdFrameBuilder`), but bodies and bars that lie over one another do not.
**Approach:** not more marks. Look first at how far apart a file walks on such a lane, or at showing one bar of several that
lie over each other at full strength and the rest fainter; judge at 1x in a late round.

## Architecture and correctness

### Small places where the code does not keep its rule

- **Where:** `ZoneEffects` holds how long a flare reveals and a boon lasts, which `td/zone/CLAUDE.md` wants on the zone or its kind;
  `SituationReader` makes a lambda in the render pulse (`td/sound/CLAUDE.md`); `UpgradeNode.withNote` and `NodeEffects.withNote` serve only a
  test, since no node carries a note; a wave script takes a count of 0 (`0 walker`) and sends nothing; `ToolArguments` offers `--full` to
  `RoundBench`, which has none.
- **Approach:** each is a few lines: move the times to `ZoneKind`, take the lambda out, delete the notes with their tests
  and their line in the `jtd-dead-code-sweep` skill's `kept.txt`, refuse the 0, and name `--full` only where a tool takes it.

### A gap in the sound lasts longer than the late block

After the audio line ran dry, its next write took 80 to 274 ms on the machine it was measured on (stalls of
30 ms and more made on purpose), so what is heard has a hole far longer than the late block.

- **Where:** `td.sound.play.LineOutput` (the buffer), `SoundThread.noteGap`, which finds the late block.
- **Approach:** only once late blocks are seen in play: try a larger buffer against the delay it adds, or flush the line
  after a gap. `td.SoundPreview` with `line` counts the late blocks and prints the delay.

### Sound's figures have no limits, and the sound thread's no stored base

The harness times the sound scene alone (the rows "Sound scene" and "Scene alloc"), with no limit beside them. What
the sound thread costs is printed by the preview only (a block's time, the bytes of a quiet block, the decoded
memory) and compared with nothing; late blocks, the buffer's delay and the collector's longest pause were never read
beside the running game, only in the preview with `line`. The first seconds of a run decode every sound
a level needs, about ten seconds of one core at the lowest priority, which nobody has timed in play.

- **Where:** `PerformanceHarness` and the budget in `CLAUDE.md`; the preview (`.claude/skills/jtd-sound`);
  `SoundThread`, `SampleLoader`.
- **Approach:** a limit for the two rows once a few boards have shown their spread, set by the owner. The preview
  stores its block figures as the harness stores its sheet, so a run says what moved. One play of a full round
  with sound on, then the log: the line of late blocks, and the collector's longest pause against the line's
  reserve. If a pause passes it, load what every level needs as the window opens.

### The board of a boss's standstill paints over its budget

On the frozen board of a boss's turn the harness's "Held (2x)" is at about 8 ms (p50), its limit, and "Held build" about a third slower
than the stored base; the sound has no part in it, since the code before round 7 of the sounds gave the same.

- **Where:** `PerformanceHarness`, the rows "Held"; what the board draws in a standstill (`td.ui.enemy`, `td.ui.board`).
- **Approach:** store a base at the commit of the old one and at today's in one sitting, bisect between them, then profile the held frames.

### Controls that do the same come in several families

A setting that is on or off has two looks: a toggle button that stays lit (the dev panel, the side bar's icons) and a
knob in a track before its words (`HudSwitch`: the settings, the wave panel's XP). One of several is a row of toggle buttons in
the settings (`ModeSwitch`) and a list that opens in the dev panel. So the look does not say what a click will do, nor whether something is on. The owner wants the families
unified, buttons first, then the other controls: the pickers of one of several (the dev panel's rank and path), the
text fields, the sliders, the clickable rows and tiles that are painted by hand.

- **Where:** `td.ui.control` (`HudButton`, `HudToggleButton`, `HudSwitch`, `ControlFace`, `HudTextField`, `HudTextArea`,
  `HudSlider`); `ModeSwitch`, `SettingsPanel`, `SideBar`, `RoundTable`, the dev panel's sections
  (`td.ui.hud`); `docs/UI.md`, "Controls".
- **Approach:** first a sheet of every control in every state, as `PreviewIcons` makes of the icons, for the owner to
  judge. Then one look for each thing a control does: a command, on or off, one of several, a value, something to buy.
  Write that list into `docs/UI.md`, move each use to its family and delete the looks left over.

### The audio line stays open while nothing sounds

From the game's start on the sound thread mixes a block and writes it to the line until the program ends: also while
muted and with another window in front, where it writes silence. The work is small. Not known: whether an open,
playing line keeps Windows from putting an idle machine to sleep, as a running audio stream usually does.

- **Where:** `SoundThread.run`, `RetryingOutput` (`td.sound.play`).
- **Approach:** first look: leave the game muted in the menu and read `powercfg /requests` from an administrator's
  shell. If the line is listed: once nothing has been heard for a while, close the line and write to the output
  that is there for a machine without one; open it again as sound is wanted. The desk and the music's clock run on.
  Opening takes a part of a second, so the first sound after a long silence would come late: weigh that.

### The audio in the repository has a budget

44 MiB are committed. All six levels and their nine boss fights at today's lengths come to about 72 MiB, and the twelve bosses no
level sends yet to 31 more. The owner's budget is 80 MiB (2026-12-26), replaced versions not counted.

- **Where:** `src/main/resources/sound`, written by `docs/features/sound/tools/ship.py`, which prints the sum.
- **Approach:** ship only what the owner has kept. The twelve share two or three fights' music instead of one each.

### A Static discharge and a Soulbrand burst are not heard as such

Heard is only the stone, jump or bolt before them: a spirit flies home from every stone, so nothing the game keeps
tells a discharge or a brand's burst from a stone that landed.

- **Where:** `BurstPassive.discharge`, `BurstPassive.burstSoul`, `BurstSoundings`.
- **Approach:** keep a mark for each by `MomentMemory` (place, tick, which passive), hand it out through `BurstScene`,
  and list it as `tw.burst.arc` or `tw.burst.soul`; draw it too, or it is heard and not seen.

### A tower and an enemy are held whole, and their classes forward

Most of what calls a tower or an enemy needs several of its jobs at once, so it holds the whole: `Tower` and
`EnemyMob` are as wide as the actor, and exempt from the five-method limit by name. `ComposedTower` and
`DefinedEnemyMob` mostly forward to the parts they are made of, a method for each query, so every new question to
a tower or a mob is a line in its interface, a forward in its class and a method in its fake. `ComposedTower` stands at
the limit of known types, and `DefinedEnemyMob` is past it (`checkstyle-debts.xml`): its next change is to pay that.

- **Where:** `Tower`, `EnemyMob`; `ComposedTower`, `DefinedEnemyMob`, `FakeEnemyMob`.
- **Approach:** a design job of its own, judged by what the next question to a tower or a mob touches
  (`docs/DESIGN.md` §1). Where callers need many queries of one part the actor is made of, it hands that part out
  as a read-only view, as `GameWorld` hands out its collaborators (§3, "Fan-out and forwarding"): the forwards go,
  and so do those lines of the whole. What uses one view then takes that view.

### An enemy that turns into several is counted as one

The round ends while the extra bodies are still alive. No level has such an enemy: every hatch today is one for one.

- **Where:** `EnemyRoster.replace`, called once per body by `MobBirths.spawn`.
- **Approach:** the first body takes the caster's place, the others are added as born, so each counts.

### `PathMotion` keeps a carry as four fields of its own

A carry back along the course is a small state of its own (waiting to be taken up, carried, held or let go) kept
as four fields that must agree, beside the walk's own state, where a flight is one value.

- **Where:** `PathMotion` (`carryBack`, `holdUp`, `isCarried`, the carried step of `advance`).
- **Approach:** a carry is one value with its own transitions, held as the flight is (`docs/DESIGN.md` §7).

### `WaveSession` keeps the way of an edit as four fields

How far an edit is on its way from the wave file to the engine is told by four fields that must agree by hand: the rounds
last offered to the engine, whether others wait for it, whether the loop is being stopped for them, and whether a round is
to be sent once it has. `load`, `close`, `putBackWhileStopped`, `changeWhileStopped` and `takeUpFile` each set some of them.

- **Where:** `td.WaveSession` (`offered`, `waiting`, `changing`, `sendAfterChange`).
- **Approach:** one immutable value with pure transitions (`docs/DESIGN.md` §7, "One state, one value"): in step, waiting,
  or being taken up with or without a round to send, each with the rounds the engine holds. The transitions are tested
  without the session, which only asks the value whether to stop the loop. The file stands near its limit of statements,
  so this comes before the next thing the session learns.

### The bug hunt does not know the wave panel's rules

The hunt plays rounds as the built-in levels write them, with no number of what they pay, no edit, no state but the last one
gone back to, and none of what Dev turns on. The owner postponed teaching it (2026-12-26). So a set number together with
random selling, casting and loading is proved by nothing yet.

- **Where:** `.claude/skills/jtd-bug-hunt/td` (`HuntSetup`, its commands, its money rule and its profiles);
  `td.GameEngine` (`changeRounds`, `breakSave`, `restore`), `td.WaveSession.jumpTo`.
- **Approach:** the table in `docs/plans/shipped/wave-panel.md`, "The end", step 5: a round's number, edited rounds, going back, Dev,
  each new check seen to fail on a build with the defect it is for. And one more rule: `breakSave` must not change the game
  that plays on, since a jump calls it and goes on with the same towers, so the game after it is compared with one that never
  called it. Ask the owner first about a tower built during free build and sold after it was turned off: it pays its whole
  price, which may be wanted or not, and the money rule has to know.

### `FakeEnemyMob` is one fake for every role

**Where:** `td.fixtures.FakeEnemyMob` (551 lines) implements all of `EnemyMob`. The seven tower tests, `ZoneRosterTest`
and `AerieEffectFrameBuilderTest` put it in an `EnemyRegistry` and land hits on it through `TowerHits`, which take the
whole mob, so it stays. The targeting tests use it only because `TargetSelector.selectFrom` and `TargetQuery.matching`
are typed on `EnemyMob`; the proc tests because `ProcPayload.run` is, and payloads reach `TowerHits.applyStacks`.
**Approach:** not in passing, and only if a second fake earns its lines: a selector reads position, path progress,
speed, rank, health and effects, so a generic bound (`<E extends EnemyTarget & HealthReadout & EffectStatus>` plus the
rank) or one named candidate interface, then a `FakeEnemyTarget` for the selector tests. `TargetQuery.matching` narrows
only with a generic `EnemyRegistry`, and `ProcPayload.run` only with `TowerHits` and the damage sink, which report kills
on the mob; leave both on `EnemyMob`.

### The towers' own tones are raw colours in their art

**Where:** `td.ui.tower`: some 190 `new Color(0x...)` constants in the `*Works`, `*Design` and `*Art` files (a lens's
green, a rune's ink, a flame's core), each named for its part in one file, against the rule that a colour is a row in
its role's table (`td.ui` `CLAUDE.md`). Only the wood and iron every family builds with are shared (`WorkMaterials`).
**Approach:** not mechanical, since each tone needs a role to be named: with the next look change of a family, move
its tones into rows of `TowerLooks` or `EffectLooks` by role (a lamp's colour, a cue's mark, a shot's core), and
share a row where two families already paint the same tone; render the art sheets after, which must not change.

### What takes most of the 2x paint

**Where:** `td.PerformanceHarness --shares` and `--draws` say it for any loadout. Nothing on a real board is over the budget
in play; these are the next to look at when a richer look needs room:
- enemies that burn, glow or carry a shield or a heal, each drawn anew per body and frame: the Warden walks with four Elite
  Brood Nurses that keep casting Mend and Ward on every drone round her;
- the Stormcaller's shock with its three live arcs a shocked enemy;
- shells, missiles and the Mortar's blasts, filled anew in every frame of play (while a boss's turn holds the game they
  are placed as pictures, `StillPictures`), a Nuke for 3 ms, 5 at worst;
- an Obelisk's shadows, 0.7 ms a typical frame for four.

In a crowd no game holds they are far over (2026-12-17, at 2x: `nukes`, up to 25 Nukes at once, 42.7 ms; `only=MORTAR` 31.9;
`zones` 25.5), accepted since nobody plays so many.
**Approach:** keep what does not change from frame to frame as a picture: a kept picture per glow, bubble and ring size,
the shock's arcs as pictures per still-pose body outline in a few sets (about a third off the Burst's shots), the path
marks into the ground's kept picture. Profile each with `--jfr` first. If play ever brings several Nukes at once, let all
but the newest few leave out their glows, coals and climbing puffs and paint the burnt disc alone once their wall has gone.

### The Landslide's turn is over the paint budget at 2x

**Where:** `td.PerformanceHarness boss=golem --full`, 2026-12-20: 12.1 ms of 8 in the typical frame (p50) while its turn
holds the game, its slowest within the limit. `LandslideLandArt.draw` takes 4.5 of them: the land rises and sinks in every
frame, so no picture of it can be kept. Its five fills take 2.6 ms, about half of it the blend and half the rasteriser
along the contours, and the line round them 1.7; finding the contours is 0.1. The Long Winter's turn is at 7.6 of 8, the
Warden's at 5.4. Not measured in full: the other bosses. The owner accepts it as it is (2026-12-20), so `OVER` on this
boss is no finding unless it grows.
**Approach:** an own filler that goes through the land row by row, each square of its height field between two contours in
one tone. Filling each band once saves 4 %, and painting it all into one picture that is blended once saves nothing.

### A boss's body costs 4 to 10 ms in the frame it first shows a heading

**Where:** `td.ui.being.BeingPictures`, `FirstSightAllowance.affords` (a paint that has spent nothing affords one first
sight of any size), `BeingPainter.paint`. At 2x, 2026-12-16: the Landslide 3.8 ms, the Pilgrimage 4.9, the Long Winter
5.3, the Blackout 9.5, the Citadel 9.7.
**Approach:** paint a body's masses into its picture over several paints, as the ground of a coming mood is laid; until
it is whole, the nearest heading stands in.

### Path marks and the ward line are blended every frame

**Where:** `td.ui.board.GroundMarkPainter.paintPathMarkers` (0.6 to 1.2 ms at 2x on a full board: a glow, a wake and a
stamp per mark) and `td.ui.tower.WardLineArt` (0.5 to 0.7 ms: the tiles the line crosses).
**Approach:** the marks' still part into the ground's kept picture, as the fields are. The ward line can't lie there:
tar would nearly hide it.

### A storm's gathering costs 2 ms in a held frame

**Where:** `td.ui.enemy.StormAura.gather`, the clouds that roll together over a Storm Twin as it turns: 2.2 ms mean at 2x
in the held frames of its turn, 3.9 at p99 (2026-12-20). The other bosses' waves cost 0.5 to 1.2 there, and a boss's
light, which is kept, 0.3 to 0.6.
**Approach:** its clouds grow and move every frame, so they are filled live, and see-through area costs by its area.
Opaque puffs, fewer of them, or each puff kept as a picture of its own (`StillPictures`) and only moved.

### A target query copies the roster

**Where:** `td.enemy.EnemyRoster.getEnemies` returns a fresh array to every `InRangeTargetQuery`: 11 % of what a tick
allocates on a full board.
**Approach:** the roster as one immutable list behind its `volatile`, replaced whole when a mob comes or goes, as
`TowerRoster.all` is; only if the tick's time needs it, since the tick has no allocation budget.

### A command queue would make the simulation a true single writer

Not a defect - an option, recorded with the condition that would make it worth taking.

Every mutation originating on the EDT (placing or selling a tower, buying an upgrade path or
downgrading one, loading a level, requesting a wave) currently reaches the simulation by one of three ad-hoc
routes: a volatile flag `doTick` consumes (`requestNextWave`), direct mutation under a stopped
loop (`loadLevel`), or direct mutation while the loop runs (tower placement). Each is
individually safe, but there are three of them, and the third is why `TowerStatPublisher`,
`Cell` and `GameWorld` all carry publication rules of their own. A downgrade already hands
what the tower holds for a removed node to the tick thread (`TowerUpgrades.takeRemoved`).

The second route is now genuinely guaranteed rather than best-effort: `GameLoop.stop()` joins
without bound and `LevelLifecycle.stopLoopThen` runs it off the EDT, so `loadLevel` provably has
no tick in flight. The third is the one a queue would still replace.

A single `ConcurrentLinkedQueue<Runnable>` drained at the top of `doTick` would replace all
three: the simulation thread becomes the only writer, most of the volatile markers become
unnecessary, and every mutation lands on a deterministic tick boundary.

- **Where:** `td.GameEngine.doTick`, `td.TowerPlacement`, `td.TowerDefense`'s listeners.
- **Why not yet:** buying a tower deducts credits and reports success synchronously, and the
  UI uses that answer immediately. Through a queue, click feedback waits for the next tick -
  up to 50ms at normal speed, and unbounded while paused, where the queue never drains. That
  needs optimistic UI or a second synchronous path for purchases, which puts two mechanisms
  back.
- **The trigger:** recording live play. Headless runs already replay exactly from an action log
  (`td.balance.ScriptedPlayer`), since they have one thread; a person's session cannot be recorded
  the same way while the EDT mutates the world directly. If recorded human sessions become a goal,
  this stops being indirection and starts being the feature - do it then, and not before.

### Carpet Bombing lays its shells on the level's lane, not on its target's course

Read from the code, not yet seen. A volley is laid along the level's lane nearest the target. An enemy already past a wall
as it falls keeps its old course, so where the two part the shells land on a shortcut it never takes. Every volley also
measures every lane again, though each `Lane` keeps its measured course.

- **Where:** `MortarAim.laidAlongThePath`, `PathLine.along`, the paths `TowerFactory` hands the Mortar.
- **Approach:** lay the volley along the target's own course, by a narrow query in pixels on `EnemyPosition` over
  `PathMotion.positionAfter(double)`; `PathLine` and the Mortar's paths may then go. Decide first what a volley does at a
  course's ends, across the pieces of a stitched one and with a mob's offset from its lane. A test on a lane and an enemy
  of its own: every shell lands on the course its target walks, also once the lane has changed under it. Where shells land
  moves the balance: `docs/BALANCE.md`, "Which run a change needs".

### The sheet of all families lacks a boss's turn, entrance and shield break

- **Where:** `.claude/skills/jtd-run/families.py` (`ROWS`), `PreviewBoard` (`record`).
- **Approach:** a `PreviewBoard` command that renders one still at a given moment of a boss's turn, then one cell for
  each moment.

### The hive's place is written into what every place shares

One place turns over in a scene, lights its village and has a mill, and the code all places and the board share holds its
rules. That costs nothing while no other place does any of it; a second one would have to edit each of these files.

**Where**: `PlaceStages`, which asks for the `COMB` motif to count the first act's rounds (so `PlaceStage.past` is there not how
many rounds are over) and to list what stands; `TurnTimes`, a public name for the times of the hive's one scene, read by
`PlacePainter.standing`, `PlaceFrameBuilder`, `LaneFrameBuilder` and `PathMarkerFrameBuilder.turning`, which runs the new marks out
from where the hive's first lane begins; `WindClock`, which asks `HiveMap.swarms`; `PlaceDraw`, some of whose components are
one place's (`left`, `faded`, `blown`, `scene`); `LandmarkKind`, one vocabulary for all places, so a second place that draws
landmarks would accept the hive's (`GroundMotif.drawsLandmarks` tells only whether, not which).
**Approach**: when a second place needs a turn, a wind or landmarks, and not before: the place answers for them itself, as it
answers `scenery()` now: which stages turn it and what of its rounds its ground tells, the times of its scene, whether the wind
blows, where the marks of its new roads run from, and which kinds of landmark it draws. What the frame build needs of that goes into
an AWT-free table by motif, since a frame builder names no `Place`; `TurnTimes` becomes the hive's row of it. What only one place
tells moves out of `PlaceDraw` into a part of its own, and `PlaceStage` names the count it holds for what it is.

### One name for two things

Six names mean one thing on a tower or as an effect and another on an enemy: Whiteout, Shatter, Frenzy, Bleed, Martyr and
En Garde. A player who has learned one reads the other wrong, and an enemy popup can show both.

**Where**: the titles in `TowerTerm`, `EffectKind`, `AbilityTerm` and `TraitTerm`.
**Approach**: rename the enemy's side of each pair, then let one test hold titles unique across the four enums, but for an
ability named after the effect it gives.

### The sound review page is full

It stands at 254.7 of its 256 MiB, so the next level's films do not fit, and the menu's theme with its way out into a level is heard in no moment:
the script `MenuIntoLevels` takes over three minutes. `review.py` ends with exit code 1 for it.

- **Where:** `docs/features/sound/tools/review.py`, `docs/features/sound/review/questions.json`.
- **Approach:** the films are 156 MiB of it and the clips 57: drop films of moments the owner has long judged, or cut the clips out of the films by
  their time in place of files of their own. Then a shorter way from the menu into two levels.

### A seeded play of `RenderPulseTest` runs out of its time in a fresh folder

`aSeededPlayWithAWholePulseAfterEveryTickEndsAsOneWithout` takes 0.9 s alone and took 6.5 s, over the 5 s every test has, in the first `mvn verify` of two
new worktrees (2026-12-29). The second build of each passed, so it looks like a cold start under the whole suite, which was not proved.

- **Where:** `src/test/java/td/RenderPulseTest.java`, `src/test/resources/junit-platform.properties`.
- **Approach:** find what the first run waits for; then a shorter play, or a time of its own for this test.

## Levels

### The late game is over-supplied: the order of work

A credit spent in the team of every tower holds 11 times at Tier IV what it holds bare (`towers.html`, Teams), while a
round's strength per credit it pays grows two to three times. So the last third of most levels is won with credits to
spare: the best play never needs 53% of what The Storm Ridge pays before its last round and 42% on
The Last Hour (`docs/TUNING.md`, "The levels played on these numbers"). The Amber Hive's new rounds wait for the long play (below). Two are not: Iron Crossing, whose late rounds were
retuned, and The Rift, which the players in code lose and the owner has won by hand. The towers' numbers and prices are settled by the final
pass, the team's climb with them: synergy is wanted and has no cap. What is left is in the levels.

- **Where:** the entries of this section; `docs/BALANCE.md` for the method.
- **Approach:** (1) the other levels, by hand in the wave panel or as Iron Crossing was done (`docs/TUNING.md`, "Iron
  Crossing's late rounds"), with their bosses and gates; (2) each level's lives. The towers stay as they are.

### The Amber Hive's rounds wait for the long play

They are tuned (`docs/TUNING.md`, "The Amber Hive's rounds") on defences drawn by lot and single rounds searched from saves. No player has played the
level through, in code or by hand, so three things are open: whether the best play clears it with no life lost, how much of its purse stays
unspent (rounds 11, 12 and 14 are held by what already stands), and how far the Grandmaster's 12 power is from what such a play holds. Players that
buy at random mostly lose at him: 4 of 200 won the level, against 24 on The Storm Ridge. All of it was measured before the river closed nine more
cells between hive and forest, five of them at the forest crossroads, whose cells reach every route, and before the city took three more south of its wall
(125 of 137 stay free).

- **Where:** `src/main/resources/td/level/amber-hive.waves`.
- **Approach:** `PlayCheck --level hive --players best`, then `BossCheck --level hive` for `knight` and `warden`. A leak in round 8: `tough50`. The
  Grandmaster's limit under 15: 10 power; far over: more. Much left before round 16: Elites in rounds 12 and 14, never more bodies.

### No level follows the room line to its end

Iron Crossing's rooms start under the line (0.8 to 1.0 through round 8), stand at 1.1 to 1.6 from round 10 to 14, but for the
Caldera's 0.31 in round 12, and end at 0.68; its Caldera stands at the most its best plays hold, so it waits for nothing. On the stored sheet of 2026-12-19 the others open at 1.2 to 1.3, near the line, and climb away from it: The Storm
Ridge to 3.9, The Last Hour to 2.5, The Rift to 2.1. The final pass's towers add about 3% to every room but the last ones: The
Rift 11 and 12 ask for more than the credits hold (`docs/TUNING.md`, "Waves"). Most bosses fall far
too easily: the best play still holds Thunder at 673 power and the Keeper at
295, each written at 100.

- **Where:** the wave files (`src/main/resources/td/level/*.waves`); `docs/BALANCE.md`, "The targets"; a boss's power is
  written in its round's script.
- **Approach:** after the steps above it in "the order of work". Per level, `WavePowerReport --levels <it>`: set the
  starting credits to about 1.4 times the first round's need, raise ranks in place of counts until room follows 1.4 down to
  1.0, drop the set pay the line no longer needs. Then the boss's power by `BossCheck`, and `PlayCheck --level <it>`. The
  Labyrinth pays while it runs and the players in code buy only between rounds: it is tuned by hand.

### One tower type alone wins two levels

A player who builds one type alone must lose (`docs/BALANCE.md`, "Whether the level is won"). On 2026-12-26, one seed, the
Burst alone cleared The Storm Ridge with no leak, and the Mortar alone survived The Last Hour with 1 leak of its 4 lives.

- **Where:** `storm-ridge.waves` and `last-hour.waves` in `src/main/resources/td/level/`; `docs/TUNING.md`, "The levels
  played on these numbers".
- **Approach:** with each level's retune, whose stronger late rounds may close it alone; what remains asks for what that
  tower answers badly (the Profiles table of `towers.html`). `PlayCheck --level <it> --players burst` (or `mortar`) checks it.

### How many lives a level gives is a pick

How hard a level should be is set: barely won by spending all it pays (`docs/BALANCE.md`, "Slack"). How many leaks it forgives
is not: 3 lives on Iron Crossing and The Rift, 4 on The Storm Ridge and The Last Hour, 5 on The Amber Hive and The Labyrinth,
none of them measured.

- **Where:** `STARTING_LIVES` in each `td.level.*Level`; `docs/BALANCE.md`, "What this does not settle".
- **Approach:** the owner sets them from play, after the level's retune.

### No check shows that a gate asks for its answer

`docs/BALANCE.md`, "The gates", says what each gate checks. The room only says that a gate is tight, not that the answer it
was written for is the one that passes it, nor that at least two builds do.

- **Where:** the gates' table; the notes above the gates in the wave files; `td.balance.RoundBench`.
- **Approach:** after a level's retune, `RoundBench` on its gates with a team that has the answer, the same team without it, and
  a second team that answers another way: the first and the last hold, the middle one leaks.

### Three Champions far over their old Boss are unplayed

Their ability lifts the Champion Glass Sentinel to 19.0 Walkers in `EnemyPowerReport` (its old Boss read 6.88; Tempered
hardens it with every crit it survives), the Templar to 6.31 (3.17) and the Bronze Bull to 6.38 (2.95). No built-in
wave sends one as a Champion, so the play check has not met them.

- **Where:** their Champion steps under `td.enemy` and `td.level`; `EnemyPowerReport --kinds <it>`.
- **Approach:** before a wave sends one, play that level with `PlayCheck` and trim the ability if the best effort
  leaks on it, the Glass Sentinel's first.

### The level-select screen fits six levels

The cards stand three in a row, so six levels fill two rows; a seventh would start a third, which leaves a card too little
height at the window's size for its preview, name, description and stats.

- **Where:** `td.ui.hud.PanelLevelSelect` (`CARDS_PER_ROW`), `td.ui.hud.LevelCard`, `td.ui.hud.WindowSize`
- **Approach:** past six, page the cards with `HudButton` arrows (and the digit keys moving the page), or switch to a
  list of one-line rows - preview thumbnail, name, stats - with the description in the hovered row only.

### The level card shows the credits and rounds read at startup

Starting credits written in the wave panel, and a round added in an editor, show on the menu's card only after the next
start of the game, while the level itself starts as its file says.

- **Where:** `td.ui.hud.PanelLevelSelect.buildCard`, over the levels `td.TowerDefense` reads of `BuiltInLevelCatalog` once
- **Approach:** have the menu ask `td.WaveSession` for each level as its file says now whenever it is shown, and build the
  two figures of a card anew.

### Only a level's waves are a file

A level's starting credits and rounds are read from its wave file (`docs/WAVE-SCRIPTS.md`, "Wave files"). Its paths, its
own enemies, its lives and its looks are still Java, so a level can't be added, nor a lane moved, without a code change
and a rebuild.

- **Where:** the `td.level.*Level` classes, `td.level.LevelWaveFiles.builtIn`, `td.level.WaveFileText`
- **Approach:** paths and lives first, as more kinds of line in the same file, read and patched by `WaveFileText` like the
  credits. A level's own enemies are abilities and mechanics in code; leave them there and let the file name them.

## Tower features

### Tower stats and modifiers wait for a node that uses them

Kept on purpose when the unused mechanics were deleted: each is a small seam a planned node would need. A dead-code
sweep finds them again; they stay until the node lands or the plan is dropped.

- **Where:**
  - `TowerStat.BUFF_DURATION` (read through `TowerStats.timedBuffLength`, by a status built with
    `TowerStatus.lengthenedByBuffs`): nothing changes it. Meant for a Beacon node that lengthens the timed buffs of
    the towers it lights, or a tower's own node.
  - `TowerStat.CHAIN_LOAD`, `PAYLOAD_LOAD`, `HEAVY_LOAD`, `NUKE_LOAD` and `PROJECTILE_SIZE`: the Mortar reads and
    shows them, and no node changes them. Meant for Mortar nodes that speed one kind of shell.
  - `ShieldPiercing` holds two values, so it is a yes or no: fold it into `AttackProfile` when that record next
    changes, unless a hit that pierces only sometimes is planned.
- **Approach:** a content decision per item, in the tower's retune: the node that uses it lands, or the item goes
  with the tests that alone reach it. The load stats and the buff duration then leave the sheet rows and
  `td/tower/CLAUDE.md` too.

### No tower denies heals or shields along a whole lane

No wave needs anti-sustain yet. On The Coil's rounds, The Amber Hive's until 2026-12-28 (8 seeds), the strong player brings no anti-sustain node to the Brood
Nurse waves 11, 12 and 15 and does not leak heavily on them, and removing other roles matters far more on the wave
where it does lose: denied anti-sustain it leaks heavily on wave 16 in 5 seeds of 8 against 4 with nothing denied,
and denied single-target, area or anti-physical in all 8. Those leaks are mostly Drones and the Warden, not Nurses.
This shows the waves can be beaten without it, not that denial is weak: those players never priced denial, and a free
Dead Zone Obelisk could not show a gain on waves that already hold. Both measures were taken with the retired balance
report.

The earlier measure on the old Curly Path, before the restoration rework: Dead Zone was on an enemy for about 140
enemy-ticks against 1,100 under heals, since it works only inside its field. Raw damage beat a
heal-heavy wave sooner than any of that time's answers. Today's are local (a field, a pool of tar) or work on the
enemies they hit; only the Nuke's Radiation reaches the whole board, and it caps regeneration alone.

- **Where:** the Obelisk's Hush (`HushMechanic`, Silence in its field), the Hexer's Backlash and Choking Hexes
  (`BacklashHex`, `ChokingHexesMechanic`), the Mortar's Tar Shell and Nuke (`ShellKind`: Wither, Dead Zone).
- **Approach:** decide first whether any wave should require it. If one should, a design pass: one answer that reaches
  a stretch of path wide enough to matter, then prove it on that wave with `PlayCheck` (`docs/BALANCE.md`). The wave
  has to pressure the best player, or the answer has nothing to improve. Iron Crossing and The Last Hour's Rewind are
  not measured.

### Balance the spells left out of the spells' balance

The towers' spells are measured and priced (`docs/TUNING.md`, "What a player spell adds, and its price"). Still first guesses:
the Rift's Morale and Breach, and The Amber Hive's four (`docs/TUNING.md`, "The Amber Hive's spells").

- **Where:** the constants of `MoraleSpell`, `BreachSpell`, `AmberSpell`, `HoneySpell`, `ArcherSpell` and `SplashSpell` (`td.spell`), and the
  `AMBERED` row of `EffectKind`.
- **Approach:** through `PlayCheck` on the Rift and on The Amber Hive.
- **Known already:** one Amber on the Grandmaster is worth more than a quarter of the purse. The Pond Splash is worth little, or a leak or two less than nothing, for a defence without area damage
  by the pond. Weigh it with its cast at the best moment: the house's own cast, at the first five enemies, comes far too early (`WORTH_ENEMIES`).

### Whether a long burn takes too much resilience is not judged

Scorch takes a burning enemy's resilience and Sicken a poisoned one's spirit, a point a stack, both down to the stat's floor while the pool
lasts. The towers were tuned with it, but no fight showed it apart: at the floor crit damage is up to double.

- **Where:** the stacks' rows in `EffectKind`, `td.effect.PoolBurner`.
- **Approach:** `BuildBench` with and without the stacks on a boss, where a pool burns longest.

### The tower report warns by rules older than the final pass

The final pass settled the towers by targets of its own (`docs/BALANCE.md`, "The final pass"), yet `towers.html` (sheet of
2026-12-27) still warns by older rules. `runaway` names the judged team at Tiers II and III, where a credit holds 2.4 times the
tier below, though synergy has no cap. Roles names 22 breaches: the Aerie is not the best buy against armor and plating
at any tier (12), the Aerie and the Burst pass the Sniper on one target at Tier 0 (2), and at bare and Tier 0 towers stand
under the Burst's floor or are far from equal to it (8).

- **Where:** `TowerJudge.RULES` and `TEAM_GROWTH`; `docs/BALANCE.md`, "Verdicts" and "The rules now".
- **Approach:** no tower changes for it. Drop or loosen `runaway`; the owner says which role rules still hold, the others leave
  `TowerJudge` and `docs/BALANCE.md`.

### The tiers' XP gates are first guesses

- **Where:** `UpgradeTier.standard()`.
- **Approach:** the gates and spread `TowerReport` prints for each tower, then the owner's play.

## Enemy features

### The bosses' ability numbers are only estimated

The heals and shields of the ranked enemies and the Warding affix are set as shares of the same rank's Walker (an
ally heal about 4% of it a second, a death heal about 40%, a cast or death shield about 30%) or of the enemy's own
health (a self-heal about a fifth a second, a panic shield a quarter), and weighed with `EnemyPowerReport`. What the
report cannot weigh is a boss's: one enemy alone on a test lane says little about a boss fight, and an idle heal
never fires against the rig, which never leaves an enemy alone.

- **Where:** `WardenEnemy` (its seal's term, shell and what it lets through, regrowth and feed, the Frenzy, the Drones
  and Nurses it calls), the Runner
  Champion's Recover in `RunnerEnemy`, the other unique enemies under `td.level`.
- **Approach:** `PlayCheck --level hive` on several seeds for the Warden encounter, reading the last round's leaks
  and how close the best effort comes; the dev panel's wave script box spawns it on demand.

### The Warden's health and price are picks

Its health is the sum of the three bodies it replaced, and its price a first guess; neither has been played.

- **Where:** `WardenEnemy.warden`.
- **Approach:** the owner sets both from play of The Amber Hive's last round, as for every boss's health.

### Only three levels send a type boss

The Ghost's boss ends the Rift's last round, the Magma's walks in Iron Crossing's twelfth and the Knight's ends The Amber Hive's first act. The other ten are reachable only from the dev panel, so how they meet a
round has not been played: one with an escort, one whose company gets through with lives to spare, two at once.

- **Where:** the wave files (`src/main/resources/td/level/*.waves`); the feature request's "Still open"
  (`docs/features/shipped/FEATURE-champion-rank-and-type-bosses.md`).
- **Approach:** the Relay's boss goes only to levels whose defences use Beacons; the owner picks the rest. Each placement gets a boss power of its own (`boss140 walker`, as
  `docs/WAVE-SCRIPTS.md` says), and its level is played again with `PlayCheck`.

### The type bosses' bounty, score and shares are guesses

Each boss's health at 100 is set from `BossBench` (`docs/BALANCE.md`), but its bounty, its score and the shares its
abilities give (the Skirmisher's shield for each point of agility too) are first guesses, and most of the thirteen
have not been played at that health.

- **Where:** each type's boss step in the `td.enemy` type (`thenBoss`, `withHealthAndPrice`).
- **Approach:** the owner plays each where a level sends it, or from the dev panel, and sets them by hand; a placement's
  power goes into its wave script (`BossCheck` gives its limit), never into the health at 100.

### Affix numbers are unbalanced placeholders

Every affix number (each stat affix's strongest value and how its tiers and the rank ladder share it, Huge's
health, speed and size, the Kinds' strengths and weaknesses, the health shares of Shielded and Rotting, the auras'
values per rank and reach, Enraged's top speed, Blinding's field, United's armor per ally) is a starting value. The
built-in waves were only kept near their old strength when the families came in, never balanced for the new rows.

- **Where:** the family enums beside `td.enemy.Affix` (`AuraAffix`, `TrickAffix`, `StatAffix`, `ProofAffix`,
  `KindAffix`): each row holds its numbers, a value for each rank where they grow with rank.
- **Approach:** tune the numbers and the affixed waves together with `EnemyPowerReport` and `WavePowerReport`.
