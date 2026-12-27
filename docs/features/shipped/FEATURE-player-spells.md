# Feature Request: Player Spells

Status: implemented. Spells for the other levels are the next steps; balance is open in `TODO.md`, "Balance the player
spells".

## Summary

Put spells in the player's hands. Today the player decides only what to build and which nodes to buy; once a wave
runs, everything that happens is the towers' choice. Player spells are buttons beside the towers that the player
charges, aims and casts on the board, in the spirit of other tower-defense games and with aiming taken from League of
Legends. They come from two places, the level being played and the towers on the board, and look and play the same
whichever place they come from.

The feature is built in steps, like the boss feature was, and iterated through design, balance, level lore and looks.
The first step lays the ground every later spell stands on; the spells themselves grow over later steps.

## Current state (what exists today)

- **Towers already have spells, and cast them themselves** (`docs/GAMEPLAY.md`, "Spells"). Each spell has a bar of
  five units that the tower's own work fills, and the tower picks its target. A bar starts each wave with one unit, a
  Burst's full with Full Bars; the Aerie's bar is kept from wave to wave and in a save (ADR 0051). A spell's own hits
  charge no bar, but for two of the Burst's.
- **The spells this feature hands to the player:** the Sniper's Long Shot (Tier IV, Patience from hits), the
  Stormcaller's Storm Cloud and the Hexer's Effigy (Tier IV, Sparks and Souls), the Scorcher's Unchained (Tier IV,
  Strain from fuel poured; the captive decides the spell: the Daemon's Soul Hunt, the Dragon's flight, the Yeti's
  Whiteout) and the Aerie's stone (Tier IV, freezes and its Alarm: Moonstone's Eagles, Bloodstone's Ice Shockwave).
- **Spells that stay the towers' own:** the Sniper's Snap Shot (Tier III) and the Burst's spells from Tier I (Arc,
  hexes, Shockwave, Thunderstrike and the rest).
- **How the handed-over spells pick today.** Long Shot aims at the healthiest enemy in sight anywhere (alive and not
  hidden) and holds the rifle silent 2 s while it aims; a Freeze, or the enemy dying or hiding, breaks the aim and keeps
  the charge. The Storm Cloud forms over the thickest crowd, follows one enemy and stays where that enemy fell; a Burst
  holds one cloud and its bar waits full meanwhile. Effigy skips an enemy already bound; Eagles never take a Boss and
  skip an enemy already carried. Each single-enemy spell takes only an enemy its tower may see.
- **Every tower spell is one Tier IV node outside any cluster,** some behind the tower's defining choice (Storm Cloud
  and Effigy behind their fork, Unchained behind a captive, the stones behind a gem), Long Shot behind nothing.
- **The Mortar, the Obelisk and the Beacon have no spell.** Their Tier IV today: the Mortar doubles its Crack free and
  holds Fusion or Rich Mix and Fire for Effect (behind Flare); the Obelisk has Slow Fade free and holds Knell or Deep
  Toll (behind a rune) and Yesterday (behind the Sundial), which runs by itself every 7th turn of the shadow; the
  Beacon has Longer Afterglow free and holds Prism and Watchman. The Beacon never attacks; its light Reveals, lights
  towers and lets less jam through, by its nodes.
- **The Mortar's shells:** Normal and Heavy always, a Payload (Napalm, Tar or Cryo) and Flares when bought. Its
  magazine is build state a save keeps (ADR 0024). Fire for Effect: a Flare that lands calls the magazine's next 3
  shells onto it with no reload.
- **The Obelisk's Toll:** a rune strikes at every 5th stack of Toll an enemy takes, whatever gives it and also past
  full Toll.
