# jTD UI guide

This guide is for the moment you choose how something looks: above all, a colour for a new tower, enemy, effect,
level or control. It says what colours mean in this game, what is already taken, and how to pick. Components and layout
join it when they need a written choice.

The code holds the live values: `Hud`, `RoleColors.colorFor` and the look tables it reads, the enemies' beings and each level's `PathColor` and
`BoardGround`. A table here is for deciding. When a table and the code disagree on a value, the code is right and the
table gets fixed.

## 1. The idea

**The interface is the instrument; the level and the things on it are the colour.** Chrome is quiet and belongs to no
level, so it sits beside all of them. Almost every colour on screen therefore means a particular tower, enemy, effect or
level.

## 2. Three kinds of colour

Every colour is exactly one of these. Decide which before choosing a value.

| Kind | Means | Examples | Rule |
|---|---|---|---|
| **Chrome** | Nothing: it structures the screen | Text, borders, fills, popups | Only the ramp in section 4. Never add a hue, never a new grey by hand |
| **Signal** | One fixed fact, everywhere | A problem, a damage type, an upgrade tier | Spent rarely. One colour, one meaning, on every surface |
| **Identity** | One particular thing | A tower, an enemy, an effect, a level's lanes | The thing wears it everywhere it appears. It says who, never how good |

## 3. Rules

1. **Loudness follows information density.** The level select may be loud, the HUD stays medium, and the board is the
   quietest ground of all, because the board is where the player reads the game. Quiet means a dark, calm ground that
   keeps its level's hue: section 8. A new decoration goes on the loudest
   surface it can.
2. **A problem has a colour; good news needs none.** Can't afford, an unmet gate and a value getting worse are rose. A
   met gate or an improvement is plain text with its ✓ or →.
3. **Colour is never the only signal.** Shape, glyph or position carries the meaning first. Several sets of colours here
   merge for colour-blind players (section 6), so a design that needs colour alone is wrong, not unlucky.
4. **No pure primaries.** A new colour never pairs a channel at 0 with a channel at 255. This is what reads as a 1990s web
   page.
5. **Readable first.** See section 7's floors. A colour that fails as text keeps its value for borders and shapes, and
   its text uses a lighter tint of the same hue.
6. **Reuse before adding.** A new thing related to an existing one takes that one's colour: a Sniper's shot is the
   Sniper's. A new colour is the last resort.
7. **A level's colours come from the level.** Its lanes and its floor, never a colour chosen for the menu.

## 4. Chrome and signals

Contrast is against the background.

| Chrome | Value | Contrast | Used for |
|---|---|---|---|
| Background | `#0D0E10` | | Window, panels, cards |
| Raised | `#171717` | 1.1:1 | Tooltips, popups |
| Hover fill | `#29292A` | 1.3:1 | A control under the pointer |
| Pressed fill | `#424243` | 1.9:1 | A control held down |
| Border, disabled | `#3E3E3F` | 1.8:1 | |
| Border | `#676769` | 3.4:1 | Every panel and control outline |
| Chip border | `#8D8D90` | 5.8:1 | Key chips |
| Border, hover | `#9E9EA1` | 7.2:1 | |
| Text, disabled | `#717173` | 4.0:1 | Exempt from the text floors |
| Text, gloss | `#8D8D90` | 5.8:1 | Fine print beside a value |
| Text, dim | `#A9A9AC` | 8.2:1 | Captions, stat names |
| Text, prose | `#ACACAF` | 8.5:1 | Sentences |
| Text | `#EAEAEF` | 16.1:1 | Everything read first, values included |

A chosen button or tile looks one way: a two-pixel border in its accent (a button's is the level's voice, or Text) and a
fill a quarter of the way from Background toward that accent, under its usual text.

A painter's own states (the upgrade tree's nodes, a text field's fill, the Info pane's bars) sit between these steps and stay
private to that painter. They are greys too; a new control uses the ramp.

**Controls.** One look on every OS: every control paints itself, never through the platform look-and-feel, and varies
only by its text colour and its face: a button (a command, a neutral border) or a tile (something to buy or pick,
bordered in its accent). A tile and an upgrade node are one look (`BuyTileLook`): size on screen, border, corner and the
price tag on the bottom edge. Neutrals are the ramp's greys everywhere, the upgrade tree and the level cards included;
hover brightens the border of a control that has one. Every text takes `Hud.font` in a size of its type scale. Every border is
`Hud.STROKE`, or `Hud.STROKE_STRONG` while selected, owned or active, drawn on whole pixels; every control, tile, node
and icon has the `Hud.ARC` corner, a chip or a tag `Hud.ARC_SMALL`; panels and popups stay square. Every key shows in
`Hud.paintChip`, whose state is only its colours: the game's chips always show, the dev panel's only while Alt is held,
drawn over the control so nothing moves. A simple command takes a text glyph (`▶`); any other icon is painted from
vectors (a `Pictogram`, or a `PaintedIcon`) so it stays sharp at every HiDPI scale. A tower tile and the
Info pane show the tower's flat mark (`TowerMarks`), in three tones of its colour: its board picture is too fine there.

**A slider** (`HudSlider`) shows a value picked along a track: its knob and the track up to it take the accent it is given, the level's
voice in the settings. It has no border at rest, so a border on it always means that it has the keys; hover lightens
its accent instead. For a value that has no effect at the moment it is dimmed, not disabled: it can still be set, and keeps
the focus. A drag is followed as it goes and kept once it ends. Whoever holds it owns Enter, Esc and Tab.

**A switch** (`HudSwitch`) is for a setting said by a whole sentence: a knob in a track before the words, on the voice while
on. A setting of a few modes is a button for each side by side, the chosen one lit (`ModeSwitch`).

**A field for a long line** (`HudTextArea`) wraps on words and grows with them, and completes words as a single-line field
does. What is wrong with it is underlined in Problem at the word itself. A field that takes no input now keeps its text and its
place, loses its fill and has a fainter border.

**The left column** (`SideColumn`) is a bar of icons (`SideBar`), always there in a game: at its top what is done about the game as
a whole, each icon with its key's chip, at its foot the developer's two panels. The wave panel or the dev panel opens beside
the bar, one at a time, the open one's icon lit in the voice. The window makes room for the panel at its left, so the board and
everything else keep their place and size as it opens; where the screen is too narrow the board gives up what is missing.

**The wave panel** (`PanelWaves`) is a table of all rounds over the one that is open. It is quiet: colour is the voice (the
open line, the arrow at the round the game is at), the lanes' own on their chevrons and bars, the towers' on theirs, and Problem. Every part keeps its
place and its height whatever it says:

- Only the lanes scroll. The money, the messages and the buttons stand at the bottom, a line for the cheats and two for a
  message always free for them. A level of many rounds has lower lines instead of a scrolled table.
