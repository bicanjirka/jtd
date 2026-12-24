# Known gaps, future work and feature ideas

All the work still open, in one place. The source carries no inline `TODO`; a gap is an entry here.

- **A known gap** is a section under its area with **Where** and **Approach**. Closing it deletes the entry.
- **A feature idea** is one line under "Feature ideas": what it is for and where it stands, with a link to its
  brainstorm or feature request once one exists. It leaves the list when its feature request ships.

## Feature ideas

- **Statistics per tower per node**: what each ability or node of a tower did over the level, in the tower panel and
  the end sheet of `docs/features/shipped/FEATURE-level-end.md`, so a player sees what a node is worth in their play. Needs a
  rule for who is credited with damage a node only raises (a crit, a debuff). Idea only.
- **Balance after the next-gen towers** (`docs/features/FEATURE-balance-after-next-gen-towers.md`): the second pass,
  played by the built towers: the game's absolute difficulty, the floor and ceiling in play, lives, the bosses.
  Request written; the towers are built.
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
  differ mostly by colour at 14 px, and every round of today's levels fits, so no "+6". The tooltip's grid of skulls could
  then go. The owner kept the skulls for now (2026-12-23). Idea only.
- **A round's enemies from the header's strip**: hovering the skull of the round in play or the next one shows its enemies
  as the Waves panel does, also while a tower is selected. Needs a popup that draws enemies. Idea only.
- **Names in a round with one crowded lane** (`RoundRows`): on a level of three lanes, a lane of seven kinds takes the
  names from the other two as well. No round sends that today; crowd lane by lane once one does. Idea only.
- **Pinning the round in play in the Waves panel**: a click on its count keeps that round shown, so its enemies' stats can
  be hovered. Today they are read by clicking an enemy on the board. Idea only.
- **A round's shared affix in the Waves panel**: the affix a round's enemies share, shown on its row. Idea only.
- **Affixes as kept overlays**: an affix as a small kept overlay placed on a per-pose anchor, so an affixed body costs
  its plain pictures plus one overlay. It would always lie on top of the body and breaks the rule that a new part goes
  into the kept picture, so it needs an ADR. Idea only.
- **Agility after Tier IV**: only the Sniper's and the Aerie's shots can still be dodged. Idea only.
- **A jammed Obelisk's shadow**: a jam does not touch the shadow, which follows the shared clock; decide whether it
  should hit weaker. Idea only.
- **Names for three free Tier IV nodes**: "Slow Fade", "Full Bars" and "Double Crack" are working names. Idea only.
- **The Aerie's Alarm beside Alarm Pheromone**: the tower's Alarm and the Drone's ability share a word; rename one if
  players mix them up. Idea only.
- **A frozen bonus for the Yeti's cold**: the Yeti's Breath hurts a frozen enemy no more, where the Mortar's frost
  ground hurts it three times as hard. Idea only.
- **Sound for the other five levels** (`docs/features/shipped/FEATURE-sound.md`, Q1): each level's own music, ambience
  and its boss's fight, as The Storm Ridge has them; what it costs is in `docs/plans/shipped/sound.md`, "What the next
  change costs". Idea only.
- **Sound that runs backwards, and music that grows as a boss's health falls** (the request's Q18): both come with The
  Last Hour. Idea only.
- **Music in the menu** (Q9): the menu is silent today. Idea only.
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
- **An order for the victory sound and a boss's end**, which can start together: if they clash to the ear, one figure
  more in `CueRule` ("waits for the end of") and its read in `CueAdmission`. Idea only.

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
- a Menhir, like the Obelisk's own stones, is gone at once when a wave ends or its Obelisk is sold;
- the Breach's return opens over the Rift's slate stones without parting them.

- **Where:** `MenhirArt` (cracks per seed, the wear steps); the domain's end of a stone, which no frame sees;
  the Breach's return hole in `td.ui` and the Rift's tear.
- **Approach:** a stone that ends gets a short sinking as a domain fact the frame reads, the same for the Obelisk's own
  stones (the owner left it for a later polish, 2026-12-22); the cracks vary by the stone's seed.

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
- Lightfall, Arc and Soul Hunt are weak at 1x while charging;
- Arc has two pictures: its node and pip show the Stormcaller's coil, its term two balls joined by lightning;
- Thunderstrike's pip is a bare bolt, its term and node a cloud with a bolt; Unchained's pip is three claws, its term and
  node a broken chain;
- Fourth Shot's node (three rounds and a spark) and its term (a round in a ring) are two pictures.

- **Where:** `SpellLooks`, `PerkPictograms` (`burst.arc`), `UpgradeTree.artNodeOf`, `TowerTermPictograms` (`tower.arc`).
- **Approach:** for Arc, give the node its own art, then cut the pip from it; the others only if the owner asks.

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

