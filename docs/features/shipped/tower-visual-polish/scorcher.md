# The Scorcher's visual inventory

One row per node and per thing the tower shows whose verdict changed something; what is not listed was kept. Made for
`docs/features/shipped/FEATURE-tower-visual-polish-flat.md`, which holds the rules; the Test column's words are in `mortar.md`. "Shows
today" is what it showed before, on main at `bb9bef094`; files without a path are in `td.ui.tower`. An ID such as C3 is
settled under "Decided".

## Nodes

| Tier | Node | Kind | Shows today | Test | Verdict | Part |
|---|---|---|---|---|---|---|
| 0 | Oil | free | An orange ball, furnace and tank in one, with a nozzle (`ScorcherWorks:206`); its fire | apart | **add** an oil drum as the body, the gun on top, C1; the fire shipped | body |
| I | Singe | free | Nothing | tier | **add** a hot copper ring at the nozzle, C6 | body |
| I | Wide Nozzle | stat | A flat fan of a nozzle (`ScorcherWorks:271`), none on the Dragon; a wider fire | explains | keep, on every captive, which the one gun of C1 gives | body |
| II | Faster refill | free | Nothing | tier | **add** a steel pump under the gun, C6, C11 | body |
| II | Daemon's Blood | pick | A dark tank and footing, a violet bead (`ScorcherWorks:210`, `278`); violet fire | apart | **add** the Daemon as the body, C1; the dark tank goes | body |
| II | Dragon's Breath | pick | A dragon's head in the nozzle's place (`ScorcherWorks:297`); scaled fire | apart | **add** the Dragon as the body, **remove** the head, C1 | body |
| II | Yeti's Breath | pick | Nothing on the tower; cold fire | apart | **add** the Yeti as the body, C1 | body |
| III | Bigger tank, faster refill, hotter | free | Nothing | tier | **add** a bigger drum, or a bigger creature, C6 | body |
| III, IV | Golden Flame, Blue Flame | ability | Gold, then blue in the fire (`FlameArt:190`); Blue alone also on pilot and eyes (`ScorcherWorks:182`) | explains | the fire shipped; **remove** the blue pilot, A1 | cues |
| III | Torment | pick | A gold crown of eight spikes (`ScorcherWorks:232`) | none | **remove**, C3 | body |
| III | Terror | pick | A molten band and a pool of slag (`ScorcherWorks:240`) | none | **remove**, C3 | body |
| III | Cold Snap | pick | A frost canister on a pipe (`ScorcherWorks:247`) | none | **remove**, C3 | body |
| IV | Singe doubled | free | Nothing | tier | **add** a second ring, C6 | body |
| IV | Possession | pick | Nothing: an enemy catches Soulfire with no cause seen | explains | **add** a flame that leaps from the dead to the next, C5 | shots |
| IV | Shatter | pick | Ten frost slivers (`ScorcherEffectFrameBuilder:231`), the Aerie's too | explains | redraw once for both | shots |
| IV | Unchained | ability | Whether it is ready, nowhere; the captive appears over a crowd, the tower as before (`CaptiveArt`) | acts | **add** readiness on the creature, the empty stand and its way there and back, C4; its pip, A2: done; redraw the three | cues, abilities |

## Not a node

| Thing | Shows today | Test | Verdict | Part |
|---|---|---|---|---|
| Body | A ball with a joint and a pipe; at Tier IV two more balls (`ScorcherWorks:215`) | | redraw flat: one gun on four bodies, C1; **remove** the balls, C6 | body |
| Nozzle | 64 facings, turned aside and shorter up the screen | | keep; redraw | body |
| Pilot flame | A bead asleep, a flame awake, in five colours by node (`ScorcherWorks:181-195`) | none | **remove**, A1: the tip is dark until it pours | cues |
| While it pours | The belly swells, two orange vents light in front (`ScorcherWorks:221`): two eyes in a round face | explains | redraw: the drum or the creature is seen drained; no eyes but a creature's | cues |
| Tank's bar | Orange for every fuel (`TowerGaugeArt:81`) | acts | redraw in the fuel's colour | cues |
| Steam as the stream ends | Puffs of the older set | explains | redraw, the Mortar's | shots |
| Glow at the nozzle | A white halo over nozzle and fire's foot (`FlameArt:226`) | | shipped; smaller and weaker, as the Mortar's is now, C7 | shots |
| Soul Hunt | A flat devil's face 0.7 cells wide, there at once; rises and fades | | redraw | abilities |
| Dragon's flight | A bent paper dart 1.2 cells across; the 1.25 cells it burns to each side are not drawn; gone at once | | redraw with its true reach | abilities |
| Whiteout | A disc to its true reach, a pale ball of a head | | redraw | abilities |

