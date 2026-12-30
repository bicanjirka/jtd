# Playing jTD

How the game plays: controls, towers and their upgrade trees, enemies and the effects on them. The tables of
towers, enemies and levels are in [`CONTENT.md`](CONTENT.md); what a wave script can write is in
[`WAVE-SCRIPTS.md`](WAVE-SCRIPTS.md).

## A level

The game opens on a level-select screen. Pick a level to start it; each level brings its own
board size, path, wave list, starting credits and starting lives. A level may be played in acts, as The Amber Hive is: each act has
roads of its own, and a road opens with its first round and stays open to the act's end, so roads change only between rounds. No tower
stands on a road of any act, open or not, nor where something of the place stands or lies.

While nothing is selected the side panel shows the rules in short; what it says is written in `RulesSheetText`, so a change to a
rule here is checked there too.

Buy a tower from the toolbar (or with its key, `q`–`u`), then click a buildable
cell to place it; hovering a toolbar button opens a tooltip of the tower, and the side panel shows
it in full while you place it. The click that builds a tower selects it, as does clicking a placed
tower later: the side panel shows its stats and its own upgrade
tree — five tiers, drawn whole as rows climbing from the bottom.
Start each round yourself when you are ready — rounds do not auto-advance. Between rounds the towers sleep: barrels hang,
lights are low, birds perch. As a round starts they wake, a ripple across the board, and they fall asleep again as it
ends, so a glance tells whether a round runs.

Every kill pays its bounty, and some rounds pay a bonus, scored alike, once they are cleared with no enemy leaked. The
Waves panel marks a round's bounty and bonus (`24+5`), and the cash icon flashes when the bonus pays. Hover that mark, or a
round's skull in the Rounds popup, for what each one means. A level's last round pays no cash for its kills, since
nothing is left to buy; they still score.

The bonus comes from what a level sets a round to pay in all when no enemy leaks:

- **Set to more than the enemies it sends are worth:** each pays its price, and the rest is the bonus.
- **Set to less:** those enemies share it out, so two of a kind may pay a credit apart, and there is no bonus.
- **Either way,** what the fight brings pays nothing, be it a brood, a call, a copy or a fallen enemy raised again. What an
  enemy turns into pays what that enemy would have.
- **Not set:** every kill pays its price, what the fight brings too, and there is no bonus.

XP and score go by the full price whatever a round is set to pay. A tower's bounty bonus, which no node gives today, would
pay on top.

The kill or leak that ends a level settles its result; what moves on after it changes nothing, and nothing more is built,
upgraded or sold. A won level plays its last death out at normal speed before the results come, and where the win turns the
level's place over, that too; `Space` brings them at once. A lost level pauses itself under the results, and may be played on
at any speed: the enemies act on, the towers are silent.

The results sheet shows the level as it stood when it was decided: score, lives, cash, rounds held and rounds with no
leak; what the towers of each type did, sold ones included, and the standing tower that dealt the most, with a small map
of where it stands; the Bosses met, how long each took to kill and what it scored; the physical, magic and true share of
the damage; the biggest hit and the biggest blast. A retried wave counts once, from its last try. `Esc` lifts the sheet
off the board and brings it back, as the Results button does; a click beside it selects a tower.

## Controls

Every button that has a key shows it on a chip in its top-left corner.

| Key                             | Action                                                                                               |
|---------------------------------|------------------------------------------------------------------------------------------------------|
| `q` `w` `e` `r` `t` `y` `u`     | Select tower 1–7 for placement                                                                       |
| `1`–`9` in play                 | Take the spell on that key of the spell bar: tap it, or hold it and let go where it is cast (see Spells) |
| `Esc`                           | Put a spell down; cancel tower placement; cancel a question; with nothing to cancel, open the menu   |
| `Esc` once the level is over    | Lift the results sheet or bring it back                                                              |
| `a` `s` `d` `f` `g`             | Buy the selected tower's tier 0 to IV singles (nodes in no cluster) it can afford, left to right     |
| `Space` or `P`                  | Pause, or play on at the last speed; while a round waits, send it; right after that, nothing for a moment, so a double press does not pause; while a boss holds the game still, skip that; in a won level, skip to the results |
| `h` `j` `k`                     | Normal, fast, super fast speed; each also sends the next round if it is waiting; not in a won level    |
| `Delete`                        | Sell the selected tower                                                                              |
| `m`                             | To the level select (asks to confirm mid-level)                                                      |
| `z`                             | Restart the last round sent, back to how it was sent (asks to confirm mid-level)                      |
| `x`                             | Restart the level from its first round (asks to confirm mid-level)                                    |
| `Enter`                         | Confirm a question                                                                                   |
| `n`                             | Damage numbers: Off, Auto, All, and round again                                                      |
| `b`                             | Bars and gauges: On, Selected, Off (the belts at enemies' feet and the gauges at towers')       |
| `v`                             | Sound off, or on again                                                                               |
| `1`–`9` on the level select     | Start that level                                                                                     |
| `Ctrl`+`Shift`+`D`              | With Dev on: open or close the dev panel (playtesting controls; hold `Alt` to see their keys)        |
| `Ctrl`+`Shift`+`W`              | With Dev on: open or close the wave panel (the level's rounds, to read and edit)                     |

**Dev** is the switch "Developer tools" at the foot of the settings, off until it is turned on, and kept. It can be switched in a
level too: a round already out is then not measured. With it off nothing of a developer's tools is seen and none of their keys answers. With it on two more icons at the foot of the bar left of the board
open the same two panels; towers and upgrades sell for all they cost; and `z` and `x` restart without asking. Turning it
off ends every cheat.

In a field of the wave panel `Enter` applies what is typed and gives the keys back to the board, and `Esc` drops it. Leaving
the field applies it too, and so does whatever else would lose it, such as sending the round.

**Jump here** in the wave panel makes a later round the next: the towers stay, the cash becomes what a player could have had
by then less what the towers cost, never below 0, and every tower has at least the earlier rounds' XP from then on. Morale
gains a cast for each round skipped, one that was out included, up to the most it can hold. Lives and score stay as they are.
The break left is kept, and a round that is out ends with no result. **Go back** instead puts back the towers, the cash and
the spells the round was last sent with; a later round played before offers both.

Mouse: move to preview placement, click to place or to select a placed tower. With a spell in hand, a click casts it
and a right-click puts it down. In the Upgrades panel,
hovering a node shows what it does and what a click would do; a click buys it with every node it
needs first, in one payment or not at all, and a right-click on an owned node downgrades it (after a
confirmation, unless all of it refunds in full) with every node that depends on it. Between waves, a click on a
cluster's other member switches to it, after a confirmation when the switch carries or sells anything. A click on an open tier's numeral strip, whose foot shows its letter key, does
what that key does: it buys, left to right, each of the tier's nodes in no cluster that is on offer and affordable. Click a moving enemy, invisible ones too (when not placing a
tower), to inspect it: the side panel shows its live health, stats, effects, traits and casts, updating even while paused,
and keeps a "Killed" or "Leaked" line after it's gone until your next click. With a Beacon's Spotlight that click also points the enemy out:
four corners mark it, in the light or not, until you click another enemy or empty ground.

The Waves panel shows the next round, the one to prepare for: each kind of enemy with its rank badge, count, name and
affixes, a sentence about it where a lane sends one or two kinds, and in a round of too many kinds only the count and the
signs the board shows. Once the last round is sent, it shows that one. Hovering an enemy in it opens a tooltip of the stats
that enemy type spawns with. While a round is in play the panel counts its enemies left, those still to enter included;
pointing at that count shows what the round sent until the pointer leaves it. It has a row for each lane that sends enemies
in that round, and none for a road still closed.

While a round waits, the header's first button says Send and sends it, as `Space` does, at the speed that is underlined. With a
tower selected its upgrades cover the Waves panel: pointing at Send then shows the next round's enemies in a popup, and so does
pointing at the skull of the next round or of the one in play, at any time.

A level can turn halfway: its rounds then stand in two acts, with roads of their own. A thin line between two skulls in the
header marks the turn, the Rounds popup lists each act's rounds under its name, and the Waves panel's title names the act of the
round it shows. While the place turns over between the two, a fast game runs at normal speed; the next round, once sent, cuts that short.

## Towers and upgrades

A tower whose inner state matters wears a gauge along the front edge of its footing, the exact count of what its art
shows as mood, and only while it has something to tell:

- **Tally**, the Sniper's Steady Aim stacks: strokes in gates of five, the stack that fades next dimming as its wait
  runs out. At low zoom, and wherever the strokes would be wider than a gauge may be, a pip per full five and a stroke
  per stack past it; never digits.
