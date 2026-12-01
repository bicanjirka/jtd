# Feature Request: Hex auras

Status: **implemented** (2026-12-01: `1a7e73aa`..`9fb57596` for the request, the strength figures and the harness's
`hexes` loadout; the auras and the bite in the commit that moved this document here). The sheets in
[`hex-aura-art/`](hex-aura-art/), each at board size (`-1x`) and 3x, were drawn in a scratch lab, not by the game:
they fixed the look, not the code.

- `lane-*.png`: the runes and the aura on a lane of eight enemies under every outline effect at once (washes, a crit
  shock, the fire, one to three hexes).
- `intensity-*.png`: each hex's aura at three sample strengths; Backlash's blink at a small and a big strike.
- `doom-head-*.png`: the Doom's head through its life, on a big and a small being, with a small and a big payout.

## Summary

A hexed enemy glows with its hex instead of wearing a rune above it: a soft aura in the hex's colour hugging its
outline all round. The aura tells how strong the hex is, by what each hex does. A Doom ends in a demon's head that
dives from above and bites the enemy as the Doom pays out. The board gets cleaner; the hexes read better.

## What existed before

- A hexed enemy showed one rune per hex in a row above it, painted by `HexRunePainter`.
- Doom's recorded damage lived in the casting Hexer's `HexLedger`, not on the enemy; Blight's grown slow on its
  effect; a Backlash strike was seen only by the enemy's `MobObserver`.
- Blight's green sat next to the Poison wash's, and a Blight always brings a Poison.
- The fire hid a Stormcaller's shock on the same enemy.
- The performance harness bought the first offered upgrade at every tower, so it measured no Hexer.

## What this feature added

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

## How it is built

- `BurstEffectFrameBuilder` reads each Hexer's held hexes (`BurstTower.heldHexes`) with their strength and builds a
  `HexAuraDraw` per enemy and a `DoomHeadDraw` per Doom about to pay out; `HexArt` paints both.
- The aura is a kept picture beside the being's own (`BeingSprites`), so a hexed enemy costs one picture to draw.
  A hex `EffectKind` without a glyph (its colour) still fails at load.
- The shock moved up to low air, over the fire.
- Measured on the `hexes` loadout: paint p99 9.2 ms (8.4 with the runes), frame allocation p99 369 KB (301).

## Still open

- A hex the dev panel lays shows no aura: `TowerlessHexCaster` has no frame builder (`TODO.md`).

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