## The captive under the gun

The requester's idea, 2026-12-20, from a first one of a tank beside the tower: the body is the fuel. One gun, with the same
nozzle, rings and hose for all, stands on an oil drum, and on the captive once its fuel is bought. Rough sketch, approved as
the direction and no more: `scorcher-sketch.png`, with small copies at true size.

- **Daemon:** bent under the gun, horns and folded wings to the sides. **Dragon:** coiled round the slab, saddled, its head at
  the front. **Yeti:** the gun strapped to its back, fists on the ground.
- **How calm.** Between waves it breathes. In a fight it moves only while it is drained, with the stream. With Strain full it
  raises its head, eyes lit: the one light on the tower, since it is what the player waits for.
- **While it is loose** the gun stands on an empty stand with broken chains.
- **To draft first,** in `body`: the four moving, at 1x and in a dense block, which the requester sees before anything is polished.
  What may fail: a creature taken for an enemy; the Dragon's coil and tail leaving the cell; the gun hiding the face as it
  turns down the screen.

## Findings

- **The captives are unequal:** one remakes the tower, one the nozzle, one shows nothing.
- **Their Power picks are no choice,** one to each captive, yet wear the loudest marks of the tower.
- **The eyes:** the vents and the belly's crease make a pumpkin's face while it pours.
- The fire itself, all four and both middles, needs no change.

## Done with the body

The gun, its mount and hose and the measures are `ScorcherCut`, what it stands on `ScorcherBodies`, the works `ScorcherWorks`.
Every body puts the gun at the same height at a tier, so the stream's anchors do not depend on the captive.

- **The gun:** a dark pipe to a steel mouth, a dark fan flaring from the pipe for Wide Nozzle. Tiers: a finned copper collar,
  a broad steel pump under the gun, a bigger body, a second collar apart from the first. No hose. Aimed up the screen it turns aside and shortens,
  the Dragon's too now; straight up it still stands (`TODO.md`).
- **One kit for all four.** Bodies of rounded faceted lumps, limbs and sheets (`CaptiveCut`), each creature turned toward the
  viewer's left so its face stays clear of the gun as it aims down the screen; one eye, pale and cold with a dark pupil
  (a lit eye is kept for Unchained ready, C4); one horn colour; one leather; one chain to a ring on the footing.
- **The drum** is orange with dark hoops, chained to the footing; at Tier III a third hoop and a spare can in front.
  **The Daemon** kneels, its horns rising and sweeping back, slanted eyes under a scowling brow, bat wings spread out and
  back either side of the mount; at Tier III bigger horns, wider wings and a tail. **The Dragon** lies in two turns, the lower one darker, rising to a saddle,
  three spikes on its back, its head in profile toward the viewer's left with a long snout and swept horns, chained by a
  collar; at Tier III a crest of six spikes and longer horns. **The Yeti** is the Yeti enemy's kin, pale blue with a dark
  blue face and two fangs, squatting on its fists, belted, a strap over its shoulder to the gun on its back; at Tier III a
  shaggy mane.
- Drawn by three hands: the owner chose the style of an agent's second set, then had a third agent redraw the Dragon, the
  Yeti and the drum in it after the first hand's designs (C9, C10). The sets set aside, the former branches
  `scorcher-alt` and `scorcher-unify`, are in the bundle `jtd-scorcher-drafts-2026-12-23.bundle` of the owner's
  `jtd-backups` folder, with a picture of them beside the shipped set.