- **Charge**, the spells of any tower that has them: a pip each, in its spell's colour with its
  mark, a small cut of its tile on the spell bar (a Scorcher's is its captive's) or, where it casts itself, of its node's
  picture, its rim filling as its bar fills or its cooldown runs down; once ready it is all alight and edged white, until it casts. A
  player's spell that is ready always shows; while none is, the pips hide as long as every spell is ready and no enemy is in
  range. An Aerie's Release has a pip of its own in front of them, its rim
  filling with the freezes toward it, all alight once the next freeze sets it off.
- **Nest**, the Aerie's missiles: an upright crystal a place, the next to leave first, each in its missile's colour,
  the empty ones hollow, alike on every Aerie, and the next to load filling from its foot in the colour of the missile it will hold. More than
  seven places run on in a second row, the pips beside it. Hidden while the nest is full, no enemy is in range, it has
  no spell and no freeze counts toward a Release.
- **Rounds**, a Sniper's shots up to its Fourth: a cartridge a shot, brass once fired, the last in its round's colour
  (red, silver or orange) and lit, edged white, while it is next. They stand with its spells in a row over its Tally.
- **Queue**, the Mortar's whole magazine in firing order, the shells the next firing loads first and larger, each in
  its kind's colour; shown while it holds any shell but a Normal. At low zoom the queued shells are dots.
- **Fill**, the Scorcher's tank: a bar as full as its tank. Hidden while the tank is full and no enemy is in range. The
  Info pane's bar, named for the fuel it burns, says how much it holds of how much and marks off what the next second
  takes or brings.
- **Notches**, an Obelisk's days toward Yesterday: a notch a day, the full ones lit, every one lit while its sun runs
  backward.

A Beacon without Lightfall and an Obelisk with neither Yesterday nor Menhir wear none.

An Aerie's spire is dark until a tier waits; its point burns white while the next freeze sets off a Release, and at Tier
IV the window up its spire lights while its Alarm sounds. Between waves its birds circle it; in a fight they sit on it,
two high on the spire and the rest on the footing, and they take wing while it lets go a Release, casts its spell or
sounds its Alarm.

A Beacon's light shows on the footing of every tower it reaches: a warm edge along its front, closed all the way round
where Sanctuary shelters it. From Tier I a ring of panes round its lantern lights one for each other kind of tower in
its light, the kinds Kinship counts; with Prism each burns in the colour of the mark it carries from that kind. A gold
star stands over the tower Mentor teaches.