### The Shade is the one small enemy not round and smooth

The Haunting's small one is cut from its boss's faceted cloth: grey-green planes, no eyes, a blurred light in the hood
at Champion, beside beings that are round, smooth and faced. At 1x a Grunt is a pale chip with a dark hole. It draws no
affix on its body.

- **Where:** `td/ui/enemy/HauntingBeing.java` (`shade`), `HauntingShroud`.
- **Approach:** a small round hood with a trailing rag on the smooth hand, in the Haunting's pale green-greys, two pale
  eyes in the hood's dark that read at 1x, no halo, the ranks told by sleeves and rag as now; seats for a helm and a
  plate. The Haunting's own body stays faceted. By `jtd-visual-polish-of-enemy`, with its review rounds.

### An affix is told by its pip alone on the smallest bodies

At 1x the part an affix lays on a body is not read on these, and the pip over the enemy tells it:

- Iron: Mite, Raindrop, Ember, Salamander, Larva; a Grunt Hornet, Drone and Hive Guard;
- Armored: Mite, Raindrop, Mirror Image, Sandling, Raincloud; a Grunt Gale, Juggernaut and Drone; a Timekeeper walking
  down; a Golem Champion walking sideways;
- Exalted: Raindrop, Mirror Image, and hardly a Grunt Skirmisher;
- an Iron Templar Grunt loses its ivory to the helm and is told by its shield;
- seen from behind, a Champion Skirmisher's and a Champion Relay's plate jumps before the part they carry in one step of
  a turn;
- the Shade and the Regrowth's tail draw no affix at all.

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
  soot plate, husks, sand, stand; `GroundSignPainter`).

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
- on a slanting bend the mist shows a few stepped lumps.

- **Where:** `HauntingShroud.cowl` and `arms`, `HauntingMistArt`.
- **Approach:** the band round the dark painted with `sheet()` in place of `face()`, untried, looked at in every facing;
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

### Damage number density is on dev knobs until the live review

**Where:** `td.ui.number.DamageNumberKnob` and `DamageNumberTuning`, the dev panel's `DevNumbersSection`, and the
request's open questions Q7 and Q8 (`docs/features/FEATURE-floating-damage-numbers.md`). Every parameter of the
density rule, the size share and the least height on screen is a typed knob, so the requester can try each shape live.
**Approach:** after the review, the chosen shape's knobs become constants of the rule; the other knobs, the code only
they reach and its tests are deleted, with `DevNumbersSection` if nothing is left to tune. The request records the
outcome as decisions and moves to `shipped/`, and `docs/GAMEPLAY.md` says what Auto does in the player's words.

### No report measures dark things on dark ground

`docs/UI.md`, section 8, rule 8 says how a dark thing stays visible on a dark ground, but only the eye checks it.

**Where:** `LookChecks` reports the contrast of towers, enemies and chevrons on each level's floor; none of an effect, a
shot or a shadow, and nothing on the ground of a boss's phase (`GroundMoods`).
**Approach:** report `EffectLooks`' tones against every floor, and everything again on each phase's ground. Until then
judge on all six floors side by side and in a boss's darkest phase, at 1x and squinted: one floor hides every fault.

### Enemies on top of each other in a vertical file cannot be counted

**Where:** `td.ui.enemy`: small enemies packed on a lane that runs up or down the screen (late rounds of Iron Crossing). Their
chevrons fade and bars side by side step apart (`EnemyCrowdFrameBuilder`), but bodies and bars that lie over one another do not.
**Approach:** not more marks. Look first at how far apart a file walks on such a lane, or at showing one bar of several that
lie over each other at full strength and the rest fainter; judge at 1x in a late round.

### An enemy killed before it entered fades as a corpse

When a caller's death fells all it called, those of them still waiting to enter die too, and each is drawn fading where it
would have entered, though the player never saw it alive.

- **Where:** `EnemyFrameBuilder.body` (`td.ui.enemy`) asks `isDead()` before it asks `isInactive()`, and a body that dies
  waiting is no longer inactive.
- **Approach:** ask first whether it ever entered (`WalkReach.hasEntered()`, as `EnemySoundings` does) and draw nothing of
  one that has not; look at a boss's fall with its called bodies still waiting, on `PreviewBoard`.

## Architecture and correctness

The structural entries below are scheduled in `docs/quality/`, one document per module; an entry here says what
is wrong, the document says in which order it is paid.

### A balance test runs into its time limit when the build is busy