- The drum and the captives stood still in this part; `cues` and `abilities` took the rest.
- The Power picks' crown, slag and canister and their cues are gone; so are the dragon's head of a nozzle and the balls.
- Speed: today's build and this one timed in turn, three pairs and one with a Tier III Dragon placed: tick, frame build
  and paint within the noise of each other. No base was stored: the machine was refused it while hot.

## Done with the cues

- **No pilot** (A1): the tip is dark until it pours, white-hot while it does, and cools to iron over the refill. Blue Flame no
  longer shows on the tower; its blue is in the fire.
- **The eyes light** in the fire's colour, violet, amber or ice, once the Strain is nearly in (C4): a steady lamp,
  the one on the tower a player waits for. Raising the head would be a second body; the light alone was enough at 1x.
- **The tank's bar** is the fuel's colour: orange for oil and the Dragon's breath, violet for the Daemon's blood, ice for the
  Yeti's.
- **Between waves a captive breathes:** the gun on its back rises and settles, slowly, fading as the tower wakes. The drum
  stands still: oil does not breathe, and the feature doc's open question on a Scorcher on oil is answered so, for the owner
  to overrule.
- **No drained look while it pours:** the swelling ball and its two vents went with the body, and the bar in the fuel's
  colour tells how drained it is. A body that sags with the tank would pull the gun off its stream.
- Nothing here adds a kept picture: the eyes are one lamp and the breath slides the gun.

## Done with the shots

- **Possession leaps** (C5): a tongue of Soulfire lifts off the carrier that fell, arcs over and sinks into its heir, so the
  heir's fire has a cause. The tower keeps each leap a moment for the board (`PossessionLeaps`).
- **A Shatter** throws flat shards of its ice, lit on top and dark beneath, up out of the frozen enemy; they turn as they fly
  and land at the burst's reach, then fade. One art for the Scorcher and the Aerie, in the tone of the ice that burst.
- **The steam** as a stream ends is a few thin flat blades shooting up off the tip, the way the Mortar's pump hisses.
- **The glow at the nozzle** is smaller and weaker (C7), and so is the white-hot tip that cools over the refill.
- `grounds` has nothing left: Scorched Earth shipped.

## Done with the abilities

- **While its captive is loose** the gun stands on a bare iron post, the two chains it broke lying on the footing; its eyes
  no longer light and it no longer breathes (C4). Its way out and back is in "Going and coming back".
- **Soul Hunt:** the Daemon's head as it is under the gun, faceted and horned, its eyes lit, riding its prey on a tongue
  of Soulfire. Every leap is quick, since it pours from the moment it leaps, and a long
  one arcs higher.
- **The Whiteout:** the Yeti's head, its fur in tufts, with its dark blue face, lit eyes and roaring mouth, over the
  ground its storm reaches; the gusts' rings as they shipped.
- **The Dragon's flight:** the red Dragon seen from above, wings spread, tail barbed, horned, over the fire it breathes.
  Redrawn on 2026-12-30: the fire was a dim swath from its middle back, while it burns as far ahead of it as to its sides. Now its
  front lies at that reach all round and its tongues go out on the ground behind it, with Scorched Earth or without.
  It falls from the sky, over bodies, towers and houses and under the bars (the owner, 2026-12-30).
  Whom it burned comes out of it in the rim the stream gives a body, cooling; no outline shows through the fire (the owner).

## The touch-up round

The owner reopened the approved body on 2026-12-21 (C11). An Opus reviewer read every film and sheet, and its findings
were fixed: a return that stopped short of the stand, then a bare beat and a pop; a Dragon that swapped out in one frame; a
burst that read as a range ring; a storm that spread before its Yeti landed; a pump that did not show.

- **The Daemon:** both horns show, rising and sweeping back; slanted eyes under a brow; bat wings spread nearly flat, so
  the board's view from above shows their skin.