In the Info pane, what the selected tower or enemy holds or fills is one gauge each: its face, its name, and to the
line's end its bar, whose words say where it stands, an empty one's too. A tower shows Steady Aim's stacks and the Aerie's Nest as a cell per
place (each missile in its kind's face, the stack that fades next dimming, the next missile filling its place), the
Scorcher's tank, the Mortar's Magazine as its shells, whose name opens each kind's share of the shots, and every
spell it casts itself as its bar (the Sniper's Patience, a Burst fork's Sparks or Souls), lit once a cast is in, and the
spell the player casts as the seconds left of its cooldown, or that it is ready. An enemy shows each spell it takes
time to cast: how long until it is due, how far it is wound up, or that it is spent.

What a tower has done stands last in its info pane, unless it deals no damage: its kills, the damage it dealt with its
share of all the damage dealt in the level, its biggest single hit and its biggest blast with how many enemies that caught,
the last once it has landed one.

A tower's info pane shows Range, then how it deals damage: a hit tower its Physical or Magic damage (/hit), Fire
rate (/s, or `every 3.4 s` for a tower whose own rate is under one a second, whatever speeds it up; an up arrow is always
faster and the hover gives both) and DPS (/target: damage times fire rate times the average crit, before the target's defences), the Scorcher its
Flame (/s) and Stream fuel (what one stream of a full tank pours into an enemy), the Obelisk its damage a second, a placed tower its Wave DPS (what it really
dealt this wave, over the span from its first damage to its last, once that span reaches a second); then every other stat its base or its
upgrades take off its default (Crit damage whenever it can crit), what a Beacon gives, and how far each
counting upgrade is (Silver Round 3 / 4). What only passes over the tower
changes a row, never which rows there are, and a stat that says how large a gauge is stands in that gauge's hover.
A changed value has an arrow for which way it moved, and is red only when that is worse; hovering a row says what
the stat does and what made it. An upgrade's hover shows each change and what the row it moves would become
(`Fire rate +25% 1.3 → 1.6 /s`, `Fire rate +25% every 3.4 → 2.8 s`).

The shop and the board call the towers Sniper, Burst, Mortar, Scorcher, Aerie, Obelisk and Beacon
(keys `q` `w` `e` `r` `t` `y` `u`, in that order). A Burst that forks is called a Stormcaller or a Hexer.

An attack-speed bonus adds to the attacks a second, so +100% is twice as fast; bonuses add up, and a Jamming enemy
takes 30% away and shrinks range by 0.6 cells, up to 50% and a whole cell from a Champion. The rate need not be a whole number of ticks: a tower remembers
what is left over, so +10% on the Obelisk, which hits every tick, gives 22 hits in 20 ticks and a second hit in
the tick the fractions add up. No tower runs more than ten times faster than its
base, or slower than a quarter of it.

The price is the first copy's: each copy of a tower already on the board makes the next one cost
25% more than the one before it (compounding: the 10th copy costs about 7.5 times the first), and the
shop shows the current price. Selling refunds three quarters of what the tower
and its upgrades cost, or all of it with Dev on.

Every tower, the Beacon included, has its own upgrade tree of five tiers, shown in place of the
wave preview once the tower is selected. A tier opens with XP alone (Tier I at 60, Tier II at 120, Tier III at 200,
Tier IV at 350), the same on every level;
every tower an enemy reached earns its bounty as XP when its walk ends,
killed or leaked (a Beacon earns with the towers it lights). Once a tier is open its upgrades cost only credits, and
every tier gives the tower stats, a perk or a mechanic of its own, free from the moment its XP opens it and never
refunded: its tier node, first in the tier's row and drawn as an octagon marked with what it gives, which no click buys
or sells. Tier 0's is the tower's signature, held from the moment it is built: the Sniper's Steady Aim, the Burst's
Splash, the Mortar's Heavy shells, the Scorcher's Oil, the Aerie's Freeze, the Obelisk's Drag and the Beacon's Lantern. In a
tier an upgrade stands alone, follows one it needs (in the same tier or the one below), or belongs to a cluster:
one framed set of which a tower keeps one active, switched for free between waves. A switch carries each owned
follow-up of the old one to its counterpart behind the new one, a member of the follow-up's own cluster, for free
along the whole chain, and sells back the rest of what came after the old one. The Burst's Stormcaller or Hexer is a
Tier I cluster like any other, and its pick makes it a Stormcaller or a Hexer; switching sides later works only
between waves and sells those of the old side's upgrades it does not carry. A downgrade takes a node back with everything that needs it, refunds three quarters of what
they cost (selling afterwards pays what selling would have) and reopens the choices they made. Upgrade
prices are multiples of the tower's price. A tower stands taller on a wider, richer footing with each tier it has open,
and Tier IV, no taller, thicker (an Obelisk's stone taller once more), with a lit ring in its footing; when a tier opens, the tower dips squat, rises past
its height and settles, raising dust. A green arrow over a tower says it can buy an upgrade now. The Upgrades panel shows the tower's XP on
its title line, each tier as a band with its numeral, and under a locked tier's band a line filling with the XP
toward its gate. The Info pane shows the tier it has reached and, first of its bars, its XP toward the next. It shows a tier's free stats apart from the tower's base, as it shows an upgrade's.
A tower that picks one target takes, in order: an enemy with Priority, frozen or not, one about to leak (most of the way along its
path), one that taunts, then its own choice.
A round node changes a number, a square one adds an ability and an octagon is a tier's free node; where a tree holds two builds, one leans left and
the other right. Where the builds are the two members of a cluster (the Burst's Stormcaller and Hexer), their
nodes share slots: a slot shows the picked side's node, the hovered side's while you hover one, and a dashed `?`
before either is picked. The members of a cluster that follows another may stand so too, one slot each: a follow-up
shows only once the member it follows is picked (the Scorcher's captives' nodes). A tier's numeral stands in
the tier band's strip; a numeral in a node's corner is its step in its line of nodes, from the second on. A tower in the Spells & Towers panel is drawn as a node is, its price on the tag at its foot. A small badge on a node's corner stands for a need more than a tier below. Selecting a Beacon marks every
tower in its light with a small gold diamond.

```mermaid
flowchart BT
    t0[Tier 0<br/>the tower's signature, free] -->|XP 60| t1[Tier I]
    t1 -->|XP 120| t2[Tier II]
    t2 -->|XP 200| t3[Tier III]
    t3 -->|XP 350| t4[Tier IV<br/>spells and finishers]
```

### Spells

Some nodes bring a spell, cast beside the tower's own attack, which only a spell that takes aim holds silent meanwhile.
What a tower casts itself (the Sniper's Snap Shot, a Burst fork's Arc, Shockwave, Thunderstrike and hexes) has a bar of
five units, and the tower's work fills all its bars at once: the Sniper's hits as Patience, the Burst's damage as Sparks
or Souls. Such a spell casts once its bar holds its cost and it has a target. A bar starts every round with one unit, or
full with Full Bars. With Feedback a crit of an Arc earns Sparks, and the Static an Arc's jumps and a Storm Cloud's bolts
leave earns Sparks when it discharges.

What the player casts has a cooldown, and the tower never casts it by itself. Every round starts half way through it, so a short
round sees the spell too; after a cast the whole of it runs. It
runs down by itself while there is an enemy on the board, its tower iced over or not, and the tower's work takes time off:

| Spell | Cooldown | What takes time off |
|---|---|---|
| Long Shot | 20 s | each bullet of the Sniper's that hits, a hop, a Snap Shot and its own too: 0.1 s, a critical one 0.2 s |
| Storm Cloud, Effigy | 30 s | each spark or soul that lands at the tower: 0.1 s, whatever it carries |
| Air Strike | 25 s | each Normal shell that lands, a Flare too, whoever sent it: 0.4 s |
| Soul Hunt, Whiteout, Dragon's Flight | 25 s, 25 s, 35 s | each second of flame the Scorcher streams: 0.3 s |
| Eagles, Ice Shockwave | 60 s, 35 s | each enemy the Aerie's missiles freeze: 0.1 s |
| Lightfall | 35 s | each tower in the Beacon's own light, itself too: 1 s, taken once as the cooldown starts |
| Menhir | 60 s | each day of the sundial (5 s) on which an enemy stood in the Obelisk's field: 1 s, as the next begins |

A switch of a Scorcher's captive or of an Aerie's stone starts the new spell's cooldown whole while a round
is out, as does a spell bought then. A
Scorcher sets one captive loose at a time, and an Aerie casts again only once its eagles are home or its ring has
crossed the board. A ring still growing as the round ends rolls on, but strikes nobody and holds up no cast. A spell
already cast goes on while its tower is frozen.

The Beacon's Lightfall, cast on a circle anywhere, throws the Beacon's light there for 5 s: every tower in it is Lit, and every enemy in it takes what the
Beacon's light gives by the nodes it owns (Reveal, the Spotlight, Daylight or Glare, Prism's marks), but its Watchman
and its Lessons, which stay with the Beacon. As it lands, every jamming or blinding field over a tower it lights does
from then on only the share of the jam its light lets through (none with Sanctuary). It casts again only once that
light is out, and the wave's end puts it out. While its Beacon is frozen or dark, the light it threw gives nothing, as
its own light gives nothing, and its time runs on.

The Mortar's Air Strike, cast at a spot, sends a plane over it the way the pointer was moving as it came there, smoothed over about
a cell, so a shake of the hand doesn't turn it; a line dragged from the spot, a cell long or more, sets the way instead. A pointer that
has not moved a cell on the board yet has no way, and the plane comes straight in from the edge nearest the spot. The plane flies at 8 cells a second and drops a Normal, a Heavy and a Normal, evenly over 4 cells with their middle on
the spot, and leaves the magazine as it was; near an edge they move along the way so that all land on the board. With
Rich Mix it drops 4 shells over the same 4 cells: Normal, Heavy, Normal, Heavy, the first Normal a Flare and the second
its payload once the Mortar owns them. With Fusion it drops one Nuke, on the spot. Each shell falls 0.6 s and lands as one of the
Mortar's own, with its stats as the strike was cast; a strike's Flare that lands calls its Normal shells onto itself with
Fire for Effect, wherever it lies. It casts again only once the plane is gone; the plane flies on while its Mortar is
frozen, and the wave's end calls it off.

The Obelisk's Menhir, cast on a path, drops a stone like the
Obelisk's onto the lane, half a cell round, standing on every lane it touches: at the point of the path nearest the pointer, within
2 cells of it. It may not stand so near a
lane's start that the 2 cells behind it would reach past it, nor touch another stone, falling or down: there it takes the nearest
free spot of the path instead. Two stones on one lane are fine. It
is down 0.5 s after the cast, and until then everyone walks on under it. Every enemy it
lands on that others may move is shoved back to just outside it and Dazed for 1 s; a Boss is neither, and walks out.
While it stands no enemy walks into it, from either side: the crowd waits behind it, each at its own place within 2
cells, in the order they came. Only a walk is stopped: an enemy that flies, is carried, Airborne, shoved, thrown or
born past it goes where it goes. The crowd gains Toll as the Obelisk's field would give it, and the Obelisk's rune
strikes them as it strikes those in its field, but they take none of the field's damage or drag. They wear the stone:
an enemy below a Champion barely, a Champion hard, a Boss in a second. It stands 8 s from its landing, or until it is worn through, and
as it ends everyone within 2 cells of it gains 5 Toll, past full Toll too. A second cast may drop a second stone while the first stands. The
stones fall at once, with no Toll, when their Obelisk is sold, and the wave's end takes them all; their time runs on
while the Obelisk is frozen.

A level may give spells of its own, apart from the towers', and one played in acts gives each act its own. The first is a stock, not a
bar: the level starts with one cast, each round won adds one, and at most two are held; the stock goes on from act to act. The second opens
once enough rounds are won and is cast once a round, and `z` gives the round's cast back.

The Rift gives Morale, and the Breach once its eighth round is won. Morale, cast on an
enemy, a hidden one too, it holds it for 3 s: Daze, if the enemy doesn't shrug it off, and Priority and Reveal, which
hold on any enemy, a Boss too. Cast on a tower that attacks, it gives Haste for 9 s: +30% attack speed, on top of a Frenzy. The Breach is cast on
a circle of 2 cells' radius: the floor opens and takes every enemy inside that walks on its feet, a Champion and a
hidden one too, but never a Boss, an Airborne enemy or one in flight or carried. A taken enemy is away for 2 s, no
target and untouched, its effects standing still, and still of its round, which isn't won while it is away; then it
walks in again from the start of its lane with the health and every effect it left with. A shot flying at it does as
at an enemy that hid. A circle over nobody it may take is refused.

The Amber Hive gives Amber in the Siege, and the Honey Wall once its fourth round is won; in the Swarming, Archers and the Pond Splash.

- **Amber** lies on the spot of a path nearest the pointer, if one is within a cell. The first enemy whose middle comes within half a cell of
  it carries it off, hidden or not and a Boss too, but none that flies, is carried or is Airborne. It is Ambered as long as it carries it: no
  cleanse takes the amber off. Killed, it leaves the amber where it fell for the next, as often as that happens, and so does a Boss that
  steps off the board while others fight in its place, as the Grandmaster does; one that hides or that the honey drags keeps it. One enemy carries
  one piece. What lies stays until the round is won, and is gone with a carrier that leaks.
- **The Honey Wall** takes no aim: it comes down the whole comb, all of the board west of the wood, 10 cells a second. Whoever its front
  meets that walks on its feet, never a Boss, is dragged straight down to the lowest spot of its own lane below it and walks on from there.
  On the way it is no target and untouched, and still of its round. One with nothing of its lane below stays, and with nobody to drag the
  cast is refused.
- **Archers** stand on a house or the mill for 20 s, one troop on each. Three times a second they shoot an arrow at each of the two visible
  enemies within 5 cells furthest along: 60 physical damage, flying in an arc to where its enemy will be as it comes down. It strikes the
  enemy nearest that spot, half a cell round it, or nobody. No tower is credited with it.
- **The Pond Splash** takes no aim: every enemy within 5 cells of the pond's middle, hidden or not and a Boss too, is Wet for 10 s,
  whatever its Tenacity or immunities, loses the Heal it has, and is Dazed for 2 s. As the water runs back it drags them into the middle of the pond, but no Boss and none in
  flight or carried; there they stay targets, all in one heap, until the Daze ends, and each walks back at its own pace to the place on its lane it was
  taken from.

The spell bar, left of the tower tiles in the Spells & Towers panel, appears with the first spell and has a tile for each of the level's
spells, keyed `1` and `2`, then one for each tower type, keyed `3` to `9` in the toolbar's order. A spell no tower casts,
not bought yet or its last tower sold, keeps its place, a grey silhouette of the tower that would, as long as the window has room for it. A tile's count is how
many towers of its type are ready to cast it, or how many casts a level's stock holds; with no tower ready it shows the
seconds until the first is, and a bar under it fills toward that. A level's spell not open yet shows no
count, and its tooltip says the round it opens with. The tower that casts is the selected one if
it is ready, else the one ready longest. A spell is aimed one of these ways: on an enemy (Long Shot, Effigy, Soul
Hunt, Eagles), on an enemy or a tower (Morale), at a spot whose circle shows its reach (Storm Cloud, Whiteout, Breach, Lightfall),
along a lane from the tower towards the pointer (Dragon's Flight), at a spot, the way the pointer moves or is dragged from it, which
shows the plane's way and where each shell lands (Air Strike), on a path, which shows the stone and the stretch of each lane its crowd
would fill (Menhir) or whom it would stick to (Amber), or on a building, which shows how far its archers reach (Archers). A spell on a unit takes the nearest it may be cast on whose edge is within a cell of the pointer, however many it may not
are nearer; with none, it marks the nearest it may not, in red, and says why. Long Shot shows its line to the enemy and how
near it others are hurt, and Lightfall marks the towers it would light. A spell that takes no aim (Ice Shockwave, Honey Wall, Pond Splash) casts as
soon as its key or tile is pressed.

- **Hold** a spell's key, point, and let go: it casts there.
- **Tap** it: a spell cast on an enemy casts on the selected enemy if it can, Morale on the selected tower too; otherwise, as after a click on its tile,
  it waits in hand for a click on the board. The same key or tile again passes it to the next ready tower of that type.
- An aim it cannot land shows red, and a click there casts nothing and flashes the tile; so does the key of a spell with
  no tower ready. A cast the game refuses when it comes starts no cooldown and flashes the tile too.
- Off the board a spell in hand aims at nothing: a key let go there casts nothing.
- A spell in hand ends tower placement. `Esc`, a right-click, a tower's key, the window losing focus and the level
  ending put it down.
- A cast lands on the next tick that has enemies on the board: one asked for while paused waits for play, one asked
  for with no enemy out, or once the level is decided, is refused and flashes the tile.

### Towers in ice

A tower an enemy has iced over neither turns nor acts until the ice falls off, and a Beacon gives no light meanwhile;
no light shortens it, and of two that hold one tower the longer counts. What the tower has already fired still lands,
and it can be upgraded and sold. An arc round the ice shows how long it holds.

A tower the Untouchable has cut is held the same way: it stands dark and in two until the cut across it has closed.
A Beacon the Blackout keeps dark gives nothing, a thread across its lamp, until the Blackout loses a lamp or dies.

## Enemies

An enemy is made of four kinds of thing, and each belongs to exactly one:

- **Stats** are the numbers every enemy has, zero or not: Move speed (cells/s), Armor and Magic resist (a hit
  keeps `100 / (100 + armor)` of itself), Plating and Insulation (dmg every physical or magic hit loses;
  Crack and Singe take them away, and Shadow damage passes insulation), Resilience (against crits; 100 is crit-immune, a negative value makes crits stronger), Agility
  (aimed shots miss; a negative value means no dodges and more crits), Physical, Magic and Damage over time taken (%), Cast speed (%), Spirit (what its regeneration restores and its shields hold),
  Regeneration (hp/s; at a negative value it crumbles, losing health on its own) and Tenacity (how long its debuffs last: `100 / (100 + t)` of their time at a positive
  value, `1 - t / 100` at a negative one; it cuts a pool's damage with its time). An immunity is a trait of its own: that effect never takes hold.
  A wave preview's hover lists the ones off their default, each with its unit and, where the number alone says
  little, what it does (`Armor 30 -23% dmg`). A selected enemy's info pane lists every one in the same place
  whatever acts on it, a stat at its default dimmed, with its bounty and what its leak costs last, and
  the Buffs and Debuffs groups, empty or not. Under them stand the damage it has taken, how many hits it dodged and, for a
  Boss, how long it has been on the board. Its traits stand between them, with what it is always immune to; what
  only an effect on it keeps out is in that effect's hover. Hovering a row explains it, says what its value does and what made it. Nothing is drawn on the board
  for them. Along the foot of a selected enemy's health bar a strip shows what its shields hold, a colour each for those that
  take any damage, only physical and only magic, and the bar's words add their sum (`800 / 1000 +120`); hovering the bar
  gives each kind's, and hovering the Shield or Heal icon lists each source's share and how long it has, and hovering the Bleed icon the last
  Bleeds put on, what a cell costs under each and how long it has.
- **Traits** are what an enemy has that most don't, always on: a resistance or immunity to an effect,
  regeneration, a stat that follows its state (faster or harder to hit when hurt) or adapts to how the
  level is played.
- **Abilities** are what it does at a moment: a trigger (a timer, a threshold, a hit, a dodge, its death)
  and an action (put an effect on itself or its allies, or spawn enemies). An ability is instant, or it is cast: a
  wind-up first, while a bar under the enemy's health fills in the colour of what it will do. Some casts need the enemy
  to focus, and it stands where it is until it lets go; their bar ends in a filled mark, a cast on the move in a hollow
  one. An enemy casts one thing at a time, and what comes due meanwhile waits its turn; one that answers an event (its
  death, a dodge, a crit, the first hit) is always instant. One that answers an event that comes again (a dodge, a
  crit, a Freeze, an effect ending, a kin falling) rests after it fires, about as long as what it gives lasts and only
  a moment after a shield, and answers nothing meanwhile; its sheet says "at most once every" so long. A Freeze, a Daze or a Silence breaks a cast, and the cast
  is lost: a timed one waits its full time again, one that comes only once starts its wind-up over when the enemy is
  free. Dying mid-cast loses it too. The Obelisk's Drag stretches a wind-up as it slows the walk, and Hasten hurries
  it. Every ability, instant or cast, shows the moment it takes effect. An inspected enemy's side panel has a line for
  each spell it takes time to cast in the phase it is in: its icon, its name and a bar that fills as it winds up, empty
  between casts. Its hover says what the spell does, its cast time, the enemy's cast speed, whether it stands still,
  how long until it is done or due again, and what breaks it.
- **Effects** are timed statuses on an enemy, from a tower or an ability. Each shows in a fixed place on the enemy (below).

From Elite most enemies carry some of each stat, small where it is off its identity. Plating and insulation are only on
the enemies built around them, and a weak side may be nothing or below zero: agility on the heaviest (the Juggernaut, the
Golem from Elite, the Warden), resilience on the brittle (the Hornet, the Cocoon, the Glass Sentinel).

### Rank

Every enemy spawns at one of six named ranks — **Grunt, Soldier, Veteran, Elite, Champion, Boss** — shown
as a badge over its head rather than as a number: none, one chevron, two, a star, a crown, and for a Boss the pink
horned skull with a small crown that its round wears in the header's strip, where each round's skull names the strongest
rank it sends. A wave's script can name the rank of a whole group of slots before its
bracket (`soldier (8 walker)`), and a slot no rank reaches is Grunt; any slot can name a different rank inline, before the enemy id (`elite walker`) or before a spawn
shape (`elite swarm 4 walker`). The Walker sets the ladder: its health climbs a curve that bends upward, so each
rank adds more than the one before and an Elite is worth more than two Veterans, up to a Champion with 48 times a
Grunt's health. Its bounty grows only with the square root of its health, so a tougher rank asks for more damage
per credit (a Walker has 75, 138, 458, 1175 and 3600 health and pays 2, 3, 5, 8 and 14). Every other enemy's health is
written rank by rank, and its higher ranks carry stronger stats, traits and abilities rather than health alone, so
a late round asks for upgraded towers that strip more of them. The Walker is the weakest enemy of every rank: none
but the Courier and the Mite weigh less; `td.balance.EnemyPowerReport` measures the weight (`docs/BALANCE.md`). A kill's score is weighted by
rank too — a Champion's kill is worth disproportionately more than a Grunt's of the same
bounty. A ladder tops out at Champion, and above it some types have a boss of their own (`docs/CONTENT.md`). Not every enemy reaches Champion (the Mite and the
Sandling stop at Veteran, the Larva and the Cocoon at Elite), and a slot that asks for a rank above an enemy's top gets
its top rank in full — its badge, stats, bounty, score and freeze drain — so a `boss courier` is a Champion Courier: the Courier has no boss.
The higher its rank, the less of the time a Freeze can hold it (Status effects, Freeze). Hover the rank's badge or
name in an enemy's sheet for its rules: what a kill scores and how much of the time a Freeze can hold it.
Most enemies gain traits or abilities as they climb. What an ability calls in (Squires, Broodlings, Raindrops, Embers,
Mirror Images, Knights of the Order) is a ladder of its own and comes at its caster's rank, held to its own top, unless the ability names a
rank. The Sniper's Headhunter and its hunted-first aim reach Elites, Champions and Bosses; its Executioner spares
Champions and Bosses. Walkers and Menders from Elite, Salamanders from Veteran and the Champion Knight, and the level
enemies built on them, carry adaptive armor: it resists
whichever damage type (physical or magic) has landed most this level, from not at all at an even split up to full
strength against a one-type defence.

### Boss fights

Every unique enemy is a Boss, each body of a boss chain included, whatever rank its wave asks for (a
non-`boss` rank keyword before it fails the level load). `docs/CONTENT.md` says what each does. A Boss plays by rules
of its own:

- **What it is worth:** it takes every life if it gets through. Its kill pays its bounty and the towers' XP like any
  other, and scores a score set by hand: twice that where it enters, once at the exit, more the earlier on its path it
  falls.
- **What does not work on it:** it takes no affix, no Gust shoves it, no Executioner kills it outright, no Obelisk's
  Yesterday puts it back, no Aerie's eagles carry it, and no Rewind but its own turns it back, except
  while it stands at its stand, when the Rewinds of those near it turn its health back too. Backlash turns its
  restores as any enemy's: no more than the hex's points, so one cast never takes more than that off it.
- **Phases:** it may fight in several. A row of dots past its health bar counts them, filled for those it has come to
  and hollow for those ahead, whatever begins them. Gold notches on its health bar mark the health at which the ones ahead begin, and
  healing undoes none; a gold lock marks one no heal takes it back past. While a boss winds up a turn of time
  for the whole board, a blue pin on the bar marks the health it will go back to if nothing more hits it, and every lane's
  chevrons run backwards. Each phase may darken the board's ground, whose
  light returns when the boss falls, or a moment after. What it does only in some of its phases it never does in another: a cast it was
  winding up as such a phase ended is lost.
- **The standstill:** as its last phase begins the game stands still for 2.4 seconds (3.8 for the Caldera's eruption), or once it is out of the ice if it
  is frozen then; the phases before begin while the game plays on. A fight may stand still at another phase instead, and
  once more, for 3.6 seconds, as it ends. A fight may also stand still, briefly, for something its boss does, as every
  time it turns time back.
- **The slowed moment:** at a fast speed the game drops to normal speed while a boss breaks out into a phase as
  the game plays on (one that begins without a sign slows nothing), and while a boss falls that it does not stand still for. Then it runs on at the speed that is underlined, which
  never changed. A speed button or key, or sending the next round, runs on at once. Once the level is over nothing slows.
- **Time turned back:** every enemy on the board but another boss goes back to the health it had and to where it stood
  a few seconds before, held to the stretch of its lane it is on, so never off the board; the caster goes back only to
  its health and walks on from where it is. Those killed since stand again where they stood, with the health they had, keeping their rank and affixes. Those that stand again pay nothing
  and give no XP when killed again; the first kill's bounty stays paid. What leaked stays leaked, and an enemy waiting to
  enter or off the board is untouched. Towers, their cooldowns, money, lives, XP, ground and the effects on enemies are
  not turned back; shots in flight fly on, homing ones after their mob where it now stands. A heal block keeps an
  enemy's health from coming back, Backlash turns it into damage; its steps come back all the same. A far turn, as a
  boss comes to its stand or reaches a phase, turns the board back fifteen seconds while the game stands still: nothing
  breaks it, and daylight does not keep it to its caster. The game stands still while any turn of time runs, and on
  the tick time turns nothing else is cast and nothing is born: what another enemy would cast, call or bring in then
  waits a tick.
- **A stand:** a boss may wind itself forward, as a phase begins, to the next of the places marked along its lane, and
  stand there at once, free of whatever stopped it, until its next phase; until it has stood, its health stops short
  of that phase's end. What comes with the stand, a horde, comes from the tick after it stands, whatever holds or
  silences it, and as the stand ends pours out the wave then due once more.
- **The lanes turned over:** every lane runs from its exit to its entrance over the same ground, until the next round
  is sent, though the boss that turned them falls first. Every enemy on the board but a boss turns about where it stands and walks
  back the way it came, to leak where it came in; one within three cells of where it came in walks out there, which costs
  nothing, and comes in again at the other end for the whole lane. One still to enter comes in at what was the exit. A
  boss walks on its own way. While the lanes stay turned, the boss that turned them calls packs of its level's own
  enemies, one lane after another, in where each lane now begins: out of what were the exits. They pay nothing, cost
  lives as any enemy does if they get through, and fall with it. Time turned back takes no enemy back past where it turned. A wall cannot be
  charged on a lane turned over. A round restarted with `z` has its lanes running forward again.
- **One that breaks apart** is one fight however many bodies it goes on in: the pieces are thrown apart along the lane,
  never off the board, and it pays and scores once, as the last of them is killed, or not at all if that one gets
  through.
- **What gets through is the boss or its company.** The boss loses the level, and so does a body it fights on in where
  its entry says so. Its company, whatever it brings, calls, sheds or leaves, costs the lives of any other enemy, but for
  the Haunting's Shades and the Regrowth's tails, which cost none and spoil no round: the healing they give their boss is their price. Its
  company pays nothing when killed; nor does what an unpaid body it called brings in turn. What falls with the one that
  called it leaves nothing behind: no split, no brood. An enemy's sheet tells which by the lives a leak costs: *all*, or
  a number.
- One that others run in place of is off the board meanwhile: out of every reach, with nothing on it running, but still
  of its round.

### Status effects

Towers and enemy abilities put timed effects on enemies. A burning enemy burns, a frozen one is inside ice and a
shielded one is inside an egg of thin shell, orange where it takes only physical damage, blue where only magic (the Citadel inside a wall, the Untouchable behind crossed blades, the Vigil between panes of light). A hexed enemy glows round its outline in each hex's colour, brighter the stronger
the hex: a Doom by what it will deal against the enemy's full health, a Blight by its slow; a Backlash flares as it
strikes. A demon's head dives onto an enemy as its Doom comes due and bites as it deals. Every other effect has its own place:

- **A mark of its own, in its own place**: what hurts, heals or stuns — a crown of flame on top for a burn (blue for
  Soulfire), bubbles at its upper left for poison, a plus sign at its upper right for healing, splinters of light at its sides for
  Irradiated, pale stars round its brow for a daze, drops behind it for bleeding, more of them the more Bleeds it carries. A burn, poison,
  healing and Irradiated show larger the stronger they are.
- **Gripping it**: what holds it back — a blue tint and a rim of ice for a Chill, a pool of tar, chains for an anchor, tendrils for the
  Obelisk's drag.
- **A belt at its feet**: weaknesses and marks (Toll, Expose, Vulnerable, Priority, Sunder, Crack and the like) as
  symbols in a fixed order, three in a row and the rest piled. A stacking mark fills from below as it stacks and is
  full, edged white, at its cap. Where a neighbour leaves no room for symbols the belt shows as small beads,
  told apart by colour and shape.
- **A rim of light** on the outline: its strongest boon (sprinting, hastened, spellproof, unyielding, resolve).
- **Over its head**: the rank badge, the affix pips, Silenced's struck speech bubble, and the rune sign of an
  Obelisk's Runestone, which fills in five parts toward its next strike.
- **A dashed outline**: the enemy stands hidden behind a boss, a tower or other enemies. One that is invisible gets none.
- **On its health bar**: the part a Doom will take, all of it with a skull when the Doom will kill.

A sign pops briefly as its status lands and fades as it runs out. Selecting a tower brings forward the statuses it
puts on enemies: they come first on every belt, past its cap, and the other belt signs dim. Selecting an enemy shows
every sign uncapped, and each effect as an icon whose tooltip says what it does.

| Effect | Group | Side | What it does |
|---|---|---|---|
| Chill | Control | Debuff | Slows by what its source gives; only the strongest slow counts, and speed comes back over its last 0.5 s. |
| Burn | Affliction | Debuff | A pool of fuel that it deals in full as magic damage, faster the more it holds: 100 in 4 s, four times that in twice the time; fuel adds up whoever gives it, with no cap, and Tenacity shrinks it as it comes in; it adds a stack of Scorch every 0.5 s while it lasts, and every tower can see and aim at it. |
| Freeze | Control | Debuff | Stops it where it stands, keeps its abilities from firing and breaks what it is casting; it can't dodge: its Agility counts as none unless it is lower still; time under it shortens the next one, and walking wins that back, more slowly at higher rank, so over time a Freeze holds a Grunt at most 75% of the time, a Soldier 67%, a Veteran 56%, an Elite 44%, a Champion 33% and a Boss 25%. |
| Shield | Boon | Buff | Takes a hit before armor does, until its amount is spent or it runs out; more Spirit makes it hold more, shields from different sources add up, and damage over time goes past it, unless it is a shield against all damage. |
| Kneel | Boon | Buff | Stands where it is for 3 s; nothing shortens or lengthens it, and a Freeze or a Daze on it runs beside it. If it still lives when that ends, its health is brought up to a third of full. |
| Invisibility | Boon | Buff | Towers can't aim at it, though damage on an area still reaches it. |
| Heal | Boon | Buff | Adds to its Regeneration while it lasts; heals from different sources add up. |
| Vulnerable | Weakness | Debuff | Each stack: Physical damage taken and Magic damage taken +15%, up to 3 stacks; each tower keeps its own share for as long as it keeps it up. |
| Reveal | Mark | Debuff | Every tower can see and aim at it, and it can't gain Invisibility. |
| Poison | Affliction | Debuff | A pool of fuel that it deals in full as physical damage, faster the more it holds: 100 in 4 s, four times that in twice the time; fuel adds up whoever gives it, with no cap, and Tenacity shrinks it as it comes in; it adds a stack of Sicken every 0.5 s while it lasts. |
| Scorch | Weakness | Debuff | Each stack: Resilience -1, up to 200 stacks; what adds stacks holds them 5 s, and what builds them over time holds them while it lasts; after that it loses a stack every 1 s. |
| Radiation | Affliction | Debuff | True physical damage, which nothing an enemy has reduces or raises but the Warden's whole shell and the Keeper of Hours' stasis, that halves at a steady pace as it runs, until it deals under 0.5 a second; a second dose adds to what is left of the first; while it lasts its Regeneration can't rise above 0, so a Heal restores nothing. |
| Sicken | Weakness | Debuff | Each stack: Spirit -1, up to 200 stacks; what adds stacks holds them 5 s, and what builds them over time holds them while it lasts; after that it loses a stack every 1 s. |
| Sunder | Weakness | Debuff | Each stack: Armor -5, up to 20 stacks; what adds stacks holds them 5 s, and what builds them over time holds them while it lasts; after that it loses a stack every 1 s. |
| Expose | Mark | Debuff | Each stack: Agility and Resilience -25, more and stronger crits on it, up to 3 stacks; each tower keeps its own share for as long as it keeps it up. |
| Priority | Mark | Debuff | Physical damage taken and Magic damage taken +30%, and a tower that picks one target picks it first, whatever state it is in, even over one about to leak. |
| Daze | Control | Debuff | Stops it, keeps its abilities from firing and breaks what it is casting, like Freeze; it can't dodge: its Agility counts as none unless it is lower still. |
| Doom | Hex | Debuff | When it ends, it takes a share of all the damage it took while it lasted, as true shadow damage: no resist or debuff changes it, only the Warden's whole shell and the Keeper of Hours' stasis cut it. A Hexer holds one at a time for each enemy a cast curses. |
| Blight | Hex | Debuff | It brings Poison, and a slow that grows to its strongest as it ends. |
| Backlash | Hex | Debuff | What would heal or shield it, up to the points the hex holds, strikes it as magic damage instead, for what it would have given and when it would have given it: its Regeneration, a Heal and Rewinds as they come, a Shield at once for what it would hold. What is left of one past those points lands, a Shield thinner, and once they are spent the hex ends. Tenacity shrinks the points, not its time. |
| Effigy | Affliction | Debuff | While it lasts it also loses a share of the health every other enemy round it loses, whoever took it, as true shadow damage; what it loses so is never passed on again. An enemy carries one Effigy. |
| Silence | Control | Debuff | Its abilities don't fire and what it is casting breaks; abilities on death and auras still do. |
| Anchor | Control | Debuff | Holds Move speed to at most 75% of its base, whatever raises it, and it comes back over its last 0.5 s. |
| Unravel | Weakness | Debuff | Each stack: Magic resist -5, up to 20 stacks; what adds stacks holds them 5 s, and what builds them over time holds them while it lasts; after that it loses a stack every 1 s. |
| Toll | Weakness | Debuff | Time spent in an Obelisk's field, a stack at the field's pace, and a stack from its shadow; each stack: Physical damage taken and Magic damage taken +4%, up to 10 stacks; what adds stacks holds them 5 s, and what builds them over time holds them while it lasts; after that it loses a stack every 1 s. |
| Drag | Control | Debuff | Slows by as much as the field gives, deeper with every stack of Toll, and stretches what it casts as much; only the strongest slow counts, and speed comes back over its last 0.5 s. |
| Wither | Weakness | Debuff | While it lasts its Regeneration can't rise above 0, so a Heal restores nothing. |
| Dead Zone | Weakness | Debuff | Spirit -100, so Regeneration, Heal and Shield are worth nothing. |
| Crack | Weakness | Debuff | Each stack: Plating -5, up to 20 stacks; each tower keeps its own share for as long as it keeps it up. |
| Singe | Weakness | Debuff | Each stack: Insulation -5, up to 20 stacks; each tower keeps its own share for as long as it keeps it up. |
| Tar | Weakness | Debuff | Slows by 40%; only the strongest slow counts, and speed comes back over its last 0.5 s. |
| Ambered | Weakness | Debuff | Slows by 15% and makes every slow on it, its own too, 40% stronger, so it alone takes 21%, and a slow of 40% takes 56%; only the strongest slow counts, and none takes more than 90%. Agility -200 and Tenacity -50, so what is put on it lasts half as long again and fuel comes in stronger; it holds until its carrier dies or steps off the board for others to fight in its place, and then falls where it stood. |
| Wet | Weakness | Debuff | A Freeze put on it holds for twice its time; no Heal put on it takes, while its own Regeneration goes on; every ground reaches it, also if it is Airborne; and its Hivemind lends it nothing. |
| Bleed | Affliction | Debuff | Physical damage for every cell it travels, ignoring Armor and Plating; slowed or held, it never takes less than if it walked one cell a second. Every Bleed put on it runs its own time, and they all add up. |
| Soulfire | Affliction | Debuff | A pool of fuel that it deals in full as magic damage, faster the more it holds: 100 in 4 s, four times that in twice the time; fuel adds up whoever gives it, with no cap, and Tenacity shrinks it as it comes in, its own beside Burn and Poison; it adds a stack of Scorch and Sicken every 0.5 s while it lasts, and every tower can see and aim at it. |
| Ages | Weakness | Debuff | Tenacity -15: what is put on it while it lasts lasts longer, and its fuel comes in stronger. |
| Sprint | Boon | Buff | Move speed +60%. |
| Hasten | Boon | Buff | Move speed and Cast speed x2; Freeze and Daze still stop it. |
| En Garde | Boon | Buff | Agility +100 for each stack until it dies. |
| Resolve | Boon | Buff | Each stack: Physical damage taken and Magic damage taken -1%, held at as many stacks as the ally that gives it has to give; away from it, it loses a stack every 1 s. |
| Spellproof | Boon | Buff | Each stack: Magic resist +1, up to 200 stacks; what adds stacks holds them 5 s, hardening ground holds them while the enemy stands on it and 1 s more; then it loses a stack every 1 s. |
| Unyielding | Boon | Buff | Armor, Magic resist, Resilience, Tenacity and Spirit +100. |
| Seal | Boon | Buff | It neither moves nor acts, and nothing shortens or lengthens it: the Warden's, while she is sealed. |

### Tower terms

Buffs, debuffs and mechanics that towers carry or leave on enemies.

| Term | Side | What it does |
|---|---|---|
| Steady Aim | Buff | Each shot adds a stack, kept across targets and kills; 3 s after the last shot a stack fades, then the next. |
| Frenzy | Buff | Faster attacks for the next few shots; a second one starts it over. |
| Haste | Buff | Faster attacks for a while. |
| Fourth Shot | Buff | A shot that is sure to crit. |
| Silver Round | Buff | A shot of magic damage that hits harder and ignores magic resist. |
| Hollow Point | Buff | A shot that hits harder. |
| Grudge | Buff | More damage against Elites, Champions and Bosses: each hit on one that does not crit adds to it, and the first crit of a shot it aimed, at any enemy, spends it all; it raises every shot, whichever it hits, and lasts until the wave ends. |
| Patience | Buff | The Sniper's currency: every hit of its shots that lands earns some, a spell's own hits none; it pays for what the tower casts itself. |
| Snap Shot | Buff | A shot outside the reload at an enemy in range that is casting: sure to crit, it breaks the cast, and no two Snipers spend one on the same cast. |
| Long Shot | Buff | The rifle falls silent and aims at the enemy it is cast on, which must be in sight anywhere, following it; then one shot hits it many times over, and every other enemy in sight near its line for a share. If the tower is iced over, the enemy dies or hides, or the wave ends, the aim breaks and its cooldown does not start. |
| Pursuit | Buff | A target that walks out of range alive and in sight is shot at a few more times, at the normal reload, before any other target; it ends when the enemy dies or hides or the tower is stopped. |
| Ricochet | Buff | A hit, or only a crit, hops on to another enemy close by as a weaker shot of its own. |
| Executioner | Buff | A crit that leaves an enemy nearly dead kills it outright, but a Champion or a Boss. |
| Splash | Buff | Where a shot lands it bursts: every enemy within the blast's edge takes a share of its hit, every enemy within its radius all of it. |
| Heavy | Buff | A shell that hits harder than a Normal one and flies slower. |
| Nuke | Buff | Two Heavy shells fused: a harder hit in a wider Splash that leaves fallout applying Dead Zone and Sicken, and a flash that gives every enemy on the board Radiation. |
| Payload | Buff | A special shell: the Mortar's damage, physical from tar and magic from fire and frost, and ground it leaves where it lands. |
| Napalm | Buff | A Payload that leaves flames that apply Burn. |
| Tar Shell | Buff | A Payload that leaves tar applying Tar and Poison, and holding Wither on whatever stands in it. |
| Cryo | Buff | A Payload that leaves frost dealing magic damage, more to an enemy under Freeze, and applying Chill, and Freeze to an enemy once it has taken enough pulses of frost. |
| Flare | Buff | A Normal shell that also leaves a flare lasting until the wave ends; every enemy that enters it gains Reveal. |
| Aftershock | Buff | Where a Normal or a Flare shell lands, the ground bursts again a moment later in the same Splash. |
| Magazine | Buff | The shells it holds, front first: each firing loads the front ones, and new ones drawn by lot join behind; a kind's share is how many of the shots it is over a long run. |
| Barrage | Buff | The front shells loaded together and fired one after another at one target. |
| Carpet Bombing | Buff | The front shells loaded together, a Normal between each two, and laid along the path with the middle one where the target stands. |
| Air Strike | Buff | A Mortar's spell: a plane flies over the spot it is cast on, the way the pointer moved there, and drops a fixed row of its shells round it, the Magazine untouched. |
| Nest | Buff | The missiles it holds ready: it loads one whenever it has room, so it is full at every wave start, and with an enemy in range they launch one after another, each picking its own target. |
| True Damage | Buff | Damage that no defence and nothing that makes the enemy take more or less changes, but for a boss's shell or stasis that says it does; it keeps its type, which a Shield goes by. |
| Shadow | Buff | Magic damage that goes past Shield and insulation; magic resist still holds. |
| Frost | Buff | The plain missile: it applies Freeze to the enemy it hits. |
| Ruby | Buff | A missile that deals more damage, and whose Freeze also holds an enemy immune to it. |
| Shade | Buff | A missile that deals Shadow damage and more of it, and applies Wither for as long as its Freeze. |
| Moonstone | Buff | A missile that deals more damage and applies Freeze of plain ice, with no power of its own. |
| Release | Buff | As many missiles as the Nest has places, at once, one at each enemy in range, soonest out first, and round again while missiles are left. |
| Alarm | Buff | An enemy is close to its exit: the Nest loads faster. |
| Ice Wake | Buff | While a Freeze the tower landed holds, every enemy walking close past the ice gains Chill. |
| Eagles | Buff | A Moonstone Aerie's spell, cast on any visible enemy but a Boss, wherever it is on its lane: eagles fly fast to it, take it up and carry it back along its lane, Airborne and open to every tower meanwhile. An enemy eagles took once is never taken again, by any Aerie. |
| Ice Shockwave | Buff | A Bloodstone Aerie's spell, cast at once with no aim, an enemy in range or not: a ring grows slowly from the tower over the whole board, and each enemy it passes takes magic damage, one Unravel and a Freeze that holds the immune and passes a Shield, with Wither for as long. |
| Light | Buff | A Beacon's circle: every enemy in it gains Reveal, while inside and a moment after, and the Beacon and every tower but another Beacon whose centre is in it takes less of the jam and the blinding enemies put on it; lights that overlap stack. |
| Lit | Buff | In a Beacon's Light: it takes less of the jam and the blinding enemies put on it. |
| Afterglow | Buff | An enemy that leaves the Light keeps its Reveal longer. |
| Sanctuary | Buff | No Lit tower takes any of the jam or the blinding enemies put on it. |
| Spotlight | Buff | The last enemy the player clicked is held by the lantern's beam whenever it stands in the light, also when it walks in later; it has Priority, so it takes more damage and every tower that picks one target turns to it. A click on another enemy moves the beam there, a click on empty ground ends it; selecting a tower changes nothing. |
| Jammed | Debuff | An enemy nearby slows its attacks and shortens its range, or its blast makes the tower miss. |
| Flame | Buff | Fuel a second the stream pours into each enemy in the cone. |
| Oil | Buff | The fuel every Scorcher starts on; it lights on a full tank, streams until the tank is empty or no enemy it sees is left in range, and refills while it doesn't stream. |
| Core | Buff | The middle of the cone's width, where its target stands; it pours more. |
| Daemon's Blood | Buff | A captive daemon's blood for a fuel: a hot stream of Soulfire. |
| Dragon's Breath | Buff | A captive dragon's fire for a fuel: a stream that almost never stops. |
| Yeti's Breath | Buff | A captive yeti's breath for a fuel: it feeds no pool, but pulses cold, magic damage and Chill. |
| Scorched Earth | Buff | The ground stays alight where the flame has left it and, less and less as it cools, feeds Burn. |
| Torment | Buff | Each second of the stream, an enemy whose Soulfire holds enough fuel gets Daze. |
| Terror | Buff | Each second of the stream, an enemy whose Burn holds enough fuel gets Daze; its armor and plating add to the Burn it takes. |
| Cold Snap | Buff | The cold pulses count toward a Freeze, with every other frost the enemy takes. |
| Unchained | Buff | The Scorcher's spell: the captive breaks loose where it is cast, is there 0.2 s later and pours the tower's Flame, with what the tower's nodes put on an enemy but none of its stream's bands, where the tower cannot reach, and stops whom it reaches: the daemon hunts from prey to prey, the dragon flies across the board, the yeti blows a storm that ends in a freezing roar. |
| Soul Hunt | Buff | Unchained with a daemon in the tank: it rides the enemy it is cast on and pours into that one alone; each time its prey is killed it grows fiercer and leaps to the nearest enemy. |
| Dragon's Flight | Buff | Unchained with a dragon in the tank: it flies across the whole board through the tower, the way it is cast, and pours into each enemy near its line once. |
| Whiteout | Buff | Unchained with a yeti in the tank: a storm grows where it is cast, its gusts cold on everyone inside, and ends in a roar that gives everyone still in it Freeze. |
| Sundial | Buff | The stone's shadow, turning around it all the time, past the field; every enemy it passes, hidden ones too, takes a hit it cannot dodge, and one stack of Toll a turn from every stone together. |
| Moon Shadow | Buff | A second shadow turns opposite the Sundial and hits as it does, with far more Toll for an enemy under Reveal. |
| Knell | Buff | Every few seconds the stone rings, and its rune strikes every enemy in the field. |
| Yesterday | Buff | Every few turns the Sundial runs backward: each enemy its shadow passes, but a Boss, is put back along its lane, farther the more Toll it carries. |
| Frailty | Buff | Each stack of Toll makes the enemy take more damage from every source. |
| Menhir | Buff | An Obelisk's spell: a stone dropped on a path that no enemy walks into while it stands; the crowd waiting behind it gains Toll, and a Boss waiting there soon breaks it. |
| Kinship | Buff | A Beacon and the towers in its Light learn faster for every other kind of tower in the same light, the Beacon counting as one. |
| Mentor | Buff | The tower in the light that has learned least learns twice as fast. |
| Breakthrough | Buff | A tower in the light opening a tier teaches every other tower in it a little. |
| Daylight | Buff | An enemy in the light gives its allies no aura: no shroud, command, mending, ward or jam reaches out of it. |
| Prism | Buff | The light carries the mark of every kind of tower it lights: every enemy inside holds that tower's debuff, which fades by its own rule once it leaves. |
| Watchman | Buff | The light also rests on one Lit Sniper or Aerie that has an enemy that hides in its range, the one that reaches furthest: every enemy in that tower's range gains Reveal; the light stays on it while an enemy that hides stands there. |
| Lightfall | Buff | A Beacon's spell: its Light thrown anywhere for a few seconds; every tower in it is Lit and every enemy in it takes what the Beacon's own light gives, but its watch and its lessons; as it lands, the jamming and blinding fields over the towers it lights are cut to the share its light lets through. |
| Shatter | Buff | As a Freeze the tower landed ends, the ice bursts on the enemies around it. |
| Arc | Buff | Lightning a primed stone carries from where it lands, jumping from enemy to enemy as magic. |
| Spark | Buff | The Stormcaller's currency for what it casts itself: a spark flies home with the damage each stone dealt, another with what the discharges dealt and, with Feedback, one with each crit of an Arc; it is earned as the spark lands at the tower, and all of it goes into each of its abilities at once. |
| Soul | Buff | The Hexer's currency for what it casts itself: a soul flies home with the damage each stone dealt, and another with what each burst dealt, the dead enemy counted as one more it hit; it is earned as the soul lands at the tower, and all of it goes into each of its abilities at once. |
| Hex | Buff | A curse a Hexer casts with its Soul; each kind does its own thing. |
| Static | Buff | Every enemy its stones or their lightning damage carries a stack, each Stormcaller its own, unless a node lets each hit add more; badly hurt, the enemy discharges into itself for each stack, and every such hit after that discharges at once; what it deals flies home to each Stormcaller that tagged it as Spark. |
| Soulbrand | Buff | Every enemy its stones damage carries a stack, each Hexer its own, unless a node lets each hit add more; when it dies it bursts for each stack, and what the burst deals flies home to each Hexer that tagged it as Soul. |
| Shockwave | Buff | A discharge into every enemy in range, as magic. |
| Thunderstrike | Buff | Lightning onto the healthiest enemy in range, as magic, and leaves it Dazed. |
| Storm Cloud | Buff | A cloud that follows the enemy nearest where it is cast and strikes the healthiest enemy under it again and again, as magic, leaving Static. A Burst holds one at a time. |

Stacks wear off one per second once nothing adds more, and every other debuff runs out on its own clock, whatever the enemy's spirit. Effects don't change one another, with two exceptions: a pool earns its marks while it lasts, and a Reveal keeps Invisibility out.

However it came to be invisible (the Invisibility effect, the Invisible affix, a Dark enemy's phase), a hidden enemy
is drawn the same way: a pale silhouette of its own shape, with its rank badge and affix pips faint over it and no
health bar, and its signs show faint. You can still click it to inspect it.

## Ground zones

A tower can leave a patch of ground that keeps working after the shot that made it. A zone pulses
twice a second on every enemy inside (hidden ones too), credited to the tower that made it, and the
pulse never crits. Two zones of one kind never stack: an enemy standing in both takes one pulse.
A zone works on its whole disc until it ends (scorched earth only on the plates that still glow), and its ground is drawn whole until then; what stands on
it dies down over its last quarter, as the hazard tape round a fallout does.
Zones combine only through what they leave on the enemy: only the strongest slow counts, and a burn keeps
burning through a freeze. Selling a tower fades out every zone it left, as a wave's clear does.

| Zone           | Made by                    | What it does to enemies inside |
|----------------|----------------------------|--------------------------------|
| Burning ground | Mortar's Napalm; a Scorcher's Scorched Earth, wherever its flame has lain and is gone from, less and less as each spot cools | Burns them |
| Tar            | Mortar's Tar Shell         | Poisons them, leaves them Tarred (slowed 40%) and holds Wither on them while they stand in it |
| Frost ground   | Mortar's Cryo              | Chills them and deals magic damage, twice as much to a frozen one, as a Yeti's cold does; each pulse an unfrozen one takes counts toward its Freeze, with every other frost it takes, and the 4th freezes it |
| Fallout        | Mortar's Nuke              | Drains their spirit and leaves them in a Dead Zone |
| Flare          | Mortar's Flare             | Reveals them for 3 s; it lasts until the wave is over, and a Mortar keeps only its newest three |
| Healing ground | Magma, from Veteran; an Elite Raincloud; the Molten Core | Heals them; it lasts 4 to 6 s |
| Haste ground   | Runner, from Veteran; Herald | Hastens them (twice the speed) for a second after each pulse; it lasts until the wave is over |
| Ward mine      | Knight, from Elite         | Armed a second after it is laid; the first enemy to step on it gets a Shield, and it is gone; it lasts 8 s |
| Blinding field | Juggernaut, from Veteran; a Champion Ghost and the Haunting; the Blinding affix; the Storm Twins | Works on towers, not enemies: every tower inside misses 75% of its hits (35% in the Twins'), whatever hits them again; fields never stack, the strongest counts; a Juggernaut's and the Twins' last until the wave is over, the affix's 6 s, a Ghost's 2 s |
| Hardening ground | Magma, from Champion     | Heals them, and gives them Spellproof while they stand on it |
| Rain           | Raincloud, at Champion     | Heals them and puts out every Burn and Soulfire on them |
| Parcel         | Courier, from Champion, and Herald | Armed a second after it is dropped; the first enemy to step on it gets Sprint, and it is gone |
| Jamming field  | Hornet, from Champion      | Works on towers, not enemies: every tower inside fires slower and reaches less far; two jamming fields never stack, the strongest counts, but a jamming and a blinding field add up; it lasts until the wave is over |

An Airborne enemy is not reached by burning ground, tar, frost ground or fallout, unless it is Wet; every other zone, shot and effect
still reaches it. One flying is Airborne until it lands: the Warden's Nurses fly straight to her as she seals. The Amber Hive's Hornets are always Airborne. A Sure-footed one takes tar's and frost ground's damage but is neither slowed nor frozen by them.

## The bar and the menu

A bar of icons stands at the left edge of a game: the menu (`Esc`), restart the last round (`z`, dim until one has been sent) and
mute (`v`). The menu opens a panel beside it: the sound, the damage numbers, the bars and gauges, and the ways out of this
level: restart it (`x`), or go to the level select (`m`). Both ask first while the level is in play, but with Dev on the restart
does not. The game goes on behind the panel, so each choice is seen as it is made, and is kept for the next run. In the panel
the keys its chips name work, and so do `Space`, `h`, `j`, `k` and `z`, whose buttons stay in sight; the board's keys rest; `Tab` goes from one volume
to the other, `←` and `→` move it, `Home` and `End` take it to its ends. `Enter`, `Esc`, the menu button or a click anywhere else
closes it. On the level select a gear at the top left opens the same panel, without the ways out.

## Damage numbers

A hit's damage rises from the enemy it struck, in the tint of its type (orange physical, blue magic): what it took
after shields, armor and resist, in whole points, overkill included. A hit that did nothing shows `0`, the sign that
a tower cannot scratch its target; a hit a shield soaked whole shows only the shield's own number, smaller and in
the shield's colour. Damage over time (a burn, a poison, a field) is not a number per tick but one counter beside the
enemy, clear of its lane, that adds up while it keeps burning and stays a moment after. A crit's number is larger.
A hit that kills outright, whatever health is left (the Sniper's execution, a dev panel kill), shows the word `LETHAL`
in its type's tint, as large as a crit's.

The settings and `n` switch them between Off, Auto and All. All shows every hit up to a fixed
ceiling on screen. Auto shows every hit too while there is room for it: an enemy carries a few numbers at a time and each part of
the board a few more, and where they are full, crits still show, then kills, then the hits that take the largest share of their target's
health. Counters there wait until they can stand clear of one another. A number is only ever left out at birth, never cut short. The choice is kept for the next run.

## Bars and gauges

The settings and `b` switch the belts at enemies' feet and the gauges at towers' together:
On shows them all, Selected only the selected tower's and the inspected enemy's, Off none. The info panes show
the same in every mode, and the towers' own art is never hidden. The choice is kept for the next run.

## Sound

The game is heard from its first start on. The settings hold its switch and two volumes, the music's and that of everything
else; `v` switches it too. A volume can be set while the sound is off. What you set is kept for the next run. While another
window is in front the game is silent, and the sound comes back with the game's own.

Towers, enemies, spells, the round's signals and what you build, buy and sell are heard on every level. The Storm Ridge,
The Last Hour and The Rift have music between the rounds, which steps far back while a wave is out, and music of its own for a
boss's fight; the Keeper of Hours' runs backward while he turns time back, and the Monolith's changes on the beat as it breaks and as it opens. Weather is heard on The Storm Ridge only, and seen there between the rounds. Between the rounds the ground of these three levels stirs, and is heard as it does: lightning strikes,
a worm crawls through the sand and the hour takes it back, the Rift tears open as its boss falls. Nothing is told by sound alone: whatever is
heard is on the screen too.

The menu has the game's theme, "Rise and Acid". A level with music takes over from it without a gap: on the next beat after
the click the theme gives way to a closing bar, and the level's music begins where that ends. Before any other level it fades.

In the menu the place whose card the pointer is on is heard softly: rain and thunder, a torch, the turning of the hour. A level
started there opens out of its place, which comes nearer while the other cards drift away; another click ends that at once.

## Crits and dodges

Only a hit can crit: a shot, a blast, a beam pass. Damage over time (a burn, a poison, a field)
never does, and a stream is no hit. Each tower has its
own Crit damage (200% unless an upgrade raises it). A guaranteed crit lands whenever the enemy's
resilience is below 100; at 100 nothing crits. Negative resilience makes crits hit harder, and negative agility multiplies their chance (-50 turns 20% into 30%);
each stack of Expose takes 25 agility and 25 resilience. Armor and magic resist never go below 0.

An enemy with agility can dodge a hit aimed at it alone: the Sniper's shot and its Ricochet bounces, the Aerie's
missiles. A dodged shot does not bounce on, and the hits along a Long Shot's line are never dodged.
The chance is `agility / (agility + 100)` (25 dodges 20%, 100 dodges 50%),
after the tower's accuracy, which cancels agility point for point. A dodged hit deals nothing, can't
crit and sets off nothing a hit would. Area damage,
damage over time, arcs, the Sundial's shadow and the Mortar's shells are never dodged, and neither is a
guaranteed crit, such as a Snap Shot. A frozen or Dazed enemy can't dodge at all.