- **Names already taken:** the Mortar's Flares and Carpet Bombing (a Tier III loading choice); the Obelisk's Knell (a
  Tier IV node); `Breach` in the code (a lane's wall brought down) and `BREACH` as a balance verdict
  (`docs/BALANCE.md`); the Keeper's Stasis, which makes it take *less* damage.
- **Keys** (`docs/GAMEPLAY.md`): `q`–`u` pick a tower to build, in the toolbar's order Sniper, Burst, Mortar, Scorcher,
  Aerie, Obelisk, Beacon; `0`–`4` buy the selected tower's tier singles (the numeral strip's foot shows the digit);
  `d` `f` `g` set the speed; `1`–`9` start a level on the menu only. Keys act on press. A click on a moving enemy,
  a hidden one too, selects it. A right-click acts only in the Upgrades panel; nothing on the board is dragged.
- **The toolbar** holds the seven tower buttons, each with its key on a chip; the smallest board is 9×9.
- **The Rift** (17×15, 12 waves per lane, 3 lives): wave 8 is the Monolith's round, which it walks alone; the last
  round is the Ghost's boss, which is Airborne. Its return lane starts at the top edge, not at the tear.
- **Waves and saves:** a wave starts from its save and ends clean (ADR 0021); `z` restarts the last wave sent as it
  was sent. A frozen or blacked-out tower starts nothing (ADR 0043). After the outcome towers stand down (ADR 0052).
- **A boss's turn holds the loop** (ADR 0045, 0047, 0049): no tick runs while frames still do.
- **The balance pipeline** (`docs/BALANCE.md`): `PlayCheck`'s players act only before a round, and stored plays hold
  purchases; the towers' own spell targeting plays their spells in the benches.
- **Priority** exists: the Beacon's Spotlight gives one enemy in its light Priority, and every tower that picks one
  target takes it first.
- **`TODO.md`** lists this as a feature idea, now pointing here; its focus mark (click an enemy and every single-target
  tower takes it first) became the Tether's enemy side.

## What this feature adds

### Spells, as the player sees them

- **A spell is a fixed, defined thing**, not a system of parts like enemies' abilities. Every spell's numbers can be
  tuned for balance.
- **Two sources, one look:**
  - **Level spells.** Every level has at least one, and the aim is two: a *basic* one the player starts with and an
    *advanced* one earned during the level, hard-won, so the player feels progress. Both are tied to the level's lore.
  - **Tower spells.** The eleven in the table below, one per tower type, with a variant per fork, captive or stone.
    Every other tower spell keeps casting itself.
  - The player sees no difference between the two, except where a spell comes from.
- **Charging.** A spell charges over time, over waves, or by something that happens in play. A spell can also be a
  stock: a number of uses earned once and spent, never earned again. Every spell's state is kept in a save, and `z`
  puts it back as the wave was sent.
- **Casting is always the player's.** A ready spell does nothing until the player casts it.
- **Spells are cast only while a wave runs.** What a spell left on the board (a stone, a light, a cloud) ends with the
  wave. No cast after the outcome.

### The spell bar and keys

- Spell buttons sit in the toolbar left of the tower buttons; the gap between the spell group and the tower group is
  the same as the space at the toolbar's right end.
- **One button per source:** one per level spell, one per tower type. A tower type's button stands for all its
  variants and shows the variant of the tower that would cast next. At most nine buttons.
- **Keys are fixed by kind,** the same on every level: `1` and `2` the level's basic and advanced spells, `3`–`9`
  the towers in toolbar order (Sniper, Burst, Mortar, Scorcher, Aerie, Obelisk, Beacon). Each button shows its key on a
  chip.
- **Buttons stand in order of first appearance**, the level's spells first (the advanced one greyed until earned).
  The order holds for the whole level and in the save; a button whose last tower is sold stays as a greyed slot.
- **Other keys move:** tier buys from `0`–`4` to `a` `s` `d` `f` `g`; speeds from `d` `f` `g` to `h` `j` `k`. A click
  on a tier's numeral strip still buys as before.
- **The button shows how many charges are ready:** one per ready tower of its type.
- **On the board**, a tower that holds a ready charge is marked as such.

### Aiming

Shapes:

1. **Global:** hits every enemy, or every tower; no aim. Any press casts.
2. **Circle:** placed anywhere on the board.
3. **Line:** either from a fixed point (such as the casting tower) toward the cursor, or drawn freely: press where it
   starts and drag the direction. Lines differ in length.