`BenchBuildsTest.everyNamedStrategyIsMeasuredAsABuildOwningEachOfItsNodes` takes about a second alone and passed its
five-second limit six times in one night: right after a clean compile, and whenever another build ran on the machine.
The build then fails on a test that proves nothing wrong.

- **Where:** `src/test/java/td/balance/BenchBuildsTest.java`.
- **Approach:** find what its first run waits for (the catalogue's first load, by the look of it) and load that once
  for the class, outside the case's limit; not a longer limit.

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
beside the running game, only in the preview with `line`. The first seconds of a run's first level decode every sound
it needs, about ten seconds of one core at the lowest priority, which nobody has timed in play.

- **Where:** `PerformanceHarness` and the budget in `CLAUDE.md`; the preview (`.claude/skills/jtd-sound`);
  `SoundThread`, `SampleLoader`.
- **Approach:** a limit for the two rows once a few boards have shown their spread, set by the owner. The preview
  stores its block figures as the harness stores its sheet, so a run says what moved. One play of a full round
  with sound on, then the log: the line of late blocks, and the collector's longest pause against the line's
  reserve. If a pause passes it, load what every level needs as the window opens.

### The header in a narrow window, and a tooltip over the sound panel

The window has a least height and no least width. Since the Sound button the header's right part is wider, so a
window made narrower loses its credits sooner than it did; at the width it opens with everything fits. And with
the sound panel open, the tooltip of the button left of Sound lies over the panel's left edge.

- **Where:** `PanelHeader`, `GameScreen` (`td.ui.hud`); `SoundSwitches`, `TooltipLayer`.
- **Approach:** a least width for the window, taken from what the header needs for the level with the most to
  show; or the header gives up its captions before its figures. The tooltip: open it on the side away from an open
  panel, or not at all while a panel that covers its place is open.

### The audio line stays open while nothing sounds

From the first level on the sound thread mixes a block and writes it to the line until the program ends: in the menu,
muted, and with another window in front, where it writes silence. The work is small. Not known: whether an open,
playing line keeps Windows from putting an idle machine to sleep, as a running audio stream usually does.

- **Where:** `SoundThread.run`, `RetryingOutput` (`td.sound.play`).
- **Approach:** first look: leave the game muted in the menu and read `powercfg /requests` from an administrator's
  shell. If the line is listed: once nothing has been heard for a while, close the line and write to the output
  that is there for a machine without one; open it again as sound is wanted. The desk and the music's clock run on.
  Opening takes a part of a second, so the first sound after a long silence would come late: weigh that.

### Decoded sound is never released

Every sound a run has asked for stays decoded in memory, the menu included: all that ships today comes to 91 MB, 67 MB
of it one level's music and weather. Each further level with its own music adds about as much, so the third passes
the 200 MB at which the plan asks the question again.

- **Where:** `SampleLoader`, `SoundBank`, `SampleSource` (`td.sound.play`, `td.sound.mix`).
- **Approach:** watch "MB in all" in the loader's log as levels get their sound. Past the mark: the source drops the
  music and weather of the place that is left as another loads, and forgets that they were asked for, so they load
  again on return.

### A Static discharge and a Soulbrand burst are not heard as such

Heard is only the stone, jump or bolt before them: a spirit flies home from every stone, so nothing the game keeps
tells a discharge or a brand's burst from a stone that landed.

- **Where:** `BurstPassive.discharge`, `BurstPassive.burstSoul`, `BurstSoundings`.
- **Approach:** keep a mark for each by `MomentMemory` (place, tick, which passive), hand it out through `BurstScene`,
  and list it as `tw.burst.arc` or `tw.burst.soul`; draw it too, or it is heard and not seen.

### A tower and an enemy are held whole, and answer for their parts

`Tower` and `EnemyMob` are cut into parts along the callers of each method, but most of the parts are taken by
nothing: what uses one holds the whole tower or mob. `ComposedTower` and `DefinedEnemyMob` mostly forward to the
parts they are made of, a method for each query, so every new question to a tower or a mob is a line in its
interface, a forward in its class and a method in its fake. Both classes stand at the limit of known types.

- **Where:** the parts nothing takes alone: of `Tower`, `TowerIdentity`, `TowerReach`, `UpgradeBuyer`,
  `TowerRefunds`, `SheetSource`, `TowerHindrance`, `TowerMoments`, `TowerTurn`, `TowerLifecycle`, `BuffReceiver`,
  `XpEarner`, `TowerRecordKeeper`, `DamageReadout`, `SpellHolder`; of `EnemyMob`, `PathProgress`,
  `TargetEligibility`, `HitTaker`, `HealthReadout`, `SelfSupport`, `GroundContact`, `TallyKeeper`, `CarryTaker`.
  `ComposedTower`, `DefinedEnemyMob`, `FakeEnemyMob`.
- **Approach:** a design job of its own, judged by what the next question to a tower or a mob touches
  (`docs/DESIGN.md` §1). Part by part: where its callers use only it, they take it (the awarder an `XpEarner`, the
  roster a `TowerLifecycle`, the engine a `TowerTurn`, the save a `TowerRecordKeeper`); where callers need many
  queries of one part the actor is made of, it hands that part out as a read-only view, as `GameWorld` hands out
  its collaborators (§3, "Fan-out and forwarding"), and the forwards go; a part still taken by nothing after that
  is folded back.

### Two tower kinds are put together by a factory, five by their own `of`

The Aerie and the Obelisk each got a factory when the tower class reached the limit of known types; the other
kinds put themselves together in `of`, as "Adding a tower" says, and most of them stand at that limit or just
under it. Where a kind is assembled now depends on which kind ran out of room first.

- **Where:** `AerieFactory`, `ObeliskFactory`; `of` in `BeaconTower`, `BurstTower`, `MortarTower`,
  `ScorcherTower`, `SniperTower`; `td/tower/CLAUDE.md` ("Adding a tower").
- **Approach:** one answer for all seven, before the next kind trips the count: either assembling a kind from its
  parts is a job of its own and every kind has its factory, or it is the kind's and the two factories go back.
  The checklist then says which.

### `PathMotion` keeps a carry as four fields of its own

A carry back along the course is a small state of its own (waiting to be taken up, carried, held or let go) kept
as four fields that must agree, beside the walk's own state, where a flight is one value.

- **Where:** `PathMotion` (`carryBack`, `holdUp`, `isCarried`, the carried step of `advance`).
- **Approach:** a carry is one value with its own transitions, held as the flight is (`docs/DESIGN.md` §7).

### `TowerDefense` has little room left

It is the composition root of the window, exempt from the limit of known types by name in `checkstyle.xml`, and
what is left in it is wiring; it stands a few statements under what a file may hold.

- **Where:** `td.TowerDefense`.
- **Approach:** a feature that wires anything more makes the cut first: the header's wiring is the block that can
  leave as a class of its own.

### Three tower painters each keep a being's art id their own way

**Where:** `WorkSprites.Kept`, `MenhirArt.Kept`, `CaptiveArt.Kept` in `td.ui.tower`: each maps a `Being` to its art id
by identity and empties the map when `BeingPictures.idsForgotten()` moves, in lines copied from one another.
**Approach:** `BeingPictures` answers a being's art id by identity itself and forgets them with its own, so the three
drop their maps; `BeingSprites.Kept`, which keys by pose, stays.

### `FakeEnemyMob` is one fake for every role

**Where:** `td.fixtures.FakeEnemyMob` (462 lines) implements all of `EnemyMob`. The seven tower tests, `ZoneRosterTest`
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

Findings from the architecture audits of 2026-09-17, highest-severity first. The threading
group and the external audit's critical/high/moderate findings have landed; what remains is
listed below.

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

### The kept drawings of beings are limited by their number, not their size

A long and varied session fills the memory with the beings behind the kept pictures. Random clicks in the real window held
11,556 of them after 38 minutes and 14,171 after 67, about 21 KB each, in a heap of 935 MB; no engine, tower or enemy piled
up. Every one is dropped at 32,768, which is near 690 MB and one frame that finds no picture. A look that never repeats
its beings was what the limit was made for; many looks, ranks, affixes and poses reach it honestly.

- **Where:** `BeingPictures.ARTS_EXPECTED`, `arts` and `artIds`; `BeingSprites.Kept.arts`; `TowerWorks.KEPT`.
- **Approach:** drop a being once no picture and no outline of it is kept, so the pictures' own budget limits both. Ids are
  never given twice, so a hole in `arts` is safe; the callers' `idsForgotten` then goes.

### A save made by hand right after a purchase holds a Mortar's old shells

Dev panel only, and read from the code, not yet seen. A node that changes what a Mortar loads is bought on the EDT, and
the magazine follows on the Mortar's next tick. A save pressed in between, as in a paused game, holds the new node beside
the old shells; the loaded game then draws the missing ones from its own luck, so it plays on with other shells than the
game saved (ADR 0021). A wave's own checkpoint is right: the towers are made ready before it is taken.

- **Where:** `DevSession.save`, which calls `GameEngine.save` on the EDT; `MortarMagazine.load`.
- **Approach:** the save by hand as a request the next tick or paused frame answers, with the towers made ready first and
  the text handed back to the EDT for writing. Never a draw on the EDT (ADR 0024).

### The sheet of all families lacks a boss's turn, entrance and shield break

- **Where:** `.claude/skills/jtd-run/families.py` (`ROWS`), `PreviewBoard` (`record`).
- **Approach:** a `PreviewBoard` command that renders one still at a given moment of a boss's turn, then one cell for
  each moment.

### One name for two things

Six names mean one thing on a tower or as an effect and another on an enemy: Whiteout, Shatter, Frenzy, Bleed, Martyr and
En Garde. A player who has learned one reads the other wrong, and an enemy popup can show both.

**Where**: the titles in `TowerTerm`, `EffectKind`, `AbilityTerm` and `TraitTerm`.
**Approach**: rename the enemy's side of each pair, then let one test hold titles unique across the four enums, but for an
ability named after the effect it gives.

## Levels

### The late game is over-supplied: the order of work

A credit spent in the team of every tower holds about twenty times at Tier III what it holds bare (`towers.html`,
Teams: 1.1, 1.9, 2.3, then 4.4 times from tier to tier), while a round's strength per credit it pays grows two to
three times. So the last third of every level is won with credits to spare: on Iron Crossing the play check's best
effort clears with no leak holding a third to a half of its credits from round 9 on. The entries below are the
parts; this is their order, each step read in `book.html` (Overview and Teams) before the next.

- **Where:** the entries "Tier III runs away in the team", "One of every tower beats every named team" and "Iron
  Crossing's rounds 8 to 15 pay several times what they ask" below; `docs/BALANCE.md` for the method.
- **Approach:** (1) bring Tier III's climb
  in the Teams table under the judge's bound, by the picks named there and by Tier II and III prices, in that
  order, and only then write prices with `TowerPriceWriter`; (2) rerun `EnemyPowerReport` with every rank's freeze
  drain; (3) retune Iron Crossing's rounds 8 to 15 to the room line and the play check's `idle`; (4) the other five
  levels; (5) the Tier IV trees' numbers, which the same tables judge with no change to the tools.

### Tier III runs away in the team

`towers.html` warns `runaway` for the judged team at Tier II (a credit holds 2.3 times the tier below) and Tier III
(4.4 times), and `cheap tier` for Tier III of every tower alone (1.3 to 1.7 times). The team's builds as the search
picked them are the Hexer, Ricochet, Dragon's Breath, Rich Mix and Deep Toll; putting any one back to its
cluster's first member costs the team a tenth to a third, and they multiply. Team shares warns `keystone` three
times: the team holds 42% without the Obelisk, 46% without the Burst and 48% without the Aerie. In the team the Hexer's Doom build
holds half again what the Stormcaller does on a stream and on a group alike, and twice on a boss; the user means
Doom as the answer to one strong enemy, so its worth on a group is the part to look at (Reckoning, Contagion, Twin
Hex spread it). The nerf retune kept each tower's top state near what it was and cut the early ones, which is what
steepened the climb.

- **Where:** the Tier II and III nodes of every `*Upgrades`; `TowerJudge.TEAM_GROWTH` and `STRONG` are the bounds;
  `StrategyTeams` for what the search may pick; the prices `TowerReport` suggests (`tower-prices.tsv`): about twice
  the written price for most Tier II and III nodes of the Sniper, Mortar and Scorcher, Hard Stones 10 to 50, Heavy
  Rounds 20 to 60, Golden Flame 20 to 40.
- **Approach:** first what the nodes do (Deep Toll with the Obelisk; how far a Doom spreads), each change read in
  the Teams table from one `TowerBench --towers <it> --teams` and `TowerReport`; then prices, shown to the user as a list
  of price, worth and suggestion before `TowerPriceWriter` writes them. A price moves cost only, so the team's
  "a credit holds" answers at once.

### One of every tower beats every named team

`towers.html`, Team strategies: a credit holds 2.75 Walkers in the team of all six, and 0.46 to 0.64 in control,
shred, burn and hex, and the six lead every scenario. Nothing favours a narrow team: the copy surcharge taxes a
second tower of a kind, never a sixth kind, and a tower earns the whole bounty of every enemy it reached as XP
however many towers reached it, so a wide defence opens its tiers as fast as a narrow one. At equal cost a narrow
team a tier ahead is already level with the wide one (hex at Tier III holds 418 for 685 credits, all six at Tier II
351 for 675).

- **Where:** `td.tower.ExperienceAwarder` (what a tower earns of a walk's bounty); the gates in
  `td.tower.upgrade.UpgradeTier`; `StrategyTeams` for the teams measured; the proof affixes for waves.
- **Approach:** ask the user first; the proposal is to share a walk's XP among the towers that reached it (each
  earns the bounty over the square root of their number, say), so a narrow defence reaches the next tier a round or
  two before a wide one, and what is built first matters. Then read Team strategies at the tier each team would have
  open by a given round, not all at the top. Fewer credits alone do not do it: under any budget the six still hold
  four times as much for a credit.

### Only Iron Crossing's opening follows the room line

Iron Crossing starts on 80 credits and its rounds 1 to 8 stand at rooms 1.2 to 1.6 on the team yardstick; the play
check's best effort clears the level with no leak. The other five levels were tuned against the paper reference
tower: they open at 1.3 to 2.6 and end at 2.4 to 7.3, and their bosses' rounds were never played by the check.

- **Where:** the wave scripts, starting credits and clear bonuses in `td.level.*Level` other than
  `IronCrossingLevel`; `WardenEnemy`, `StormTwinsEnemy`, `KeeperEnemy` and the other bosses' numbers.
- **Approach:** after the steps above it in "the order of work". Per level, `WavePowerReport --levels <it>` and the
  targets in `docs/BALANCE.md`: set the starting credits to about 1.4 times the first round's need, raise ranks in
  place of counts until room follows 1.4 down to 1.0, drop the clear bonuses the line no longer needs; then
  `PlayCheck --level <it>`.

### Iron Crossing's rounds 8 to 15 pay several times what they ask

On the team yardstick its rooms climb from 1.2 at round 8 to about 4 at round 15, and the play check's best effort
has 29% to 58% of everything paid unspent from round 7 on (1114 credits as the last round starts): once Tier II
opens a credit holds several times what it held, and the rounds grow by count, which pays for itself.

- **Where:** `IronCrossingLevel` rounds 8 to 15; the room line in `docs/BALANCE.md` ("The targets");
  `PlayJudge.slackVerdict` is the judge.
- **Approach:** after the towers and the ranks' freeze drains above, which move every round's need. Harder for the same
  pay: rank (Veteran to Elite) and affixes (`stubborn50`, `unstoppable`, `armored50`, `warding`) in place of counts.
  Loop `WavePowerReport --levels iron`, then `PlayCheck --players best`, until room follows the line, the best
  effort still clears with no leak and its `idle` column stays under about 0.1 from round 8 on and under 0.05 at
  the last round. Then the full `PlayCheck`: bare towers and every single tower must still lose.

### Three Champions far over their old Boss are unplayed

Their ability lifts the Champion Glass Sentinel to 19.0 Walkers in `EnemyPowerReport` (its old Boss read 6.88; Tempered
hardens it with every crit it survives), the Templar to 6.31 (3.17) and the Bronze Bull to 6.38 (2.95). No built-in
wave sends one as a Champion, so the play check has not met them.

- **Where:** their Champion steps under `td.enemy` and `td.level`; `EnemyPowerReport --kinds <it>`.
- **Approach:** before a wave sends one, play that level with `PlayCheck` and trim the ability if the best effort
  leaks on it, the Glass Sentinel's first.

### The level-select screen fits six levels

Every card sits in one row, because a second row leaves a card too little height at the menu's size for its preview,
name, description and stats; a seventh level would make each card too narrow for its stats.

- **Where:** `td.ui.hud.PanelLevelSelect` (`CARDS_PER_ROW`), `td.TowerDefense` (`MENU_WIDTH`, `MENU_HEIGHT`)
- **Approach:** past six, page the row with `HudButton` arrows (and the digit keys moving the page), or switch to a
  list of one-line rows - preview thumbnail, name, stats - with the description in the hovered row only.

### Only a Java-code level catalog exists

`LevelCatalog` is the abstraction levels are meant to be sourced through, but `BuiltInLevelCatalog` (levels defined as
Java code, e.g. `LevelDefinition` constants built from a hand-authored `List<Point>` of corners) is the only
implementation. There is no way to add or edit a level without a code change and a rebuild.

- **Where:** `td.level.LevelCatalog`, `td.level.BuiltInLevelCatalog`
- **Approach:** add a `FileLevelCatalog implements LevelCatalog` that parses level files (format TBD — JSON is the
  obvious choice given `LevelDefinition`'s shape) from a resources or config directory into `LevelDefinition`s. A
  malformed level file should throw `td.util.GameStartupException`, which `Main` already catches as the one
  fatal-startup boundary, rather than adding a second error-handling path.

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

No wave needs anti-sustain yet. On The Amber Hive (8 seeds) the strong player brings no anti-sustain node to the Brood
Nurse waves 11, 12 and 15 and does not leak heavily on them, and removing other roles matters far more on the wave
where it does lose: denied anti-sustain it leaks heavily on wave 16 in 5 seeds of 8 against 4 with nothing denied,
and denied single-target, area or anti-physical in all 8. Those leaks are mostly Drones and the Warden, not Nurses.
This shows the waves can be beaten without it, not that denial is weak: those players never priced denial, and a free
Dead Zone Obelisk could not show a gain on waves that already hold. Both measures were taken with the retired balance
report.

The earlier measure on the old Curly Path, before the restoration rework: Dead Zone was on an enemy for about 140
enemy-ticks against 1,100 under heals, since it works only inside its field. The answers are either local (a field) or
hit-by-hit (EMP, Nullifier), and raw damage beat a heal-heavy wave sooner than any of them.

- **Where:** `ObeliskTower`'s Hush (`HushMechanic`, Silence in its field), the Hexer's Blight and
  Backlash, `CauterizeMechanic`, `EmpPayload`, the Nullifier.
- **Approach:** decide first whether any wave should require it. If one should, a design pass: one answer that reaches
  a stretch of path wide enough to matter, then prove it on that wave with `PlayCheck` (`docs/BALANCE.md`). The wave
  has to pressure the best player, or the answer has nothing to improve. Iron Crossing and The Last Hour's Rewind are
  not measured.

### Upgrade-tree node numbers are unbalanced placeholders

Every tower's `UpgradeNode`s carry real prices and stat bonuses, but none of them have been played
against actual waves. Prices are each node's own; the stat bonuses still follow the placeholder rule of the
first trees (an unquantified "+X" in the source doc became +25%, an unquantified crit bonus +10%). The tiers' XP
(`UpgradeTier.standard()`) is a first guess, not checked against play.
Feature 7's balance pass sets the final numbers.

- **Where:** `UpgradeTier.standard()`, and the `private static final UpgradeNode` constants in every
  leaf under `td.tower` (`SniperTower`/`BurstTower`/`ObeliskTower`/`MortarTower`/`AerieTower`/
  `ScorcherTower`/`BeaconTower`).
- **Approach:** play each of the built-in levels with every node bought at least once, and adjust price and stat-bonus
  values until each node feels like a meaningful, roughly-comparable-in-power choice rather than
  a strictly-better-or-worse one. No code or architecture change needed — every number here is already a named
  constant, not embedded in logic. `TowerBench` and `TowerReport` (each node's worth, fair price and verdict) and the
  dev panel (`README.md`) make this cheap to actually do.

### A tower's bars miss a charge its mechanic replaces

`AbilityBars` reads the charges again only when the tower's mechanics change; Unchained makes a new charge when its captive
is switched, so `earn` and `fillAbilityBars` fill the one it had before. Nothing in play earns through them for a Scorcher, so
the game is right, but the preview's `bars` and the `states` sheet's "spells full" row show a Scorcher's Strain empty.

- **Where:** `AbilityBars.charges`, `UnchainedMechanic.serve`.
- **Approach:** keep one charge in Unchained and start it over when the captive changes, or key the cache on the charges too.

### The Info pane's Targets value runs into its label

A Headhunter's "Elites, Champions and Bosses first" starts right after "Targets" without a space and breaks onto a line of its own.

- **Where:** the stat rows of the tower's Info pane.
- **Approach:** a shorter value ("Elites and above first"), or a row of full width for a value that does not fit its column.

### The Mortar's, Scorcher's and zones' numbers are unbalanced placeholders

The Mortar's prices, damage, cooldowns, radii and node bonuses come from
`FEATURE-ground-zones-mortar-and-cinder.md`, and the numbers that doc leaves open were chosen to be
plausible, not tuned: a zone's radius, length and pulse (twice a second), tar's 40% slow and poison
pulse, frost's chill and the 2 s before it freezes, fallout's Sickened stacks, each shell kind's own points
past a Normal and the Heavy's, how much a Heavy's bleed does, the magazine's weights, each shell kind's flight speed, a
Volley's gap, reload and spacing, and the nuke's flash. Nothing has been played against waves, and the Mortar's slow shell is untested against fast
enemies.

The Scorcher's numbers are tuned on the tower bench (`shipped/FEATURE-scorcher-oil.md`) and not played since it runs on
oil; its prices sit under their worth on purpose, and Thermal Shock and how fast a full tank comes back between
packs are what the bench does not show. Weighed on paper only: the pool rule every burn, poison and Soulfire
follows (100 fuel in 4 s, pulses four times a second) and the fuel the Mortar's ground and the Blight now give,
each set to what one application dealt under the old decaying rule.

- **Where:** the `private static final` constants in `MortarTower`, `ScorcherTower`, `td.zone.Zone`,
  `td.zone.ZoneEffects`, `td.tower.mortar.ShellKind` and the mechanics under `td.tower.mortar` and
  `td.tower.scorcher`.
- **Approach:** tune through play or the balance pipeline with the other placeholder entries. The zone roster
  has no cap; `td.PerformanceHarness zones` (Mortars with Barrage, Napalm and Flare) peaks at
  95 zones and sits at about a fifth of the tick budget, so a cap is not needed yet. Re-run it after raising
  a zone's lifetime or radius.

### Balance the player spells

Every number of the player spells is a starting guess: the new spells' costs, what charges them, their reach, time and
strength (Air Strike, Lightfall, Menhir and its Tithe), the Rift's Morale and Breach, and the snap and reach the
handed-over spells gained. Two things moved the old spells' measured worth a little: the towers no longer cast for
themselves in play, so the benches measure them cast by the house caster just before the towers' turns under the
playtest rule, and a spell's bar no longer banks past its cost.

- **Where:** `docs/plans/shipped/player-spells/values.md` lists each number, its source and the constant it lives in.
- **Approach:** a tower's spell through `BuildBench` and `TowerBench`, as `docs/BALANCE.md`, "Which run a change needs",
  says for a spell's number; the Rift's two through `PlayCheck` on the Rift. Weigh what the bench cannot: the player's
  aim, against the house caster's.

### The Daemon's and the Yeti's Unchained add little to a team

Their casts' numbers are first guesses, for the Scorcher's retune. Measured on the full Tier IV build (2026-12-20), Unchained
adds 9 % to a team's mixed wave with the Daemon, 3 % with the Yeti and 12 % with the Dragon; alone it doubles the Daemon. The
Daemon's hunt stops a few enemies where its older circle stopped a crowd, and the whole build is 15 % weaker in a team for it.

- **Where:** the constants of `SoulHunt`, `Whiteout` and `DragonFlight` in `td.tower.scorcher`.
- **Approach:** a wider or longer landing Daze for the hunt, a storm that starts wider for the Yeti. Measure with `BuildBench`
  and `--each-node` on `full:4`, `full:4:scorcher.dragons_breath` and `full:4:scorcher.yetis_breath`: a build spelled out node
  by node always gets the Daemon, the first captive Unchained accepts.

### Effect and specialization numbers are unbalanced placeholders

Every number the effect-interactions and specialization work introduced was chosen to be plausible,
not tuned: vulnerable (+15% per stack, cap 3), the Blight's poison fuel (a share of the tower's damage) and the half-second
stack interval of burning and poisoned, revealed (3 s from Wide Band, 2 s from Resonant Field II),
Momentum's cooldown cut and 5 s, the shatter and explosion share and radius, shrapnel's ring width and
share, Warding Field's 10% chance, and Long Reach II's scaling. Scorch's resilience loss (-1 per stack) and Sicken's spirit loss (-1 per stack) build to 200 stacks, enough to take
either stat to its floor from any enemy. They hold while a pool is active, then lose a stack per second
(`Effect.FADE_STEP_TICKS`). A burning enemy earns 2 stacks per second, so steady burning floors its resilience in
under two minutes.

- Crack and Singe take a flat 5 points of plating or insulation a stack (their `EffectKind` rows), starting values.
- **Where:** the named constants in `td.effect.ActiveEffects`, `td.effect.PoolBurner` and each tower.
- **Approach:** tune through play or the balance pipeline with the other placeholder entries; decide
  whether a long burn's resilience loss (crit damage up to double at the floor) is too strong.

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
  and how close the best effort comes; the dev panel's wave script box spawns it on demand. Separately, the Mortar
  alone survives The Amber Hive on some seeds (seed 2, before and after this tuning), which the play check's rule
  forbids.

### The Warden's health and price are picks

Its health is the sum of the three bodies it replaced, and its price a first guess; neither has been played.

- **Where:** `WardenEnemy.warden`.
- **Approach:** the owner sets both from play of The Amber Hive's last round, as for every boss's health.

### Only one level sends a type boss

The Ghost's boss ends the Rift's last round. The other twelve are reachable only from the dev panel, so how they meet a
round has not been played: one with an escort, one whose company gets through with lives to spare, two at once.

- **Where:** the wave scripts of the levels under `td.level`; the feature request's "Still open"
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

### Critical-damage numbers are unbalanced placeholders

Every tower crits for x1.5 (`AttackProfile.DEFAULT_CRIT_MULTIPLIER`), the next-gen Sniper too: its crits
come from Steady Aim's stacks and its tree (Rifling, Keen Eye, Deadeye, the Fourth Shot), whose numbers are
the feature request's paper values and were never measured in play.

- **Where:** `AttackProfile.DEFAULT_CRIT_MULTIPLIER` and the Sniper's constants and nodes in `SniperTower`.
- **Approach:** in the bundle's final balancing, measure each Sniper build with `TowerBench --towers sniper`; every number
  here is a named constant.