- A figure of a game with other earlier rounds than are written now is dimmed, itself alone, and so is a result once its
  round was sent again, until the new play has its own; `~` is an estimate, `–` nothing yet,
  a dot an edit since the game was started.
- A script's problem takes the place of its lane's pictures, in a few words; all of it is on the hover. While the word is
  still being typed it is no problem, and the pictures of before stay.
- While nothing can be edited the reason stands at the top right, in place of the starting credits. A button that does
  nothing now is disabled, never gone.
- The button that sends names the round it sends, since another may be open. While a round is out, and once the level is
  over, it starts that round again.
- "Go back", "Jump here" and "Undo" stand side by side under every round, since a later round with a kept game offers both
  ways to it. One that does nothing now says why on its hover.
- While a round is out, how it goes stands in the place of its fields (`LiveRoundView`), and every other line of the table
  stands back. Another line opened meanwhile shows its fields, to be read. The three buttons at the left are gone from the
  round followed, for going back to it is starting it again.
- A figure of the round out never moves as it grows: bars and percents have their columns, each bar's track is the whole
  (the lane, all the towers' damage), and a type of tower stands in the shop's order from the round's start, at 0% until it
  deals any. A leak is Problem, at the count and at its lane.

**The dev panel** (`PanelDev`) stands in the same column: sections one under another, each a caption over a faint line, then
its controls. It fits the window at the height a game opens at, and scrolls where that is lower or the Sound section is open.

- What every control answers, "Sound…" and the help stand at the foot, always in view.
- The Selected section names what is selected on its caption's line. It keeps the room of its tallest card, so a selection
  moves nothing under it.
- **A toggle says what the game does.** It is lit while its rule is on, whoever turned it on or off, and so with a field that
  shows a rule's figure, but for what is being typed in it. A click only asks.
- A field or a picker reached by its key scrolls into sight first.

**Sound is never the only signal.** Whatever is heard is seen as well, and the game can be played with the sound off.

**The settings** (`SettingsPanel`) are one panel on Raised for all that the player sets: a caption over a faint line, then a line a
setting, its name at the left, its key's chip, its control at the right. Every choice of a setting is in sight, so none has to
be clicked through to be found. The level select opens the same panel by a gear, in white: no level lends it a voice there. It opens beside its button, over whatever lies there, and never pauses the game or resizes the window, stays clear of the
header, whose figures play goes on by, and goes with a press anywhere else.

**The spell bar.** One panel, "Spells & Towers", holds the spell tiles and, right of them, the tower tiles; the width they
leave is three equal gaps: left of, between and right of the two groups. The bar is gone until there is a spell, the level's or
a tower's, so the tower tiles stand in the middle and shift right once, as the first appears. From then on it holds a tile for
every spell there can be, in the order of the keys, so a tile's place tells its key and none moves as another spell comes: the
level's, on a level that gives them, then one per tower type in the toolbar's order. The place of a spell no tower casts, not
bought yet or its last tower sold, shows its key, a border and the flat silhouette of the tower that would cast it, all in
grey, never a question mark: which tower it is, is no secret. In a window too narrow for the whole row these places give
way, so they never push a tower tile out. A spell tile is a tower tile: bordered in the casting tower's colour (a Burst's in its fork's), its
mark the spell's (`SpellTileMarks`, in three tones of the spell's colour, drawn as `TowerMarks` are; its term and its node
picture the same thing in one tone), and where a tower
tile hangs its price, the count of its ready towers. With none ready the tile is dimmed and in place of the count shows
the wait for the first that will be: the seconds, whole and rounded up, in bold on a dark plate over the mark, and a bar
as wide as the tile, in its colour, filling toward ready. A bar full with no digits is a cooldown that is over on a tower
in ice, or on one whose last cast is still at work. A level's own spell has no cooldown and keeps its count, grey at none,
never the red of a price that can't be paid; one its level has not opened yet is dimmed with nothing under it. The tile
shows the spell of the tower
that would cast next, so a Scorcher's names its captive's. A tower whose player's spell is ready always
shows its pip, enemy in sight or not: the cast is the player's to make.
A tile whose press can't be taken, or whose cast the game refused, flashes its border in the problem red for a moment.

**The header** (`PanelHeader`) stands on the two columns under it. Over the board: the rounds from the left, a skull for every
round of the level, and the lives, the score and the cash to the right; both ends keep the margin a framed panel's content
has. Over the console, in its middle: the speed buttons, all of one size. A figure keeps the most room it has needed in the
level, so nothing beside it moves as it changes. In a narrow window the rounds give way first, to a few and how many more follow.

**The Waves panel and the header's strip.** Each answers one question. The panel: what do I prepare for? It shows one round
large, in words before symbols: an enemy's affixes are written under its name, and only a round of too many kinds falls
back to the board's pips, so an affix is never hidden before its round is sent. The strip: where am I in the level, and
when do the hard rounds come? It holds the round's number, since the panel is covered while a tower is selected. The panel
is as tall as its level's fullest round needs and never changes height between rounds; a round of fewer kinds draws them
larger. It has a row for each lane open in the round it shows that sends something, in the lane's colour of that round, and
none for a closed one.

**Sending a round.** While one waits, the header's pause button is Send: a strong border in Text and no fill, for it is the
next thing to do and not a state that is on. No speed is lit then; the one the round will be played at has a short line in the
voice. The panel has no prompt of its own, since it can be covered.

**The round popup** (`RoundPopup`) is the panel's picture on Raised, under Send while the panel is covered, and under the skull
of the round in play or the next one. A later round's skull only has the Rounds sheet: what it sends is not shown ahead.
It goes as the pointer leaves, since nothing in it is pointed at.

**One word for a thing.** What the player sends is a round; a wave is what a round sends down one path. Money is cash, `$` before
a number. "Credits" is a word of the code, the wave files and the developer's panels.

**A level in acts** says its act where a round is named, and nothing more: the Waves panel's and the wave panel's title carry
the act of the round they show ("Waves · …"), a round's popup has it as a line, and the strip's popup puts each act's skulls
under its name. The turn itself is one thin line, between the last skull of one act and the first of the next, and between
their lines in the wave panel's table. A level of one act shows none of it (`RoundActs`).

