# Effects in the painted hand: concept art

> **The lab is gone.** These sheets are the record of the approved design. The lab that drew them was deleted once the
> revamp shipped (the commit "Delete the concept lab now that the revamp is in the game"); check out its parent to run
> it again. The living sheets are `docs/art`, rendered from the game.

Concepts for [`FEATURE-effects-visual-revamp.md`](../FEATURE-effects-visual-revamp.md). The effects are sketches
drawn by lab code; the enemies and towers beside them are the game's own beings and the tower revamp's proposed
designs, painted by the game's being painter on Iron Crossing's floor and light.

| File | Shows |
|---|---|
| `statuses.png` | Every status on a Walker at 3.5x (each ice kind its own), the same at 1x, a close-up of the belt's symbols (each stacked one filling up to its cap, and under it at its true size at 2.5x, 1.5x and 1x), how strong a chill, a fire, a poison and a heal are, the hexes' auras as they shipped (strength, sectors, Backlash's strike, over the fire), a hex beside every other border (a boon rim, a chill, the fire, the egg, the ice, the ghost, a crit shock, the Beacon's light, all at once) at 3.5x and 1x, a Doom's bite beside the revamp, its head painted in the beings' hand (R68, proposed: jaws open, then the bite, on a plain, a frozen, a shielded and a burning enemy, one with a boon rim and two other hexes, a quick bite, a weak and a lethal Doom, and the head as shipped to compare) at 3.5x and 1x, and what the body carries at once |
| `signs.png` | Where each kind of sign sits (body, rising off, held, belt, boon rim, kept over the head), the worst case with every cap and with a Hexer's focus, one sign growing stronger with its stacks, a sign landing and ending, a hidden enemy (today's ghost), and a crowd at 1x (beads), 1x with a Sniper selected, and 1.5x |
| `shots.png` | Every round, stone, orb, curse (with its glyph, Doom's the head that bites, its horns through the ring; the three side by side, in colour and without it, at 3.5x and at 1x, where they drop the ring and the Doom's horns splay), bolt, laser, shell with its trail (a payload share's too, and a fast shell's streak), missile in flight, the reveal ray and the Spotlight |
| `impacts.png` | Impacts in six frames each: stones, every shell payload with its core and edge rings, the storm and hex blasts, the shock (bones only on a crit), the execution, the crit, the miss, a shield popping, a thaw of each ice kind |
| `fire.png` | The Scorcher's Flame, Dragon's Breath, Soulfire and Wide Nozzle pouring on enemies that burn as today; the bands bare, with the Core and with Blue Flame; two streams merging; the burn after the fire; a Napalm blast catching enemies; two burning grounds merged with an enemy burning in them |
| `zones.png` | Every ground zone: the payload grounds, the enemies' grounds (the Blinding field in the disruption colour, a tower guttering in it), the Obelisk's fields, the Sundial, two Wards merged, a zone running out, the Ice Wake, the Beacon's light and Prism |
| `nuke.png` | The mushroom in six frames, fire in flat layers as the Scorcher's flame, its foot reaching almost to the blast's edge; today's whiteout beside the softened light, at its peak and half way; how bright the board gets at each speed |
| `abilities.png` | Fourteen casts in five beats (wind-up, release with its family's ring shape, what it did, after), from heals and wards to summons, the Gust, Rewind, a hex on towers and the death and self-replacing casts, each family in the colour of what it gives side by side at 1x beside the player's Frost ground, Ice Wake and Haste ground, and a support aura breathing |
| `signals.png` | Bars, the cast bar's states, the rank badges and affixes as flat symbols, a selected enemy, all of them at 1x; a selected tower with its reach and dead zone, placing (build, short of credits, blocked, guides), path marks (trail and chevrons), the upgrade arrow, the refund coin, and a jammed tower lightly (its lamp low) and hard (its lamp flaring), a glow of the disruption colour round it no wider than about 1.3 times its footing, beside a Backlash Hexer |
| `moments.png` | The tower moments the tower revamp keeps: the Sniper's casing, the carried shell, frenzy embers, muzzle smoke (the birds are on `birds.png`) |
| `birds.png` | The Aerie's birds: today's game, the third review's and the proposed, each flock in its wing poses; larger and fewer, always there, by tier at 2x and over a row of Aeries at 1x; eagles over the White tower |
| `wave.png` | A busy late wave at 1x on Iron Crossing and The Amber Hive, every family at once (shots, a stream, a blast, a chain, grounds, casts, statuses with the belt as beads, bars and badges, a jammed tower and a Backlash Hexer, a blinding field over a Mortar, three Doom bites on Iron Crossing's middle lane, the head as R68 proposes: diving, at full strength with its jaws open, biting), and Iron Crossing at 2x: does the board stay legible |

The lab lives in `.claude/skills/run-jtd/td/ui/enemy`. `EffectConcepts` holds the vocabulary (puff, tongue, fire,
flash, bead, sliver, shard; glow, ring, field, scorch on the ground). The families are `SignConcepts`,
`ShotConcepts`, `ImpactConcepts`, `FireConcepts`, `ZoneConcepts`, `NukeConcepts`, `AerieConcepts`, `AbilityConcepts` and
`SignalConcepts`, `SymbolConcepts` draws the signals as flat symbols, and `EffectConceptSheets` and `BoardSheets` lay out
the sheets, `WaveConcepts` the busy wave. It also needs the tower lab (`TowerConcepts`,
`TowerArtGame`). With run-jtd's `$CP` (its `SKILL.md`):

```bash
java -Djava.awt.headless=true -cp "$CP" td.ui.enemy.EffectConceptSheets docs/features/shipped/effects-visual-revamp-art [statuses] [signs] [shots] [impacts] [fire] [zones] [nuke] [abilities] [signals] [moments] [birds] [wave]
```

With no name, it renders all twelve sheets.
