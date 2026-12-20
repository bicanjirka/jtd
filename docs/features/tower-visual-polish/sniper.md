# The Sniper's visual inventory

Made for `docs/features/FEATURE-tower-visual-polish.md`, which holds the rules. The Test column's words are in
`mortar.md`. "Shows today" is main at `bb9bef094`; files without a path are in `td.ui.tower`. An ID such as S3 is settled
under "Decided".

## Nodes

| Tier | Node | Kind | Shows today | Test | Verdict | Part |
|---|---|---|---|---|---|---|
| 0 | Steady Aim | free | The tally at the foot (`TowerGaugeFrameBuilder:76`); the lens whitens a step a stack, is green from 5, a ring at 10 (`SniperWorks:198-203`, `237-242`, `278`) | acts | keep the tally; **remove** the lens's colours and ring, S3 | cues |
| 0 | Rifling | stat | Nothing; a crit flies white (`SniperShotArt:65`) | none | keep | |
| 0 | Ricochet: Always, On Crit | pick | A hop on an arc, alike for both (`SniperEffectFrameBuilder:159`) | explains | redraw the hop with the shots | shots |
| I | Range | free | A longer barrel (`SniperWorks:134`) | tier | keep the length in the new body | body |
| I | Fourth Shot | ability | A magazine under the barrel, the lens whitening with the count, a white ball and a glow at the muzzle when loaded (`SniperWorks:172`, `231`, `283`, `340`); a red bullet | acts | **add** the count to the gauge (approved); S1: **remove** the ball, the glow and the lens's count; redraw the magazine and the bullet | cues, shots |
| I | Deep Breath | pick | Its ring on the lens at 10 stacks | none | **remove**, S3: the tally is as long as its stacks | cues |
| I | Keen Eye | pick | Gold lens, dark pupil, a gold line along the barrel at 5 stacks (`SniperWorks:276`, `326-339`) | none | **remove**, S3, as its sibling | cues |
| I | Deadeye | stat | Nothing | none | keep | |
| II | Sundering Rounds | free | Nothing on the tower | tier | **add** hard steel at the muzzle, as the Mortar's teeth for Crack, S6 | body |
| II | Exposing Crits, Hard Rounds | ability, stat | Nothing | none | keep | |
| II | Silver Round | pick | A silver strip on the barrel while loaded (`SniperWorks:333`); in flight it is the Fourth Shot's red bullet (`SniperEffectFrameBuilder:133`) | apart | **remove** the strip, S1; **add** its own bullet, S2 | cues, shots |
| II | Hollow Point | pick | An orange band on the barrel while loaded (`SniperWorks:337`); in flight as above | apart | as Silver Round, S1, S2 | cues, shots |
| III | Attack speed | free | Nothing; a gold lens at rest | tier | **add** a longer breech and bolt, S6 | body |
| III | Heavy Rounds | pick | Nothing | apart | **add** a thick barrel, S4 | body |
| III | Killing Spree | pick | In a Frenzy the rifle shakes, the ribbon turns red, a red glow, four sparks and embers (`SniperWorks:206-257`, `SniperEffectFrameBuilder:97`) | acts | keep the shake and the red ribbon; **remove** glow, sparks and embers, S5 | cues |
| III | Snap Shot | ability | A cyan bullet; whether it is ready, nowhere | acts | **add** its pip, A2; redraw the bullet | cues, shots |
| IV | Pursuit | free | An amber line to the enemy it pursues (`SniperEffectFrameBuilder:199`) | tier | **add** a second scope, S6; keep the line | body, shots |
| IV | Long Shot | ability | A pale blue line while it aims, a heavy pale bullet (`SniperEffectFrameBuilder:194`); whether it is ready, nowhere | acts | **add** its pip, A2; redraw the bullet | cues, shots |
| IV | Headhunter | pick | A ring and a cross on the lens and a red line while a high rank is its target (`SniperWorks:219`, `SniperEffectFrameBuilder:204`); its Grudge nowhere | apart, acts | **add** five bands on the barrel that fill with the Grudge, S4; **remove** the ring, S3 | cues |
| IV | Executioner | pick | A dark red ribbon, a notch on the hood an execution, up to 5, a red lens while the target can be executed (`SniperWorks:192`, `261`, `274`); a blade's cut on the enemy | apart, acts | keep; **add** the red line, S3; redraw the cut | cues, shots |

## Not a node

| Thing | Shows today | Test | Verdict | Part |
|---|---|---|---|---|
| Footing | The shared ladder | tier | keep | |
| Body | Three logs, a round green hood, a pipe of a barrel: a frog or a cucumber, not a rifle | | redraw flat: a tripod and a rifle, as before the revamp | body |
| Head | 64 facings, recoil along the aim | | keep; redraw the rifle | body |
| Tier III and IV marks | Gold balls at the muzzle and on the barrel, green balls at the shoulder (`SniperWorks:422-433`) | none | **remove**, S6 | body |
| Ribbon | Every Sniper's streams in the wind, always (`SniperWorks:259`) | none | **remove** but for Killing Spree, S5 | cues |
| Scan with no target | Seven degrees to each side, every tower that aims (`TowerSpriteFrameBuilder:134`) | none | keep between waves, **remove** in a fight, A1 | cues |
| Lens at rest | Lit while awake | none | dark unless it singles an enemy out, A1, S3 | cues |
| Tier waiting | Nothing but the arrow | acts | `Lamp.call`, as the Mortar | cues |
| Jammed, blinded | The shared glow, a sagging head, a dark lens | acts | keep | |
| Casing | One flies out a shot | none | redraw flat | shots |
| Plain bullet and its trail | Cream | | redraw in the Sniper's green (decided in `FEATURE-board-clarity.md`) | shots |
| Muzzle | A round white glow | | redraw as the Mortar's fire, smaller | shots |
| Grounds | None | | no part | |