**Aiming a spell.** While a spell is in hand the board shows what it would do where the pointer is. What it does wears the
spell's own colour, raised until a pale one reads (`AimInk`); what the hand holds is the foreground's white: the crosshair,
the lock and the exact edge of a reach, a white hairline on a heavy rim in the spell's colour whose glow fades inwards and
leaves the enemies in it clear. The mouse pointer itself is the crosshair, so it never trails the hand; over what the spell
may not be cast on it is a red X. Near nobody is not a mistake: a spell on a unit then shows only its crosshair and the
tower that would cast. Where a cast would land nothing the reach turns red and breaks into dashes, the casting tower's arcs keep
the spell's colour, since the tower is not what fails, and a unit that may not be taken wears a red X and its reason in red beside
its name. Each shape says one thing, and no shape says two:
a rim with four darts pointing in, the spell's mark faint in its middle, is all a spell cast at a spot reaches; a dotted ring is
how far it looks for what it takes;
one outline round all of a strike's blasts is where it hurts, with a mark at the heart of each landing (a ringed dot, a larger one
for a Nuke, a four-pointed star for a Flare that calls), a thin line the plane's way from edge to edge, and the spell's mark, the
plane, where it comes in;
two rims across the board are a flight's band, a round-ended strip from the tower is a shot's way and how near it others are hurt;
four arcs with a dart in each gap lock the unit a spell would take, its name without its affixes on a dark plate after the
spell's mark, on the side the hand does not come from, and a line of dots runs to it from a pointer that is off it; the same arcs in the
spell's colour, without darts, are each of the others it would take;
the spell's mark standing see-through on a round is the stone that would stand there, and two edges along a lane are a stretch of
it: lit where an enemy must be, stronger toward the stone where a crowd would wait.
Two things move, both on the wall clock: the lock closes on each unit it takes (ADR 0056), and small chevrons
flow the way whatever is sent goes. A spell that takes no aim casts as its key goes down and shows nothing.

**A tower in the player's hand and under it.** A tower about to be placed is marked in the hand's white lines
(`HandPen`): the eight-sided foot it would stand on, and one plain ring, without a sight's ticks, at its true reach. Where
nothing builds both are red and broken under the aim's X; where only the credits fall short both are amber and broken. A
selected tower keeps its colour and wears a thin band of the hand's white round its outline, outside the enemies' band and
broader where they hold it, its reach a ring in its own colour, paled.