4. **Single unit**, a tower or an enemy: in aiming, the unit under the cursor is highlighted or labelled so the player
   can tell crowded units apart.
5. **On the path:** the cursor snaps to the nearest path cell and nowhere else; the aim shows what the spell would
   touch, every lane on that cell included.

Input:

- **Tap** a spell's key (press and release quickly): a single-unit spell casts at once on the selected unit if it is a
  valid target; otherwise, and for every other shape, the spell goes into aiming.
- **Hold** the key: aiming, whatever is selected; **releasing the key casts** where the cursor is.
- In aiming, a click casts. **A click on a spell button** goes into aiming.
- **Which tower casts:** a selected ready tower of the type first, then the others in the order they charged. While
  aiming, the casting tower is highlighted and the aim takes its shape and variant (the Dragon's line from that tower,
  the Nuke's mark, the rune on the stone). **Pressing the spell key again while aiming moves to the next ready tower**
  of the type, whatever its variant; this works in aiming entered by a tap or a click, since a held key casts on
  release.
- A key or button of a spell that is not ready does nothing; the button flashes.
- A cast where there is no valid target (off the board, an invalid unit, off the path) is cancelled and spends
  nothing; the aim shows such a spot in red beforehand.
- A casting click does not change the selection.
- `Esc` and a right-click cancel aiming. A spell key cancels a tower being placed; a tower key cancels aiming.
- **Aiming and casting work while paused and during a boss's turn;** the cast lands on the first tick after.
- A tower that is frozen or blacked out, or whose spell is still at work (an aim, a cloud, a loose captive), cannot
  cast, and its charge is not counted as ready.
- Every shape needs a new aiming look on the board.

### Tower spells: what changes

- A tower holding a ready charge no longer casts it itself; its own targeting for that spell leaves play.
- **One charge per tower.** A tower charges its spell by its own work, as today; once the spell is ready it stops
  charging until the player casts it. Bars start a wave as today (one unit, full with Full Bars, the Aerie's kept), and
  a charge still held when a wave ends is lost, but the Aerie's.
- A spell's own hits charge no bar, the new spells' included.
- Tower spells reach anywhere on the board, but where a row says otherwise.
- **A single-enemy spell takes only what its tower could aim at today;** what made a target invalid today still does.
- **A tower spell grows with the nodes its tower owns** (the rune on the Menhir, the Beacon's light, the Mortar's
  shells).

| Tower | Spell | Aim | Notes |
|---|---|---|---|
| Sniper | Long Shot | one enemy in sight anywhere | the aim, its 2 s and what breaks it stay |
| Stormcaller | Storm Cloud | circle, anywhere | takes the enemy nearest the cast point, within a tunable distance, follows it and stays where it falls; with none near, it stands where it was cast |
| Hexer | Effigy | one enemy, anywhere | |
| Scorcher, Daemon | Soul Hunt | one enemy | |
| Scorcher, Dragon | the Dragon's flight | line through the casting tower toward the cursor | the aim shows its whole path |
| Scorcher, Yeti | Whiteout | circle | |
| Aerie, Moonstone | Eagles | one enemy near its exit, never a Boss | "near" is a tunable distance in cells along the path; the stretch it reaches lights up while aiming |
| Aerie, Bloodstone | Ice Shockwave | none: the ring grows from the tower over the whole board | the player picks only when |
| Mortar | Air Strike (new) | line, drawn freely | below |
| Obelisk | Menhir (new) | on the path | below |
| Beacon | Lightfall (new) | circle, anywhere | below |

### The new tower spells

Each is one Tier IV node outside any cluster, behind no other node, at the same gate as every Tier IV node.

**Air Strike (Mortar).** Charged by shells that land on an enemy. A plane flies the line the player draws and drops
its shells, visibly, from where the line starts, about 2 cells apart; it has a look of its own.

- The strike draws its own shells by the magazine's rules (the same odds, Big Bore and Heavy Rack included); the
  magazine is untouched.
- **Plain:** 3 shells, in the order drawn.
- **With Rich Mix:** one shell of each kind the Mortar has unlocked, in this order: Flare, Payload, Normal, Heavy.
- **With Fusion:** one Nuke, where the player pressed; the drag only turns the plane.
- **With Fire for Effect:** a Flare the strike drops calls it, wherever it lands, past the Mortar's range; the aim
  marks where that Flare will land.

**Menhir (Obelisk).** Charged by the Toll the Obelisk gives. A stone like the Obelisk's own falls from the sky onto a
path cell, its rune glowing on it.

- Enemies under it are pushed back behind it and Dazed for a moment; enemies already past it walk on.
- It blocks the path: every enemy that reaches it stops, and the crowd gathers behind it, spread loosely within about
  two cells, not stacked on one point. Flying enemies pass over it; invisible ones are blocked.
- The crowd waiting at it gains Toll as in an Obelisk's field, so the rune strikes at every fifth stack as today.
- It lasts a set time, and enemies at it wear it down: ordinary ranks barely, Champions hard (several, or one for
  long, break it early), and a Boss breaks it in a short time, so a boss is held only a moment.
- When it ends, early or not, everyone near it takes a burst of Toll stacks (tunable, five to start); past full Toll
  they still count, so on a stone with a rune that rune strikes once.
- Two stones may stand on one lane, one behind the other.
- On the board it cracks, chips and flickers as it wears.

**Lightfall (Beacon).** Charged by the hits of the towers in the Beacon's light. The Beacon's light, thrown anywhere for
a few seconds: inside it everything the Beacon's light does by the nodes it owns works (Lit towers, Reveal, Prism,
less jam). As it lands it clears jam from the towers it lights once, by as much as the owned nodes allow (a Beacon
without the jam nodes only lessens it).

### The Rift's spells

- **Basic, Tether** (since 2026-12-23 Morale: Daze, Priority and Reveal on an enemy, Haste on a tower): a thread of the rift, cast on one enemy or one tower (the single-unit shape). A stock: the level
  starts with one stack, each wave won adds one, and at most two are held; a stack past two is lost.
  - **On an enemy** (a hidden one too; it can be clicked): for a short time it is Dazed, has Priority, so every tower
    that picks one target and has it in range aims at it first, and is Revealed and cannot hide or dodge. The Daze
    follows the enemy's own immunities; Priority and the Reveal always hold, on a Boss too, so the last boss cannot
    hide from it.
  - **On a tower:** Frenzy, for about three times as long as the hold on an enemy.
  - The hold and the Frenzy's time are tunable.
- **Advanced, the Breach:** unlocked once wave 8 is won. A circle placed anywhere. The floor of the rift cracks open into
  another dimension and pulls inward like a black hole. Every enemy inside leaves the board at once and can no longer
  be shot or hit; shots already flying at it are lost, as at a target that hides. In a short animation each turns,
  shrinks and falls to the middle, then reappears at the start of its own path, as a teleport: it keeps its health and
  every effect. It takes Champions and invisible enemies; never a Boss and never a flying enemy (so not the Ghost's
  boss). It can be cast once per wave and refreshes after each wave won.

### Ideas for later level spells

Five seconds of Frenzy on every tower; a slowing zone; a curse over an area, an affliction under which an enemy that
dies explodes and hurts those around it; stat debuffs (armor, magic resist and others); a stasis in which an enemy
cannot move and takes double damage for a while (the opposite of the Keeper's Stasis).

### Out of scope for now

- Spells for levels other than the Rift.
- Moonstone's Eagles aimed at a stretch of path; they stay on one enemy.
- Snap Shot and the Burst's other spells as player spells.
- An autocast for the player.

## Interconnections

- **Tier IV** (`docs/features/shipped/FEATURE-tier-four.md`) brought the tower spells this feature hands to the player,
  and promised that Tier IV spreads power without adding any; the three new spells add some.
- **Bosses** (`docs/features/shipped/FEATURE-champion-rank-and-type-bosses.md`): the Breach, the Menhir, Eagles and the Tether treat
  bosses apart, and a boss's turn holds the loop.
- **Balance after the next-gen towers** (`docs/features/shipped/FEATURE-balance-after-next-gen-towers.md`): every tower spell's
  worth changes once the player chooses when and where.
- **Board clarity** (`docs/features/shipped/FEATURE-board-clarity.md`): aiming looks, ready-charge markers, the Menhir and the
  plane are new things on the board. The Charge gauge already lights a ready spell's pip (hidden by `b`).

## Constraints and open risks

- **The engine is headless:** what a spell does, when it may be cast and what it may target are game rules, not UI.
  A cast from the player is a request the next tick consumes (`CLAUDE.md`, "Threading").
- **The balance pipeline needs a player that casts.** A cast in the middle of a round is a new kind of input for
  `PlayCheck` and for stored plays. Only the six handed-over spells have targeting today; the Air Strike, the Menhir,
  Lightfall, the Breach and the Tether have none, and the player's rules (reach anywhere, held charges, Eagles' "near") differ
  from the towers' own.
- **Stopping enemies is new.** Nothing today blocks a path. How enemies queue and spread behind the Menhir, and how
  enemies that react to standing still or to being stopped behave (hunkering, sprinting, casts that move them, lane
  changes), is for planning.
- **Removing enemies mid-path is new** (the Breach): shots, zones, effects that follow an enemy, wave end and
  "furthest along" targeting all meet an enemy that leaves and comes back.
- **Strength.** Blocking the path and resetting enemies are the strongest effects a tower-defense game has; the
  Menhir's time and wear, the Breach's once a wave and the Fusion strike's Nuke (whose flash irradiates the whole
  board) need a price to match. A spell charged by time rewards stalling a wave's last enemy.
