# Feature Request: Hex auras

## Summary

A hexed enemy glows with its hex instead of wearing a rune above it: a soft aura in the hex's colour hugging its
outline all round. The aura tells how strong the hex is, by what each hex does. A Doom ends in a demon's head that
dives from above and bites the enemy as the Doom pays out. The board gets cleaner; the hexes read better.

Art: [`hex-aura-art/`](hex-aura-art/), each sheet at board size (`-1x`) and 3x. The sheets are drawn in a scratch
lab, not by the game: they fix the look, not the code.

- `lane-*.png`: today and the aura on a lane of eight enemies under every outline effect at once (washes, a crit
  shock, the fire, one to three hexes).
- `intensity-*.png`: each hex's aura at three sample strengths; Backlash's blink at a small and a big strike.
- `doom-head-*.png`: the Doom's head through its life, on a big and a small being, with a small and a big payout.

## Current state (what exists today)

- The Hexer (a Burst fork) casts three hexes: **Doom** (when it ends, a share of all the damage the enemy took
  meanwhile hits it again as shadow damage; Reckoning raises the share; when its carrier is killed it jumps to the
  nearest enemy with what it recorded, merging with a Doom already there), **Blight** (Poison and a slow that grows
  steadily over its time; a recast starts over and never slows less; a jump carries the slow it had grown to) and
  **Backlash** (heals, shields and regeneration on the enemy land as damage instead).
- A hexed enemy shows one rune per hex in a row above it (`EnemyFrameBuilder.runes()`, `HexRuneDraw`, painted by
  `SpellPainter.paintRune` through `HexRunePainter`). A startup check fails when a hex `EffectKind` has no rune.
- What the auras would show lives in different places. An effect's remaining time is on the enemy. Doom's recorded
  damage is in the casting Hexer's `HexLedger`, not on the enemy. Blight's grown slow is on its effect. A Backlash
  strike is seen only by the enemy's `MobObserver` (`dealing(BACKLASH)`). Regeneration under Backlash strikes in
  small whole units, often.
- A Doom also ends early if its effects are cleared (only the dev panel does that today): the ledger pays it out the
  tick it notices, with no warning.
- Hex colours are in `MarkerLooks`: Doom violet, Blight green, Backlash pink. Blight's green sits next to the Poison
  wash's, and a Blight always brings a Poison.
- Other outline effects: the Poison and Chill washes (Chill with a pale rim inside the outline), the Stormcaller's
  shock (dark body, bones on a crit, a blue rim and arcs along the outline), the Scorcher's fire (dark body, hot rim,
  tongues) and the Mortar's Nuke (dark body). Each draws its own outline today; the fire hides a shock on the same
  enemy.
- `EnemyEmissionLook` is the existing family of borderless effect emissions (Burn, Poison, Heal and others), on the
  wall clock.
- The performance harness buys the first offered upgrade at every tower, so its Bursts become Stormcallers, never
  Hexers: no hex visual is measured today. Paint p99 is about 8.3 of 10 ms, frame allocation about 475 of 512 KB.

## What this feature adds

1. **The aura replaces the runes.** A soft glow in the hex's colour lies just outside the enemy's outline, all round
   it, with no hard edge, and fades into the ground. It never covers the body. Several hexes share it: each takes an
   equal sector round the body, the sectors blending where they meet.
2. **Its strength shows the hex's, continuously.** A weak aura is fainter and narrower, never gone. Each hex in its
   own sector at its own strength, each a share that is full at 1:
   - **Doom** by what it will pay out against the carrier's maximum health: full when the bite alone would kill it
     from full health. A jump brings its record, and so its strength, to the new carrier.
   - **Blight** by its slow in percent, against the slow it grows to at its end.
   - **Backlash** steady, and it **blinks** when it strikes: the aura flares out with a pale edge, brighter and wider
     for a bigger strike, measured as the strike against the carrier's maximum health.
3. **Doom's bite.** In the last 0.75 s before a Doom pays out, a demon's head dives from above the enemy: two
   swept horns, glowing slit eyes, a jaw that opens as it comes, so that the enemy stands inside its open mouth; the
   jaws snap shut on the tick the Doom's hit lands, flash, and the head dissolves within a beat. Its size, the glow of
   its eyes and the flash follow the Doom's strength. The head is flat dark masses with a soft violet glow behind,
   no line work. The aura goes out with the bite.
