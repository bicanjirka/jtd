# Tower visual revamp: concept art

> **The lab is gone.** These sheets are the record of the approved design. The lab that drew them was deleted once the
> revamp shipped (the commit "Delete the concept lab now that the revamp is in the game"); check out its parent to run
> it again. The living sheets are `docs/art`, rendered from the game.

Concepts for [`FEATURE-tower-visual-revamp.md`](../FEATURE-tower-visual-revamp.md). The proposed towers are sketches
drawn by lab code and painted by the game's own being painter; today's towers and the enemies beside them are the
game's own.

| File | Shows |
|---|---|
| `lineup.png` | Today's towers, the proposed ones at Tier II and at Tier IV, under the same enemies, at 1x on two floors and at 2.5x |
| `board.png` | Full boards as a player sees them: many towers of mixed looks, Tiers 0 to IV and forks, on the cells of Iron Crossing and The Amber Hive at 1x with the levels' enemies walking between them, and a 2x crop; to judge whether a full board is calm or busy |
| `tiers.png` | Every tower at today's Tiers 0 to III and the proposed 0 to IV |
| `forks.png` | The looks a fork gives, at today's Tier III and the proposed III and IV; the White tower and the blend of Ruby and Shade, looks of Tier IV nodes |
| `picks.png` | What a pick shows on its tower (the Storm and Loading and Burning picks, the Hexer's hexes, the Prism, the Obelisk's runes) at Tier III with its 1x picture, and at Tier IV |
| `aeries.png` | The Aerie family (Aerie, Ruby, Shade, and the White tower and the blend as Tier IV node looks): today's Tiers 0 to III, the proposed 0 to IV with the nest of eggs (three places, five at Tier II, seven from III) and today's birds, and Tier III at 1x |
| `nests.png` | The nest of eggs on every Aerie look: three, five and seven places (the White tower seven, nine and eleven), sending one, two spent, Rich Brood, a Release ready, Hatching, and at 1x |
| `cues.png` | Every cue a tower's picture shows today (`TowerCue`, focus stacks, frenzy): today's tower with it and the proposal with it |
| `nodes.png` | Proposed looks for nodes and states that show nothing today, and the Mortar's rack and pump kept: without and with |
| `motion.png` | Six frames each of waking and of every tower's act (the Mortar's pump, the Stormcaller's discharge, the Hexer's cast, the Aerie's launch, a Knell, a Beacon's pulse...), the Mortar's reload, the Sniper's magazine change and a tier rising |
| `life.gif` | The seven towers waking, aiming and firing as enemies pass, the Aerie's birds (today's) leaving as it wakes |

The lab is `TowerConcepts` (the designs) and `TowerConceptSheets` (the sheets) in
`.claude/skills/run-jtd/td/ui/enemy`. With run-jtd's `$CP` (its `SKILL.md`):

```bash
java -Djava.awt.headless=true -cp "$CP" td.ui.enemy.TowerConceptSheets docs/features/shipped/tower-visual-revamp-art [lineup] [board] [tiers] [forks] [aeries] [nests] [picks] [cues] [nodes] [motion] [gif] [bench] [close]
```

No name renders the ten sheets; `gif` adds `life.gif`; `bench` prints each look's masses by tier and what painting
its picture once costs; `close` writes a working sheet of every look at Tiers III and IV at 5x, not kept here.