- **Room:** up to nine spell buttons and seven tower buttons share the toolbar of the 9×9 board.
- **Hidden information:** aiming and the highlight under the cursor show nothing the player may not know.
- **Performance budget:** aiming looks and markers are per-frame work; a held crowd is a dense board.
- **The upgrade and speed keys change** for every player who learned them, and old habits now cost: `d` `f` `g` buy
  tiers and `1`–`4` cast, where a Global spell fires on any press.

## Decisions made

- No general ability system; spells are one defined set with tunable numbers.
- Level spells and tower spells look and play the same; each level aims for two, basic and advanced, the advanced one
  earned in play.
- A player spell is one of the eleven in the table; every other tower spell casts itself as today.
- Casts only while a wave runs; what a spell left ends with the wave; casts while paused and during a boss's turn land
  on the next tick.
- One charge per tower, no cap; bars start a wave as today; a held charge ends with the wave, but the Aerie's.
- One button per tower type, keys fixed by kind (`1` `2` level, `3`–`9` towers), buttons in order of first appearance.
- Tier buys on `a`–`g`, speeds on `h` `j` `k`.
- Tap casts on a valid selection, hold aims and release casts, a button click aims; the spell key again cycles the
  caster; a cast never changes the selection; an invalid cast is cancelled and costs nothing.
- The towers' current spell targeting stays only as the balance pipeline's caster.
- The Air Strike, Menhir and Lightfall as described, each a free-standing Tier IV node.
- The Rift's Tether and Breach as described; the Breach keeps its name despite `td.path.Breach`.
- Sequencing: step 1, the spell bar, keys, aiming and markers, with the existing tower spells moved to the player;
  step 2, the Rift's two spells; step 3, the Air Strike, the Menhir and Lightfall; then one level at a time.

## Questions answered while building

The plan's questions (`docs/plans/shipped/player-spells/questions.md`) answered these:

- Spells for every other level: a later step, one level at a time.
- Menhir: refused where its crowd's 2 cells would reach back past a lane's start, allowed up to the last cell. It stops
  a walk only; whatever is born past it, shoved, thrown, carried or flown lands where it lands and walks on. It stops
  whoever walks into it from either side, so on a lane turned over the crowd waits on the side it came from. Its
  Obelisk sold, it falls at once, without its burst.
- Breach: nothing ticks on an enemy while it is away; everything goes on as it returns.
- The bench's caster plays every spell by fixed rules at its own aim, under the playtest rule; in play only the player
  casts.