**Free nodes and the buy popup.** A tier's free node is an octagon, a tower's own foot (`HandMarks.eightSided`), not a tile, in every tier, Tier 0 too: it carries
the glyph of what it gives (the pictogram of its mechanic or perk, the icon of its stat for a tier that gives only
stats, or the tower's own art for that tier) and never a numeral. The numerals I to IV stand only in the tier band's strip, all one size and on one line. A
tower tile's popup shows three groups of terms: **Free**, what the tower applies from the free nodes of every tier, read
from its tree, never written by hand; **To buy**, a fixed list of at most six things its paid nodes add; and **Your
spells**, every spell its nodes may give the player to cast. Under them, two short sentences: what the tower does, then
when to build it.

**A group of terms.** Wherever a popup lists terms, it is one component (`SheetLine.TermBand`): a dim caption with a
hairline running on from it, then each term as its face with its title beside it, in as many aligned columns as the width
holds, two in a tooltip, a gap before the next group. Every entry is a term, so every one opens what it means, beside the popup. In a run of stats the values stand
under each other, and so do the units after them.

**What a popup explains.** A term's text says what the term does for the player in a sentence or two and names other terms
without their inner rules: those open on their own hover, and the full rules stand in `docs/GAMEPLAY.md`. Under an
upgrade's sentences stand only the tower's own terms (`TowerTerm`); what any enemy may carry, such as a Freeze, opens on
hover. A spell's upgrade carries the spell's name as its title, so its text doesn't name the spell again.

**Margins and flow.** Every popup, a tooltip or a question, has one padding (`TooltipPanel.PADDING_X`, `PADDING_Y`), and
every row's words start at one edge, whether a glyph or a face stands before them. A term's face is never parted from its
title by the end of a line, nor a title's words from each other, nor a number from its unit.

**The enemy popup.** An enemy that is not on the board has no health bar. Under the header, which is the tower's with the
rank in the price's place, stand its three key figures, large: health, bounty and the lives a leak costs, each opening what
it means. After its stats come its groups of terms: **Traits**, **Abilities** and **Immune to**, the last with the sign of
immunity over each face. One that does not work yet, such as a trait of a later phase, is faded with its title dimmed.

**Terms in the Info pane.** Terms stand in captioned groups on thirds of the width, on a tower and on an enemy alike. What a thing
*is* (an enemy's Traits, its Abilities but those with a gauge and what it is Immune to, what a tower Applies) is a small face with its name, and a group of these
that would be empty is left out. What is *on* it now (Buffs and Debuffs, the wider room for what there is more of: Buffs on a tower, Debuffs on an enemy) is a larger face alone, its
seconds left at the bottom left in pale blue and its count at the bottom right in white; both groups always stand, so one
that comes moves nothing. What has a gauge of its own is not named again in a group.

**The Info pane with nothing selected** shows how the game is played (`RulesSheetText`), with Dev on or off and whatever the round
does. It is read at a glance: a heading, then rules of one line each, a term in it named as in any sheet, so its hover says the
rest. All of it stands in view, with no scroll bar, at the size a game's window opens at, beside the level with the tallest Waves panel;
a new rule takes the place of one that matters less. A number in it comes from its constant, a key from `GameKey`.

**The record in the Info pane.** Under a divider, in the two columns of the stats, stands what the tower or the enemy has come to
so far. Only figures the game keeps anyway are there. An enemy's description follows it.

**The results sheet.** A card of one size at every window, centred over the board's whole room (the narrowest boards
are narrower than it), on a flat veil: Background at half strength, so the board still reads. The card is Raised with a
Border outline, its text the ramp's. Colour on it is identity or signal alone: a tower type's on its swatch and bar, the
damage types' on theirs (true damage has none and takes Text), and Problem on a Boss that got through. The small map of
the best tower's place draws the lanes grey, so the tower is its one colour. Numbers are written as the header and the Info
pane write them. Lifted, it leaves one button at the top of the board's room.

| Signal | Value | Contrast | Means |
|---|---|---|---|
| Problem | `#FF6B6B` | 7.0:1 | Can't pay, or something is wrong. Unmet gates use its neighbour `#FF7878` |
| Physical damage | `#E69646` | 8.1:1 | Physical, on every surface |
| Magic damage | `#5ABEFF` | 9.4:1 | Magic, on every surface |
| Tier III and above | `#7FD4FF` | 11.7:1 | Upgrades of these tiers |
| Tier 0 | `#E1E1E6` | 14.8:1 | What a tower has from Tier 0. Deliberately close to text: the foundation |
| Tier I | `#FFC83C` | 12.5:1 | Upgrades of Tier I |
| Tier II | `#C864FF` | 6.2:1 | Upgrades of Tier II. A border and shape colour, not for small text |
| Affixed | `#00C391` | 8.5:1 | An enemy's affixes: its pips on the board and their icons. (The one affix a body wears keeps its own matter: §8.) One colour for all of them; the pictogram says which. Nearest is the Mender, 10.2 |
| Disruption | `#EB5AC8` | 6.3:1 | Something hostile working on a tower: a jammed or blinded tower's band round its body (wider the stronger, never a corner mark) and what holds it at its foot, a jamming enemy's aura and a hex cast. 4.4:1 on the lightest floor stop |
| Hidden | `#C4CCE0` | 12.0:1 | An invisible enemy's ghost, whatever made it invisible: one pale tone for every body, so the shape says what it is and the tone says towers can't see it. 8.4:1 on the lightest floor stop |

## 5. Identities

**Towers.** "Nearest" is the closest other tower by CIEDE2000 distance (section 7).

| Tower | Value | On the lightest floor stop (`#3B2B1B`) | Nearest | Note |
|---|---|---|---|---|
| Sniper | `#A6D674` | 8.1:1 | Beacon, 20.4 | 13.7 from a heal's green, its healing ground's too |
| Burst | `#E2746C` | 4.5:1 | Mortar, 19.1 | 5.1 from Problem red, which is only ever text |
| Stormcaller | `#8496FF` | 5.0:1 | Hexer, 14.1 | |
| Hexer | `#B88AE8` | 5.1:1 | Obelisk, 11.1 | |
| Mortar | `#C39062` | 4.8:1 | Scorcher, 10.8 | 8.6 from Physical orange, which is text and numbers |
| Scorcher | `#EA862A` | 5.1:1 | Mortar, 10.8 | 4.9 from Physical orange |
| Aerie | `#5CC4E2` | 6.8:1 | Stormcaller, 22.9 | 9.8 from Magic blue |
| Obelisk | `#8F86B8` | 4.1:1 | Hexer, 11.1 | |
| Beacon | `#D8B866` | 7.1:1 | Mortar, 15.2 | |

The weakest bodies (Obelisk, Burst) also read by their lit rim; section 8's report measures body and rim under each
level's light. The three misses against text colours (Burst, Mortar, Scorcher) are accepted: a tower's art and a line
of text are never read against each other.

A pick that remakes a tower gives it a look and a colour of its own, in its panel, its mark and its selection. Nearest
here is among towers and these looks together.

| Look | Value | On the lightest floor stop | Nearest | Note |
|---|---|---|---|---|
| Ruby (Aerie) | `#D06A84` | 3.9:1 | Bloodstone, 6.2; Burst, 12.0 | For the panel, mark and selection, where its gem's red glares. On the board the gem keeps its missile's `#D0405A`. 13.5 from Problem red |
| Shade (Aerie) | `#A6E8C8` | 9.7:1 | Sniper, 16.1 | Its light, not its dark stone, which no panel could show |
| Moonstone (Aerie) | `#C8D4EA` | 9.1:1 | Soulfire, 12.8 | 9.1 from Text: any whiter and its panel reads as uncoloured |
| Bloodstone (Aerie) | `#B4707C` | 3.6:1 | Ruby, 6.2; Burst, 12.6 | Close to Ruby on purpose: it grows out of it. On the board its heart is the Ruby's gem red |
| Soulfire (Scorcher) | `#C8B4FF` | 7.4:1 | Hexer, 10.9 | |

The Obelisk's runes keep the Obelisk's colour.

**Shields.** A shield's egg is yellow, or the colour of the one damage type it takes, as the strip under a selected
enemy's health is. It closes from the feet up, and breaks into pieces of its shell.

**Casts.** An enemy's ability shows its family by shape (`CastPieces`) and what it does by colour. A leaf heals, a plate
shields, a chevron quickens, a tear calls, a gust shoves, an arrow run back rewinds, a winding wisp hexes, a splinter of
ice freezes. Five pieces close in round a caster as it winds up and fly out as it releases, strewn differently round each
caster, with a hairline ring that shows the reach; a summons' tears are drawn in instead, and whoever arrives steps out of
a tear that closes behind it. A piece is never a status sign's
shape, so one that flies over an enemy says nothing about it. The pieces take the colour of the status the ability gives
(its sign's colour), and an ability that gives none takes its family's: a heal the healing green, a ward the shield's
yellow, a boon Sprinting's mint, a hex Disruption, and a summon, a shove or a rewind its own pale tint. A new ability
needs no colour of its own. A sprinter trails straight slivers of wind, a hastened enemy crescents.

**Levels.** Each level has one card colour, from its own lanes (`withCardColor`, the first lane's by default), and its floor.
Text on the card uses the text tint, which `TextTint` computes: the lane colour lightened only as far as 7:1.
A card is a window on its level's place, a scene as large as the whole menu (`td.ui.menu`), keyed by its ground's motif. It
stands still until the pointer is on the card; then it moves and spreads over the menu out of that card, with only the
border drawn over it. A level in two acts has a scene that turns the same way, slowly and round again, so the card says before
the first tower is bought that the sides change; its sketch lays every act's lanes over each other, the main road on top, and
marks only the ends enemies come in by. A scene is dimmed under the card's words, and the dimming thins out before the edge, so no seam shows.
Why a level could not start, or what of an edit was lost, stands in Problem below the cards on a strip of the plain dark
ground, so that it reads over any scene: the level, the round, the lane and the word at fault, never all that could stand there.
A level started from a card opens out of it (`MenuLeave`): the chosen card's words and border go first, the other cards drift
away from it and fade, its place comes nearer, and the level shows through from the place's middle outward. It sets out at the
click, while the level is still made ready behind it, a part a frame. Should the level not be whole when it is to show, the way
waits there with the place still moving: a level is never seen half painted. A press of the mouse ends it, and so does a window
that changes its size.
In play the tint is the level's voice, in these places and no others: the panel titles, the selected
speed button or, while a round waits, the line under the speed it will be played at, the XP bar of a selected tower, the open panel's icon in the side bar, in the wave panel the open line, the arrow
and the switch, and in the settings the switches that are on, the chosen modes and the sliders. Every panel stays in the
ramp's greys.

| Level | Card lane | Lane colour | Text tint | Floor |
|---|---|---|---|---|
| The Amber Hive | Honey | `#F0AF28` | same (10.0:1) | `#27190E`, far `#3B2B1B` |
| The Labyrinth | Stone | `#C8AA78` | same (8.7:1) | `#201C14`, far `#2C281F` |
| The Last Hour | Glass | `#8CD7E1` | same (11.9:1) | `#131F21`, far `#1F2E31` |
| The Storm Ridge | Thunder | `#5F73EB` | `#8796F0` (7.0:1) | `#161D2B`, far `#212A3A` |
| The Rift | Violet | `#A05AE6` | `#B985ED` (7.0:1) | `#22172E`, far `#2C203B` |
| Iron Crossing | Rush | `#EB5F2D` | `#EF7C53` (7.1:1) | `#1B1D21`, far `#242528` |

## 6. What each hue already means

Look here first when a new thing needs an identity. Hue sectors are OKLCH. "Crowded" means a new colour there will be
hard to tell from its neighbours, and "open" means it has room.

| Hue | Reads as | Already means | Room |
|---|---|---|---|
| 0–30 | Red, rose | **Problem**, lives, Burst, mines, bleeding, backlash, the Ruby missile, the Sniper's aim, the Iron affix's crest | Crowded, and reserved: red says something is wrong |
| 30–60 | Orange | Scorcher, burn, ash, damage over time | Busy |
| 60–90 | Amber, gold, brown | Mortar, Beacon, **Tier I**, **physical damage**, score, ranks, many enemies | **The most crowded** |
| 90–120 | Yellow | Daze, shields | Busy |
| 120–150 | Green, lime | Sniper, healing, regeneration, poison | Busy, and split between tower and heal |
| 150–180 | Mint | Mender, sprinting, blight, Shade, **affixes** | Open |
| 180–210 | Teal | A few enemies, haste, The Last Hour's glass lane | **Open: the most room in the game** |
| 210–240 | Sky | Aerie, **Tier III and above**, frost, freeze | Some room, but it reads as cold |
| 240–270 | Blue | **magic damage**, control, chill | Crowded, and reads as magic |
| 270–300 | Periwinkle | Stormcaller, Obelisk, Soulfire, silence, several enemies, The Storm Ridge's lanes | Busy |
| 300–330 | Violet | Hexer, **Tier II**, doom, weakness, The Rift's lanes | Busy |
| 330–360 | Pink | Disruption, hexes, vulnerable | Some room, but it reads as hostile |

**Known compromises:** thunder and violet merge for colour-blind players (distance 0.9 to 2.3), so level cards rely on
their name and lane shape. Honey and stone share a hue and differ by strength (13.4). Most towers have a neighbour under
10 for some colour-blind player, which is why towers differ by shape first.

## 7. Choosing a colour

1. **Is it chrome?** Use the ramp. Stop.
2. **Is it a problem?** Use Problem. Stop.
3. **Is it good news?** Use plain text with a glyph. Stop.
4. **Does it belong to something that has a colour?** Use that thing's colour. Stop.
5. **It needs an identity of its own.** Pick from the open hues in section 6, then check it:

| Check | Floor | Why |
|---|---|---|
| Small text | at least 7:1 on the background | What today's values read at |
| Fine print beside a value | at least 5.5:1 | Secondary, and always beside something brighter |
| A shape on the board | its body or its key-lit rim at least 3:1 on each level's lightest floor stop, under that level's light | It has to read in play. `LookChecks` (section 8) measures it |
| Distance from its nearest sibling | at least 10 (CIEDE2000) | Under that, two towers or two effects look like one at a glance |
| Primaries | no channel at 0 paired with one at 255 | Section 3, rule 4 |

Then look at it in the game, beside the things it will appear with: `PreviewBoard` for the board, one `jtd-run` screenshot
for a panel. Numbers rule colours out; they don't choose one.

## 8. The board's look

The board is a lit place, not icons on a black slab: one palette per level, coloured light, values in layers, a calm
ground, and loud colour only where something just happened. The living art sheets in `docs/art` show it; its sources
are in `docs/features/shipped/FEATURE-board-look-revamp.md`.

1. **One palette per level.** A level's floor, motif, haze and light are one family (its `BoardGround` and
   `BoardLight`); what stands on it keeps its own identity beside that family.
2. **Values in layers.** Ground, what stands, effects, signals: a squinted render (`PreviewBoard`'s `squint`) shows them
   as separate bands of value.
3. **The floor is a dark, calm ground in the level's hue**, at an OKLCH lightness of about 0.23, with a faint motif and
   a faint haze toward the far (north) edge, where it leans toward the level's air colour. No darker: a boss's phase
   needs room to sink (rule 12). Its lightest stop is capped by rule 6. In place of the faint motif a finished level's floor
   bears the calm relief of its place ("A finished level's ground", below).
   Over the far edge lies a strip one cell tall that is no ground: bare, from the window's background to the floor's colour
   darkened, parted from the board by a dark line. Only what stands reaches into it; no lane, field or other ground mark does.
   On a level whose place stands things the strip holds the tops of what stands in the far rows and the place's skyline,
   which is behind every body that comes over the edge; on every other level it stays bare.
4. **Light has colour.** A thing's top face (a painted being's base coat) keeps its exact identity colour, so the
   board, the toolbar and the Info pane agree. Its shaded side leans toward the level's shadow colour and its rim toward the key light (`SceneLight`). Cast
   shadows take the shadow colour. Panels and the art sheets paint unlit.
5. **Saturation is spent.** What persists (bodies, idle life, a tower's field, what stands on a zone) stays at or under
   the most saturated tower's OKLCH chroma. A moment (what runs on the tick clock and ends), a signal and the selection
   may go to full chroma.
6. **One readability rule for what stands**: its body or its key-lit rim clears 3:1 against the floor's lightest stop,
   under every level's light.
7. **Siblings stay apart.** Towers and effects keep 10 CIEDE2000 from their nearest sibling. Enemies differ by shape
   first.
8. **Shapes separate by value, not outlines. A round mark lying on the ground means an area that acts**, so the path
   trail is dashes and its moving marks chevrons, few and steady: they travel, and neither pulse nor leave a wake. What
   stands may be round. A dark thing that would sink into a dark ground or a boss's phase gets a thin pale rim in its own
   hue on its lit side, over a body of a mid tone; a full outline is only for an enemy hidden behind another
   and for a tower the player selected or the enemies hold. A shadow
   that tells the player something is a veil lighter than every floor (`LobShadow`).
9. **Fields get gradients, objects stay flat.** A lasting zone or a field is fainter in its middle and soft along its thin,
   quiet edge. Every line on the ground (an edge, a range, a ring) is a hairline over a faint halo of its colour,
   never a heavy stroke. Rasters generated in code are fine (the ground, a kept
   picture); image files and grain are not.
10. **One motion vocabulary.** A new or changed timed visual eases through `Easing` and lasts a `MomentLength` step;
    older timings move onto the scale when they are next touched.
11. **Symbols are for the player, not things on the board.** Bars, the cast thread, the rank badge, affix pips, the
    belt's signs and beads, Silenced's bubble, plus signs, the upgrade arrow, the refund coin, the damage numbers'
    digits and a tower's gauge (as tall as a belt sign, `SymbolSize`) are drawn in `td.ui.paint.Symbols`' light: flat
    and facing the viewer, never through the camera angle, in one fixed light of their own with a crisp dark edge, the
    same on every level. Each is one bold silhouette told by outline and hue at its smallest; a stacking sign fills
    from below, a quarter a step, full and edged white at its cap. What stands in the world (bodies, fire, towers)
    takes the angle and the level's light; a Freeze's ice, a tower's ice with the arc of its time left, and a shield's egg
    face the viewer too. A status that hurts, heals or stuns is
    one crisp flat mark, without a halo, in a fixed place on the body of its own; its strength is the mark's size,
    never a number of marks. Each enemy keeps its own bars, on one dark plate narrower than its body, so a file can be
    counted by them.
12. **The dark is a boss's phase and nothing else.** Only the ground darkens, a road over a bridge with it; what stands on it keeps the level's light,
   the lanes glow, and a ground's motif opens where the boss belongs to the level. In its fight a boss shows its own
   light, cut from its own matter and lore (`BossAura`): what lies round it, wider and stronger the darker its phase,
   more of it each phase and changed in its last; what it draws in as it turns and bursts out with over the board; a
   footfall's worth as it enters; a burst as its shield breaks; and over the whole board, the largest of all, as it
   falls. No boss's moment is a thin ring, and where its own effects tell a moment it has no other. The dark sweeps out
   as the boss breaks into its phase, which the game stands still for only at the fight's last, or at each phase that has a melody
   of its own (`Phases.withLongPause`, or `withDrawnOutPause` for a few bars): then what is seen lasts as long as the melody and moves on its beats.
   Each boss's light is its own: no light of one boss is near any light of another's, and its last phase's light
   reads as a change from its first (`BossLooks`).

**Fixed looks.** What stands on the board is lit from the top left and shows its side down the screen; what lies on
the ground (zone patches, path marks, range circles, a tower's shadow) stays flat. A tower's footing and body never turn:
only a head aims. A painted being faces along its path
and steps as it walks, holding still when it stands. An Aerie's
birds and the missiles in flight are in the high air, so no missile is drawn behind a tower. A rank badge is painted upright, not turned with its enemy, and is
one size on every enemy, but for the chevrons, which shrink with a small body and go
where they would lie on a neighbour's. In a crowd a health bar that would touch the one beside it steps down a row.

**A finished level's ground.** A level that has its music lies in its place, the one its menu card shows, seen from above
(`td.ui.place`; a new one is a `Place` of its own, keyed by the ground's motif). What a place keeps to:

- **Relief** in at most five flat tones of the level's own hue, or a few of each matter's own where a place is made of several (comb,
  forest, grass, stone): few large masses, no texture. It lies in the ground's kept
  picture, so it costs no frame anything. Rule 6 holds on its lightest tone.
- **The lanes lie calm in it**: relief dies out toward a lane, and no unbroken line is as loud as a lane's dashes. A lane's
  chevron keeps 2.5:1 on what lies under the lanes.
- **Still while a wave is out.** Its life thins out within about a second of the send and comes back after the clear;
  nothing stops in the air, and what began in a wave is not shown late.
- **Alive between waves**, under every tower and signal: one loud event at a time, seconds apart. It is on the ground, and on
  a piece that stands there only as light or a speck, painted with that piece and hidden by what hides it. All of
  it but a mill's sails, which rest where a send finds them (ADR 0063), is a function of the wall clock (`*Times`), which its sounds are told by too (`PlaceStirs`), so what is seen and what is heard
  are one event. Nothing shows before its own beginning.
- **A road tells whether anybody comes by it**, on a level whose roads open round by round: open, it lies under its marks as a
  trodden bed, lighter down its middle; closed, only patches of the bed are left, with grass on them and no mark, or it lies under
  what bars it (wax, a thicket, fallen rock), so its cells look neither free nor in play. A side road shows open from the
  moment the round before its first is over: its marks come with the bed, as the spreading ground reaches them, and are all there
  at once when the round is sent, whatever the ground still shows.
- **A road is of the ground it comes over** (paving, earth, stones, worn wax): its edge is uneven, what grows beside it comes in
  over it but never reaches its middle, and where the ground changes one bed runs out while the next begins.
- **It grows with the rounds past**, never by a stored state, so a load or a jump shows it right. The next stage spreads
  from the middle of the board once the wave is over; a mark of the level's sign, as its round is sent. A game begun or loaded
  shows its own ground at once.
- **A round's end may turn the place over**, in a scene of a few seconds of the game's clock (`PlaceScene`, `TurnTimes`), only
  where that round was played to its end; loaded or jumped past, the new ground is there at once. It holds nothing up: a round
  sent into it runs the rest out in a moment. Then the ground spreads from where the place says, and what stands may turn by
  a motion of its own. A level won may turn it over too: its roads' chevrons fade for good, since nobody comes by them any more,
  what a boss's fall left lying there calms down to a dark, quiet tone of itself (`TurnTimes.quieted`), so the place that comes
  back to life is the loudest thing, and the results come only once the ground has turned.
- **It is the level's lore** and prepares its boss, and it is never like something that acts: no face, no bar, no ring,
  no enemy's colours. Rain falls between waves only, since in a fight falling drops mean a Raincloud's ground.
- **Nothing slower in a wave**; between waves a typical frame of a calm board stays under half the paint limit.
- **What stands on it stands in the scene** (ADR 0062): a house, a bridge, a wall, a peak is a piece with a foot, so a
  tower behind it is hidden by it and one before it hides it, as two towers would. What lies (a pond, a river, a field,
  a road) stays relief. A piece changes with the place's stage, never on the wall clock while a wave is out, and shows
  its state of the stage before until the spreading ground passes it, which turns it from the one look into the other. The one
  exception is what the level's boss waits in: it empties, and its light on the ground goes, as the boss steps out, in play,
  since the player sees both at once. The boss's shape in it is gone well before that, by the clock, so that it never counts as two.
- **What of a piece is ground darkens with the ground beside it**, a bridge's deck as the road it carries: by the dark as the ground
  was painted in it (`GroundPainter.dark`), never by the frame's, which the ground follows later and from one side.
- **A road may run under a piece or into it.** The piece then has a dark back and a front with the opening cut out, and
  a walker is seen in the opening and nowhere else under it: what it wears (a shield, ice, a hex) is seen and hidden with it, and its bars
  and signs stay over the piece, so it can still be counted and aimed at. A boss is never hidden: it is painted before the piece it passes under. On a bridge and under it are
  told by the road walked, never by the cell.
- **Where two lanes run on the same ground the same way, the ground bears the marks of the first alone**; where they
  only cross, both keep theirs. A road's own stretch has its marks laid for itself, one chevron at the least, however short it is. The end band and the alarm stay each lane's own.

**The flat style.** Everything on the board moves, piece by piece, to one style: clean, clear and flat, few large
masses with much care in them. The Mortar's blasts are its benchmark (`docs/art/blasts.png`, rows Normal to Cryo): whatever is
drawn or redrawn is put beside them, and the `jtd-visual-polish` skill is how it gets there. The Mortar's body is the
benchmark for a tower (`docs/art/mortar.png`): cut from eight-sided masses with straight edges (`WorkCut`), its
own colour at the part the eye goes to, dark where a mass must part from its neighbour. A head that turns keeps its tones:
its top is always the light one (`WorkCut.steadyBar`), so no broad face changes its tone in the middle of a fight; the Sniper's rifle
is the benchmark for one (`docs/art/catalogue.png`). Its rules go on from the twelve above, so a number names one rule of this section.

13. **Few large masses, each in two or three flat tones** with a crisp edge: shade, body, light. No texture, no grey
    see-through smoke, no scatter of specks. A puff may be round; a soft glow is for light alone, under or round a
    shape, never its body.
14. **One silhouette a kind**, told from its siblings without colour, and never like something else: a face, a badge, a
    plate, a string of beads.
15. **It means something.** Reach is drawn as area at its true radius. The rarer and stronger, the larger, taller and
    longer; what lands many a second is small, calm and soon gone.
16. **Motion has weight**: light first, then the body, a fast throw, a slow settling, the ground last. Every part moves
    in every frame, by less than a pixel where it is slow; nothing steps, pops, swaps or ends at once, and nothing shows before its cause.
17. **It ends whole**: it sinks, shrinks, burns out or falls apart. Two flat tones half gone show through each other, so
    what must thin goes as one picture (`ThinningLayer`).
18. **No two alike**: shapes vary with the seed, the meaning never.

The benchmark blasts depart from three of these rules, each for a moment. Any look may do as they do in the first two,
none in the third:

- Rule 9: a blast's front is a broad band while it runs out. The edge of the ground it leaves is the hairline.
- Rule 13: a puff has three tones at a time, but the fire cools through a longer ramp (`FireballArt.COOLING`), so a
  fireball shows more of them at once.
- Rule 14: a powder blast begins as a round lobed ball, which reads as a flower, and the last puffs of the normal one can
  read as a face over its dark core. Anything else that reads as one is redrawn; what the benchmarks still have of that is in
  `TODO.md`, "The benchmark looks have faults of their own", and is not to be copied.

**A tower's tier stands in its footing**, the same ladder under every tower (`WorkFooting`): a bare slab, one step, two
steps, a step in the tower's colour, and at Tier IV a gold step on the widest foot. Above it each tier changes one part of
the body toward what the tier gave.

**What happens to a tower as a tower.** Jammed or blinded, it stands in a crisp band of the disruption colour, and what holds it
stands still at its foot, cut as it stands in the ground that does it: hooked stings grip it from outside its outline and jam, broken
panes of mirror blind, one of each where both do. Sold, it goes as it stood: a barrel turns
away from the viewer while an eight-sided opening shows under the footing, then it is let down whole, dark once it is under the
ground's edge, and the ground closes over it from the edge in; built over at once, it is gone. A tower placed is solid from its first frame, its dust on the ground behind it. A
crit is three gold spikes that leap off the body, or the shell or ice round it, up and to its right, never a star.

**An enemy is round and smooth.** Against the towers' cut planes an enemy is a small faced creature in two or three clear
tones with a crisp edge: one light crescent, one shade (`Being.Style.SMOOTH`); stone is a rounded boulder, and planes are
kept for what must read as hard (horns, metal, plates, glass). The bosses and the few enemies kept painted are the
older hand. A rank is growth of the creature's own part, one part a rank, told without colour, with gold in one place at
Champion only; the badge tells the rank exactly. A flier hangs just over the ground on a faint flat shadow. Of its
affixes a body shows at most one, drawn by `AffixLooks` and seen after the creature: Iron's helm before Armored's steel
plate before Exalted's jade; the pips tell the rest. **A crimson crest means Iron and nothing else**, save on two bosses, far larger than
any Iron enemy: Talos's crest and the Citadel's plume. The owner's pick
with its numbers and must-fix faults is `docs/features/shipped/enemy-look-polish/pick.md`; the `jtd-visual-polish-of-enemy`
skill is how a new enemy gets there.

**One vocabulary for effects.** What is drawn flat is filled through `BlastPen` from `BlastShapes`, `FlatPuff`,
`FlatPieces` and `Beat`; a mass one of them has is not drawn again. What is not yet redrawn uses the older, painted set,
and a new look does not join it: what stands is built from `BeingStamps`' motifs (puff, bead,
chip, shard) in a tone of an `EffectLooks` ramp; what lies from `GroundMarks` (ring, dead zone) and `HandMarks`; a signal
from `Symbols`, flat and in their own fixed light, a damage number among them, built from the game's own digit
skeletons (`DigitShapes`), never a font; what streams leans with `Wind`. A family never paints its own puff.
The Mortar's blasts are one family with the Nuke at its head, and share `FlatPieces` with the ground a payload leaves,
which comes up as the blast over it dies down. What a blast lays on the ground shows its full-damage core and its edge
at their true radii, a Burst's too. The Stormcaller's lightning is cut from `BoltShapes`, jagged and branching; the Hexer's
smoke curls and winds: jag against curl tells the two apart in the hit and in the tail. An enemy's bolt at a tower is
neither (`CasterBoltArt`): a few long strides hooked back in the disruption colour, dark-edged, with no white heart; it
thickens toward the tower and runs into it. A dodge is two crisp lines slipping
round the body, never over it.
A Sniper's round is told by its head and by the edge of its streak: a needle, a broad slug, a torn one, a star, two
arrowheads, a spear in its shock wake. Each place of a streak thins from when the bullet passed it, so the streak closes from the
muzzle on and never fades. What a round throws out of the body it strikes flies on the way the round flew. A
Long Shot's wake says whom it strikes: a cone from its tip to its true width, which stands along the way, claps white on
the tick it hurts everyone in it and thins without closing in; one that misses does not clap. An
enemy in a Beacon's light stands in a pool of lamplight that leans toward that Beacon; a Spotlight's beam is a flat
see-through cone shaped as its lamp, and the enemy it holds stands in a soft spot of its colour. Four corners in the lamp's warm light mark the
enemy the player points out, wherever it walks.
A Mortar's shell and an Aerie's missile trail one tail each, a `TrailShape` along the way they came that closes to a
point. No tail and no smoke at a muzzle has a lump of the shot's own size, shape or tone, so one shot always reads as
one. A missile's tail is see-through and its stone solid, so a volley reads as stones, not as a chain. A shell foreshortens as it turns over the top of its arc, down to a disc where it flies
along the eye's line (`ShellBody`), so it never flips. Whatever is lobbed casts the one veil of `LobShadow` on the ground.
What flies over the board is drawn high above its own shadow, the shadow in the same veil and in its own shape, lying
on the ground under what stands, so the eye reads its height; what it lets go falls from its belly onto that shadow,
its tail never longer than the height it has lost, so it streaks along the fall and not back along the flight. A
tower's spell is cut from that tower's own matter: a light thrown from a Beacon is the same lamplight as round its
lamp, with its soft rim, and tells its time left as a brighter arc running round that rim; a stone a tower drops is
that tower's own stone, stood tall enough that its crown and mark clear an enemy it holds, its wear cut into its face
as cracks wide enough to read on a small board and as chips off its outline while its mark's light sinks, never out,
and it ends falling apart along those cracks or sinking into the ground. An Ice Shockwave is one swell of ruby ice, not a
ring: its foot is the true reach, its crest breaks forward in pale teeth, and streaks of ruby and of the Shade's green
trail behind it over the Shade's dark. It goes over what stands, so a body is swallowed and comes out in its ice, and
under the signals, so a bar in it still reads.

**A ground an enemy leaves** has one thing standing on it, told by its shape (`LeftGroundArt`): leaves heal, stone
columns harden, drops and rings are rain, whirlwinds hasten; a dome in a plate is a ward mine and a tied box a parcel, each
coming up as it arms; broken panes of mirror blind towers and hooked stings jam them, clear of
the towers they stand among. Its field is dark under a rim in the colour of what it gives. It moves only for those it works on (`ZoneStir`); rain alone always falls.

**A level's own spells** (`MoraleArt`, `BreachArt`, `BreachReturnArt`, and the hive's `AmberArt`, `HoneyArt`, `LoftArt`, `SplashArt`). Morale is one look with two directions, so which way it
goes tells whom it is for: broken discs of light with needle rays travel along the body, gold and upward off the ground
round a tower it lifts, crimson and downward on an enemy it breaks, closing on it as they land. The far half of each
passes behind the body and the near half before it. The cast sends three at once; then one follows another, faint and
slow, over a ring at the foot whose marks go out one by one with the time left. Over an enemy no ray stands up from a
disc: that is a crown.
Ground a flame has left is crust: dark, uneven plates over a glow that shows only in the cracks between them, some of
which are closed so that no plate looks like the next. Each cools on its own from when the flame left it, the cracks
narrowing and dimming, so the ground tells where the flame came from; it glows for exactly as long as it burns, then
lies black a moment. A few small flames stand on the hottest of it, never at a tower. Nothing of it shows under the
flame. A loose dragon's way has straight sides, a breath's ends in whole plates.
A loose dragon breathes with or without that ground (`DragonFireArt`): a golden fan from its mouth to a front that lies exactly as far
out as it burns, so whoever catches fire is seen to be reached by it, and tongues that keep their places on the ground and go
out behind it, since a place it has left hurts nobody. The fire falls from the sky, so it goes over whatever stands (bodies, towers,
houses, a bridge) and under the bars and signs; the dragon is parted from it by a dark edge and its own shadow. Whom it burned comes out
of it in the rim of a body in a stream, which cools.
The Breach is an opening, never a blast: the floor shatters at once over all of the true radius, like a shell under a
weight, whoever stands on it: cracks from the middle out, broken across at uneven depths, full of the rift's light, with
tongues of it rising out of them. The shards drop from the middle out into a pit whose far wall is lit from below, and
the outermost stay as its jagged rim. Its light is that of the ground it opens, louder: violet, and green once the Rift
is opened (`RiftLights.breach`); its aim wears the same light, and only its tile stays violet, as the level's other
spell's does. The taken are dragged down the middle, swung round it, turning over, shrinking and darkening. Before they
are gone new crust grows back from the rim inward, ahead of whoever walks up next, so nobody is seen to walk on air:
each shard shoots out as a white-hot needle, fills, and cools to a faceted crust that sinks back into the floor once the
taken are back. Where each comes back, at the start of its own lane as the engine named it at the cast, the floor tears
a moment before it climbs out of a flat, ragged hole at its feet, one hole round a crowd; a lane that starts off the
board shows no hole, its returned walk in as any arrival. What it does not take (a Boss, a flyer, a tower) stands over
the pit.
The hive's spells are each one stuff, told by how it moves. Amber is heavy and clear: a low, blunt nugget with two
shoulders, never one peak, which reads as a flame, light coming through its
far side and a gnat shut in it off its middle, so that it is never an eye. It drops, squashes and stands with its foot low in a
flat, clear puddle; a hairline lies as far out as it sticks. The puddle draws in and the nugget melts as its time runs out, and
threads of warm air come only in its last moments and take over at its end. Whoever takes it draws it in to the feet and is run over by it from there up, and then
wades: a puddle under it, a scalloped edge up round its feet, two spots behind (`SoakArt`), never the flat dark disc of tar.
The Honey Wall is a thick lip with a lit crest whose foot, between the drips, is the line where it takes. The lip stands at the
row of its upper edge (`HoneyDraw.row`), so whoever is in it, taken or not, and every tower stands out of it and nobody is
lost; its light and shade lie on the ground, under them. Only what stands on the place, as the queen's amber, goes under it
while it passes. The taken lean in it before all else, cut off where the honey is up round them, and stand
upright again where it sets them down. Behind it the honey thins in three tones, and its upper edge parts into beads on long
threads that slide after it, lit at their lower end.
Bowmen stand on a loft of planks and straw with a pennant over it, so the building reads manned from afar; they wait with
their bows up toward the nearest lane, and the pennant slides down its pole with their time. Their arrows fly an arc over their
shadow and stick a moment in whom or what they hit. The Pond Splash heaves up in lobes and bursts into a crown of water, which
falls back into the pond and leaves a ripple there. A clear swell runs out to the true reach: a hairline exactly there, an
uneven crest just inside it that breaks into tongues as it stops. Then it runs back as one sheet that shrinks to the pond and
brings the bodies with it; the pond brims over its bank as the water comes home, and rings run out from its middle. The
picture takes every one of these times from the spell's mark (`SplashMark`), never a time of its own. The ground dries only
once the water is home, in along a shoreline. Nobody shows wet or dazed before the swell is there, and who stands in water has
it up round their feet and a ripple before them, in the sheet as in the pond (`Drenching`). Who is wet has a cap of water on its
head, a faint puddle and falling drops: clear water, where Chill is a pale rim all round the body. A body too small for a cap
has one bright blue drop at a least size instead, and a puddle wider than itself.

What a tool can measure is measured, not tested (ADR 0025): `TowerArtSheets docs/art looks` prints `LookChecks`'
report: rule 6 for towers, enemies (each by its being's base coat) and lane chevrons on every level, rule 5 for enemy bodies and zone colours, and
rule 7 for towers. The rest of rules 5 and 7 (idle life, what stands on a zone) is judged by eye. The report also
measures, and fails nothing by it: rule 6 again on the ground of each phase a boss can bring, the share of each tower's
painted picture that is 3:1 from each floor (whole, and what stands on its footing alone, since a light footing hides a
dark body in the whole), and the tones of the effects on each floor. A low share is a question for the eye, not a
fault: a dark part may be held by a light rim. Read the report after any change to a colour, a floor or a light.
