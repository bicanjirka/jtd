# Effects in the painted hand: concept art

Concepts for [`FEATURE-effects-visual-revamp.md`](../FEATURE-effects-visual-revamp.md). The effects are sketches
drawn by lab code; the enemies and towers beside them are the game's own beings and the tower revamp's proposed
designs, painted by the game's being painter on Iron Crossing's floor and light.

| File | Shows |
|---|---|
| `statuses.png` | Every status on a Walker at 3.5x (each ice kind its own), the same at 1x, a close-up of the belt's symbols (each stacked one filling up to its cap), how strong a chill, a fire, a poison and a heal are, and what the body carries at once |
| `signs.png` | Where each kind of sign sits (body, rising off, held, belt, boon rim, kept over the head), the worst case with every cap and with a Hexer's focus, one sign growing stronger with its stacks, a sign landing and ending, a hidden enemy (today's ghost), and a crowd at 1x (beads), 1x with a Sniper selected, and 1.5x |
| `shots.png` | Every round, stone, orb, curse (with its glyph), bolt, laser, shell with its trail (a payload share's too, and a fast shell's streak), missile in flight, the reveal ray and the Spotlight |
| `impacts.png` | Impacts in six frames each: stones, every shell payload with its core and edge rings, the storm and hex blasts, the shock (bones only on a crit), the execution, the crit, the miss, a shield popping, a thaw of each ice kind |
| `fire.png` | The Scorcher's Flame, Dragon's Breath, Soulfire and Wide Nozzle pouring on enemies that burn as today; the bands bare, with the Core and with Blue Flame; two streams merging; the burn after the fire; a Napalm blast catching enemies; two burning grounds merged with an enemy burning in them |
| `zones.png` | Every ground zone: the payload grounds, the enemies' grounds, the Obelisk's fields, the Sundial, two Wards merged, a zone running out, the Ice Wake, the Beacon's light and Prism |
| `nuke.png` | The mushroom in six frames, fire in flat layers as the Scorcher's flame, its foot reaching almost to the blast's edge; today's whiteout beside the softened light, at its peak and half way; how bright the board gets at each speed |
| `abilities.png` | Fourteen casts in five beats (wind-up, release with its family's ring shape, what it did, after), from heals and wards to summons, the Gust, Rewind, a hex on towers and the death and self-replacing casts, and a support aura breathing |
| `signals.png` | Bars, the cast bar's states, the rank badges and affixes as flat symbols, a selected enemy, all of them at 1x; a selected tower with its reach and dead zone, placing (build, short of credits, blocked, guides), path marks (trail and chevrons), the upgrade arrow, the refund coin and a jammed tower |
| `moments.png` | The tower moments the tower revamp keeps: the Sniper's casing, the carried shell, frenzy embers, muzzle smoke (the birds are on `birds.png`) |
| `birds.png` | The Aerie's birds: today's game, the third review's and the proposed, each flock in its wing poses; larger and fewer, always there, by tier at 2x and over a row of Aeries at 1x; eagles over the White tower |

The lab lives in `.claude/skills/run-jtd/td/ui/enemy`. `EffectConcepts` holds the vocabulary (puff, tongue, fire,
flash, bead, sliver, shard; glow, ring, field, scorch on the ground). The families are `SignConcepts`,
`ShotConcepts`, `ImpactConcepts`, `FireConcepts`, `ZoneConcepts`, `NukeConcepts`, `AerieConcepts`, `AbilityConcepts` and
`SignalConcepts`, `SymbolConcepts` draws the signals as flat symbols, and `EffectConceptSheets` and `BoardSheets` lay out
the sheets. It also needs the tower lab (`TowerConcepts`,
`TowerArtGame`). With run-jtd's `$CP` (its `SKILL.md`):

```bash
java -Djava.awt.headless=true -cp "$CP" td.ui.enemy.EffectConceptSheets docs/features/effects-visual-revamp-art [statuses] [signs] [shots] [impacts] [fire] [zones] [nuke] [abilities] [signals] [moments] [birds]
```

With no name, it renders all eleven sheets.