4. **Stacking stays legible.** On one enemy under several outline effects, each stays apparent: washes stay inside
   the body; the shock's dark beat and bones show through the fire while the fire keeps its burn; arcs and rims sit
   on the outline; the aura sits outside everything, over the fire's flames, so a burning hexed enemy still shows
   its hex.
5. **Blight turns teal** (the sheets use about `(70, 214, 168)`), so its aura and icon stop reading as Poison.

Out of scope: new hexes, any change to what a hex does or its numbers, the dev panel.

## Interconnections

- The fire-and-shock blending (item 4) was agreed in the same review: an arc crit on a burning enemy shows the
  shock's bones while the fire still shows its burn. It belongs to this request because the aura's place in the
  stack depends on it.
- The Obelisk's Deep Toll has a rune of its own (an open item in `TODO.md`): it is not a hex rune and stays.
- No player doc describes the hex runes today; `docs/GAMEPLAY.md` gains a line on reading the auras.

## Constraints and open risks

- **Paint budget.** Three soft strokes and a cut-out per enemy per frame, drawn live, would not fit 1.7 ms of
  headroom for a fully hexed wave. Bodies are already kept pictures per outline; an aura whose strength moves
  continuously multiplies what would have to be kept. A blink and a diving head are short-lived, but a big wave can
  have many at once.
- **Unmeasured.** The harness has no Hexers. A loadout that hexes the board (as `zones` and `beacons` exist) is
  needed before the paint and allocation of this can be judged, and should measure today's runes first as the
  baseline.
- **Anticipating the bite.** The head starts before the payout, which is known only from the Doom's remaining time.
  A Doom that ends early (cleared) or whose carrier dies under the diving head breaks that: the bite must not land
  on an enemy that took no hit, and the jumped Doom must not carry a half-dived head.
- **Doom's record crosses packages.** The record is the Hexer's, on the game loop; the frame needs it per enemy.
  Two Hexers can each hold a Doom record (a jump merges them on one enemy).
- **Backlash strikes are frequent and small** with regeneration: a blink per strike would strobe. A run of strikes
  has to read as one steadier flare.
- **Threading and the frame pipeline:** what the aura shows is game state crossing to the frame build; the
  standing rules in `CLAUDE.md` apply. Every hex must keep a look: a hex `EffectKind` without an aura colour fails at
  startup, as one without a rune does today.
- **Clarity at board size is the test.** The sheets at 1x are the reference; at 1x a Doom aura on The Rift's violet
  floor was the weakest case seen.
- Looks get no tests (ADR 0025). What decides something does: which enemies carry which hex at which strength
  reaching the frame is a figure the player reads.

## Decisions made

- **Aura, not a band, a crescent, a ground sigil, soul motes or an inner light.** Each was mocked: the band was a
  hard neon edge, the crescent left one hex half-surrounding its enemy, the sigil read as a selection ring and
  sprawled, the motes read as confetti, the inner light vanished at 1x and muddied with Poison.
- **A demon's head diving from above.** A maw rising from the enemy's shadow was mocked first and rejected as ugly:
  two crescents of teeth read as neither a mouth nor a creature. A skull would clash with the shock's crit, where
  bones already mean "struck through"; an hourglass reads as a timer, not a payout. The head is kept to a few flat
  masses (brow, horns, jaw, two eyes) so it fits the art style and reads at 1x.
- **0.75 s** from the head appearing to the bite, the bite on the payout tick.
- **Strength is a share of the carrier's maximum health** for Doom and Backlash, and of the full slow for Blight:
  continuous, never a count of steps. Planning may draw it in steps if a kept picture needs them, as long as the
  sheets' three strengths stay apart at 1x.
- **No head for a Doom that pays nothing** (nothing recorded), and none on an enemy whose Doom jumps away when it
  dies: the aura moves with the jump.
- **A Doom that ends early** (cleared) gets a quick bite with no dive: the head appears closed over the enemy, flashes
  and dissolves.
- **Blight moves to teal**, its effect icon included.

## Open questions

None.

---

*After planning and implementation, update this document rather than deleting it (see the root `CLAUDE.md`'s
documentation map): mark it implemented, prune resolved open questions, and either promote deferred scope to a new
request or note it's still wanted for a later version.*
