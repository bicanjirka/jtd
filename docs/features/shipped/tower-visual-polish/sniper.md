# The Sniper's visual inventory

One row per node and per thing the tower shows whose verdict changed something; what is not listed was kept. Made for
`docs/features/shipped/FEATURE-tower-visual-polish-flat.md`, which holds the rules; the Test column's words are in `mortar.md`. "Shows
today" is what it showed before. An ID such as S3 is settled under "Decided".

## Nodes

| Tier | Node | Kind | Shows today | Test | Verdict | Part |
|---|---|---|---|---|---|---|
| 0 | Steady Aim | free | The tally at the foot; the lens whitens a step a stack, is green from 5, a ring at 10 | acts | keep the tally; **remove** the lens's colours and ring, S3 | cues |
| 0 | Ricochet: Always, On Crit | pick | A hop on an arc, alike for both | explains | redraw the hop with the shots | shots |
| I | Range | free | A longer barrel | tier | keep the length in the new body | body |
| I | Fourth Shot | ability | A magazine, the lens whitening with the count, a white ball and a glow at the muzzle when loaded; a red bullet | acts | **add** the count to the gauge; **remove** the ball, the glow and the lens's count, S1; redraw the magazine and the bullet | cues, shots |
| I | Deep Breath, Keen Eye | pick | A ring on the lens; a gold lens and a gold line along the barrel | none | **remove**, S3: the tally is as long as its stacks | cues |
| II | Sundering Rounds | free | Nothing | tier | **add** hard steel at the muzzle, S6 | body |
| II | Silver Round, Hollow Point | pick | A silver strip, an orange band on the barrel while loaded; both fly as the Fourth Shot | apart | **remove** strip and band, S1; **add** a bullet for each, S2 | cues, shots |
| III | Attack speed | free | Nothing; a gold lens at rest | tier | **add** a longer breech and bolt, S6 | body |
| III | Heavy Rounds | pick | Nothing | apart | **add** a thick barrel, S4 | body |
| III | Killing Spree | pick | In a Frenzy the rifle shakes, the ribbon turns red, a red glow, sparks and embers | acts | keep the shake and the red ribbon; **remove** glow, sparks and embers, S5 | cues |
| III | Snap Shot | ability | A cyan bullet; whether it is ready, nowhere | acts | **add** its pip, A2; redraw the bullet | cues, shots |
| IV | Pursuit | free | An amber line to the enemy it pursues | tier | **add** a second scope, S6; keep the line | body, shots |
| IV | Long Shot | ability | A pale blue line while it aims, a heavy pale bullet; whether it is ready, nowhere | acts | **add** its pip, A2; redraw the bullet | cues, shots |
| IV | Headhunter | pick | A ring and a cross on the lens and a red line while a high rank is its target; its Grudge nowhere | apart, acts | **add** five bands on the barrel that fill with the Grudge, S4; **remove** the ring, S3 | cues |
| IV | Executioner | pick | A dark red ribbon, a notch an execution, a red lens while the target can be executed; a blade's cut | apart, acts | keep; **add** the red line, S3; redraw the cut | cues, shots |

## Not a node

| Thing | Shows today | Test | Verdict | Part |
|---|---|---|---|---|
| Body | Three logs, a round green hood, a pipe of a barrel: a frog or a cucumber, not a rifle | | redraw flat: a tripod and a rifle | body |
| Tier III and IV marks | Gold balls at the muzzle and on the barrel, green balls at the shoulder | none | **remove**, S6 | body |
| Ribbon | Every Sniper's streams in the wind, always | none | **remove** but for Killing Spree, S5 | cues |
| Scan with no target | Seven degrees to each side, always | none | keep between waves, **remove** in a fight, A1 | cues |
| Lens at rest | Lit while awake | none | dark unless it singles an enemy out, A1, S3 | cues |
| Tier waiting | Nothing but the arrow | acts | `Lamp.call`, as the Mortar | cues |
| Casing, muzzle fire | A case a shot, a round white glow | none | redraw flat; the fire as the Mortar's, smaller | shots |
| Plain bullet and its trail | Cream | | redraw in the Sniper's green | shots |

## Findings

- **A bought Silver Round or Hollow Point never flew as itself:** both need Fourth Shot, whose bullet won.
- **The lens said nine things in three pixels.** Left to it is one: the enemy it singled out.
- **Heavy Rounds showed nothing where its sibling had five signs.**

## Done with the body

The rifle is `RifleCut`, its marks `SniperWorks`. A rifle asleep hangs, as before (the requester, 2026-12-20).

## Done with the cues

- **The gauge** is two rows: the rounds and the pips over the tally, which is ten strokes at the most. The lower row keeps
  its place while there are no stacks, so nothing jumps.
- **The scan** is a slow look to one side, a rest and a look back, between waves only, never under ice.
- **The Grudge's bands** fill from the muzzle back, clear of the scope's red light.

## Done with the shots

- **Each round has a head, a streak's edge and a hit of its own** (`SniperShotArt`, `SniperHitArt`); a hop flies as the round
  that made it and leaves the body it struck.
- **A Snap Shot turns the rifle** to the caster before it leaves, then back. Both spells have muzzle fire and a case, as any shot.
- **A Long Shot shows whom it strikes along its way** at its true width. **Each of several executions at once** has its own cut.
- **Scenes that show the rare ones:** a Snap Shot needs champions that cast (`script 6 champion mender`); an execution a crit
  that leaves an enemy alive, as on elites at 14 % of their health (`hurt 14`).

## Decided

By the requester on 2026-12-20. A1 to A3 are every tower's, in the feature doc's "Decisions made".

- **S1** The gauge counts to the Fourth Shot, the fourth in its round's colour: red, silver or orange. The ball and glow at
  the muzzle, the strip, the band and the lens's count go.
- **S2** Silver Round and Hollow Point fly as themselves.
- **S3** The lens lights only for an enemy the Sniper singles out, red, with the red line, for both Finishers alike.
- **S4** Heavy Rounds thickens the barrel. On it the Headhunter's Grudge fills five bands, beside the Executioner's five
  notches.
- **S5** Killing Spree alone has the ribbon, still until a Frenzy turns it red and shakes the rifle.
- **S6** Tiers: the long barrel, hard steel at the muzzle, a longer breech, a second scope. The balls go.

## Wrap-up

After a review of the whole tower:

- **A Long Shot's ground** was a pale see-through slab that read as a beam, then a dark field under a rim. Since 2026-12-24 it
  is a shock wake in the air instead (`ShockWakeArt`): the field opened after the damage, beside the shot, and closed in.
- **A ribbon turns red over four ticks** and whips at its resting length, so three of them are no red mass. It goes pale at once, with
  the shot that ends the Frenzy.
- **The scope is red only with the red line:** a Long Shot's aim and a pursuit take both.
- **A Headhunter's five bands are there from the start,** dark until the Grudge fills them: without one it looked like any Heavy Rounds.
- **The notches** keep to what a lasting colour may have.

The tile, the Info pane and the pictograms still fit: the mark is a rifle under its scope. What stays weak is in `TODO.md`, "Weak
spots of the polished Sniper".

## Lore

The base line and both Finishers' fit. No other node has a look that needs one.