- **Tiers 0 to II:** Tier I a finned copper collar at the nozzle, Tier II a broad steel pump under the gun. The hose is gone.
- **Calmer:** the Wide Nozzle fan is flat dark steel, and the Yeti's fur a step darker.
- **Break-out and return:** redrawn on 2026-12-24, see "Going and coming back".
- **Shatter:** each shard flies anywhere within its own share of the round, so the burst is uneven but never one-sided.
- **The Info pane's tank bar** fills in the fire's colour, as the board's bar does.
- **The flame leaves the nozzle:** the cone stays on the ground, but the drawn flame starts at the raised nozzle and comes
  down to the cone at its reach. Aimed down the screen, its first stretch is painted over its own tower.
- Speed: tick, frame build and paint level with the landed build, timed in turn, and within every limit with `--full`.

## Going and coming back

Redrawn on 2026-12-24 (C12): the leaps out and home crossed the board like thrown toys, the Dragon dashed backwards to where
its flight began, an enemy was hurt before anything had come to it, and every captive swapped bodies as it landed.

- **It vanishes on its stand,** without moving: it flashes in its fire's pale heart, falls in on itself, and a flame, a flurry of
  snow or sparks burst off it.
- **Its spell begins 0.2 s after the cast,** a delay of the game (`LeavingCaptive`): the Daemon bursts out of its fire on its
  prey, the Yeti out of the snow in its storm, and the Dragon glides in from off the board. The spell's sound begins with it.
- **At the end** the Daemon vanishes from its last prey, the Yeti roars first, and the Dragon flies on until it is out of sight.
- **It forms again on its stand** over 0.8 s, under the gun and in the pose it keeps there: Soulfire or snow rises and the
  body stands below it; an ember winds round the post and the Dragon's coils lie where it has been, its head last. The gun
  gives once as the captive takes it on its back.
- A wave's end cuts a captive short where it is, without the Yeti's roar, and it forms again as after any spell. A cast as
  it forms is allowed: it vanishes again.

## Wrap-up

- **The Fable review** of the whole tower found a Soul Hunt seen for a moment only, a Possession leap too small to see in
  play, a Dragon's swath of boxes, a breath and a steam under a pixel at 1x, a loose Daemon and Yeti unlike the ones
  under the gun, and Shatters alike on every enemy one stream burst: all fixed. What it found in the approved body, and
  the weak spots left, are in `TODO.md`, "Weak spots of the polished Scorcher".
- **Speed:** within every limit with `--full`; a Possession Scorcher placed is no slower than before the work, and a loose
  captive, a leap or a Shatter costs about a hundredth of a millisecond a frame.
- **Live:** a Daemon Scorcher's tile, Info pane and pictograms as before, which still fit; in play its head hunts across
  the board while the stand stands empty.

## Decided

By the requester on 2026-12-20. A1 to A3 are every tower's, in the feature doc's "Decisions made".

- **C1** One gun for all; the body under it is an oil drum or the captive, chained. The Dragon's head of a nozzle goes.
- **C2** No furnace stands apart any more, so none is dark with the Daemon.
- **C3** The crown, the slag and the canister go.
- **C4** The creature raises its head, eyes lit, when Unchained is ready, leaves its chain and comes back to it.
- **C5** Possession's flame leaps where the player sees it.
- **C6** Tiers: a copper ring at the nozzle, a thicker hose, a bigger drum or creature, a second ring. The balls go.
- **C7** A smaller glow at the nozzle. Changes a shipped look.
- **C8** The body's moving draft, as `Done with the body` describes it (2026-12-20).
- **C9** Of two sets of captives, the second hand's Daemon and the first's Dragon and Yeti (2026-12-20).
- **C10** The second hand's style for all four fuels; a third hand redraws the Dragon, the Yeti and the drum in it (2026-12-21).
- **C11** The approved body is reopened: a new Daemon, tiers told apart, no hose, a calmer fan and Yeti, a drawn break-out
  and return, Shatter's shards not like a dial, the Info pane's bar in the fire's colour, the flame leaving the nozzle. The
  gun keeps pouring its captive's fire while the captive is loose (2026-12-21).
- **C12** A captive vanishes on its stand and forms again there, slowly; it no longer leaps out and home. Its spell begins
  0.2 s after the cast (2026-12-24).

## Lore

Changed in `docs/CONTENT.md` for C1: the captive is chained under the gun, and the Daemon's line lost its dark furnace.