## Findings

- **A bought Silver Round or Hollow Point never flies as itself:** both need Fourth Shot, whose bullet wins.
- **The lens says nine things in three pixels:** stacks, the Fourth Shot's count, two picks, two finishers, awake, asleep,
  jammed. Left to it is one: the enemy it singled out.
- **Nothing on the board says that a Snap Shot or a Long Shot is ready.**
- **Heavy Rounds shows nothing where its sibling has five signs.** Its Finisher's Grudge, which the player watches, shows
  in the Info pane only; the Executioner's count shows on the tower.
- The gauge has to hold three things: stacks, the Fourth Shot's count, two pips. Ten strokes and four rounds are wider
  than a gauge may be (`TowerGaugeArt.TALLY_MOST_CELLS`): two rows, drafted at 1x before anything else of the cues.
- A long barrel reaches into the next cell from Tier III; look at it in a block.

## Done with the body

On branch `polish-sniper`, worktree `C:/Users/juras/AppData/Local/Temp/claude/sniper/work`; beside it `before`, the commit
`d2c56bddf`, and `old/` and `new/` with the sheets. The rifle is `RifleCut`, its marks `SniperWorks`.

- Every row of the body, and S6. A rifle asleep hangs, as before (the requester, 2026-12-20).
- Rows of the cues done on the way, since the old body carried them: all the lens showed but the enemy singled out, which
  lights the scope red for both Finishers (S3); the ball and glow at the muzzle, the strip and the band (S1); the box of
  rounds, which is changed after the Fourth Shot; the ribbon for Killing Spree alone, the Frenzy's glow and sparks (S5); the
  notches, which are on the stock.
- **Left to the cues:** the gauge's count to the Fourth Shot (S1); the red line for the Executioner (S3); the Grudge's five
  bands on the thick barrel (S4); a Frenzy's embers, which `SniperEffectFrameBuilder` still draws (S5); the scan in a fight
  (A1); the pips (A2); `Lamp.call`. A long barrel that points down lies under the tally at its foot: look at it with the gauge.
- **Left to the shots:** as the tables say. The sight line already starts at the scope.

## Done with the cues

- Every row of the cues, A1, S1 and S3 to S5, and `Lamp.call` on the left foot of the tripod. A2 and A3 are commits of their own,
  for every tower.
- **The gauge** is two rows: the rounds and the pips over the tally, which is ten strokes at the most. The lower row keeps
  its place while there are no stacks, so nothing jumps.
- **The scan** is a slow look to one side, a rest and a look back, between waves only, never under ice. A rifle asleep is
  kept in finer facings (`SniperWorks.FACINGS_ASLEEP`), so it does not tick.
- **The Grudge's bands** fill from the muzzle back, clear of the scope's red light.
- **Left to the shots:** the gauge shows a bought Silver Round or Hollow Point, the bullet still flies as the plain Fourth
  Shot (S2); `SniperEffectFrameBuilder.roundOf` decides.
- **Since the cues the branch stands on main `170ca293b`,** which holds A2, A3, the Mortar between waves and the redrawn enemy
  grounds; `before` stays `d2c56bddf`. The stored speed base is as old: part of a difference may be the enemies'.
- **Reviewed with the shots:** the skill has one Opus review for both parts. The sheets and films are in `new/`.

## Done with the shots

- Every row of the shots, and S2. No row is left for the grounds or the abilities, so the wrap-up is next.
- **Each round has a head, a streak's edge and a hit of its own** (`SniperShotArt`, `SniperHitArt`); a hop flies as the round
  that made it and leaves the body it struck. Every shot that just landed has its trace, not only the last.
- **A Snap Shot turns the rifle** to the caster before it leaves, then back (`SniperPoses.headingOf`). Both spells now have
  muzzle fire and a case, as any shot.
- **A Long Shot shows the ground it struck along** at its true width.
- **The cut of an execution** lies over the bodies, and each of several at once has its own; only the last had one.
- **Scenes that show the rare ones:** a Snap Shot needs champions that cast (`script 6 champion mender`); an execution a crit
  that leaves an enemy alive, as on elites at 14 % of their health (`hurt 14`).
- **Reviewed with the cues** by an Opus reviewer. Left to the wrap-up: the ribbon turns red and long at once as a Frenzy starts,
  and three of them side by side are one red mass; the rifle ends its turn at a jump as it fires, as it always did.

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

## Lore

The base line and both Finishers' fit. No other node has a look that needs one.
