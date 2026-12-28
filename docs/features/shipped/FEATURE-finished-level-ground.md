# Feature Request: The ground of a finished level

> **Status: built, pictures and sounds (2026-12-27).** ✅ settled by the requester.

## Summary

The menu shows each level as a place; the board under it was a flat fill with hairlines. The Storm Ridge, The Last Hour
and The Rift, the levels that have their music, have a ground that is the same place seen from above: a still relief while a
wave is out, alive between waves. What they have is the standard for a finished level.

## What the rules and the code said before

- The board is the quietest surface, and its floor stays at an OKLCH lightness of about 0.23 (`docs/UI.md` §3, §8). The calm ground was the
  requester's choice of 2026-12-20; this request reopens it.
- The dark is a boss's phase and nothing else (§8, rule 12).
- Falling drops mean a Raincloud's healing or dousing ground, and only that rain always falls (§8, "A ground an enemy leaves").
- What stands must keep 3:1 on the lightest floor, a lane's chevron 2.5. The Storm Ridge's chevron has 2.85 left, so a
  lane's ground cannot get lighter; beside the lanes there is room.
- The ground is one kept picture. A see-through picture over the whole board costs 4.3 ms a frame, 160 drops 0.26 ms
  (2.16x, the largest board), so life has to be small marks.

## The standard ✅

As built it stands in `docs/UI.md` §8, "A finished level's ground".

1. **The menu's place from above.** Relief in at most five flat tones of the level's own hue, few large masses, no texture.
2. **The lanes lie calm in it.** Relief dies out toward a lane, and no unbroken line is as loud as a lane's dashes.
3. **Still while a wave is out.** The life thins out within about a second of the send and comes back after the clear.
   Nothing stops in mid-air.
4. **Alive between waves,** on the ground only, under every tower and signal. One loud event at a time, seconds apart.
5. **It grows with the rounds past,** so a load or a jump shows it right and nothing is saved.
6. **It is the level's lore,** and prepares its boss.
7. **Never like something that acts:** no face, no health bar, no ring, no enemy's colours.
8. **Nothing slower in a wave;** between waves a typical frame stays under half the paint limit.

## The ideas, one by one

| Idea | Verdict | As built |
|---|---|---|
| More detail and depth in the kept picture | Yes: free in every frame | Rock cut in lit and dark planes, dunes with a slip face, a crust of plates over light |
| Still in a wave, alive between | Yes, and the rules need it: rain in a fight would read as healing ground | As the standard, 3 and 4 |
| Storm Ridge: rain, lightning, stronger each round | Yes | 36 to 166 drops, pools that grow, a strike every 9 s down to 4.5 s. From the third round on lightning hits the pale stars at the crossings, which so far had no visible cause; the cloud glows and thunder rolls 1.1 s later |
| Last Hour: drifting dunes | In part: a dune that moves would repaint the ground every frame | Long ridges with a sharp crest and a dark slip face stand; the sand blows over them and falls at the waist |
| Last Hour: a sand worm | ✅ Yes, crawling between dunes, never leaping | Seen from above it winds through the trough between two ridges, ringed, without a face; it comes out from under a small dune at one end of the trough and goes under another at the other, before a lane; once an hour |
| Last Hour: something appears, time reverses, sand swallows it | Yes, the strongest idea, and it costs nothing: all is a function of time, so time runs back | ✅ No ribs. The hour lasts about 20 s: it runs forward for most of it, then sand, wind and worm run back within 5 s in the glass's blue |
| Rift: pulsing energy, cracks that rip and close | Yes | ✅ In calm violet; no crack opens at random: one spot of energy wanders under the whole crust and lights several blocks side by side |
| Rift: surges from the middle | Small, in the gaps alone | A faint light runs outward from the tear through the gaps between the plates; once the ground is opened it runs inward |
| Rift after the Monolith: radiant | No ✅ | Dropped |
| Rift after the Monolith: dark and ghostly | Yes, but cold instead of darker: the Haunting's phase needs room to sink | ✅ Violet goes to a haunted green (slate until 2026-12-27), spreading outward with each of the Monolith's stones the rift swallows as it falls; then a long uneven tear opens and draws the light in; three thin wisps |

On top ✅: the ground changes from the end of the Monolith's way outward while the game still stands still for its fall (`RiftFall`). Not built:
the Monolith's black phase tears along the new crust's gaps (`TODO.md`).

## Sound ✅

What stirs is seen and heard as one event, by one timetable (`StormTimes`, `HourTimes`, `RiftTimes`). The music gives no beat the
game could read, so the sounds follow the picture and not the other way round. There are four, rows of `docs/features/sound/first-set.md`:
a near thunder, the worm, the hour turning back, the tear opening. The Rift's
energy has none ("Tried and dropped").

## Measured

Typical paint of a frame in ms, old -> new, at 2.16x, headless, the same frame repeated with five towers on the board: the mean of two
runs, old and new in turn, on 2026-12-27. Old is the commit before the grounds (b670ac2c8), new the final code of all three levels,
their sounds included.

| Level | Calm | In a wave |
|---|---|---|
| The Storm Ridge | 0.6 -> 1.1 | 1.0 -> 1.0 |
| The Last Hour | 0.4 -> 1.0 | 0.6 -> 0.6 |
| The Rift | 0.6 -> 2.1 | 1.0 -> 1.0 |
| The Rift, opened | 0.9 -> 2.5 | 1.6 -> 1.6 |

The limit is 8 ms. `td.PerformanceHarness` cannot tell the difference: its board has none of these grounds.

## Tried and dropped

- **Heaps of sand the worm goes under**: they looked like stones or a big head, and popped. Small dunes in the still ground replaced
  them.
- **Those dunes painted again over the worm**: they jumped in colour, since the still ground lies under the haze. The worm is cut to
  their shape instead.
- **Several spots of energy under the Rift**: one is calmer, reaches every corner and took a third off the paint between waves.
- **A bolt drawn before its strike**: it stood there whole before its flash.
- **Background sounds for the Rift**, swells and ghosts of its energy: its music is deep, dark and slow enough. The takes stay stored.

## Constraints

- The level's `BoardLight` does not change with the opened Rift: every kept picture of a tower and an enemy is keyed by it.
- A new stage spreads from the middle as the wave is over (`ComingGround`); a game begun or loaded shows its own ground at once.
- The Breach is cut from the same crust and burns in the light of the ground it opens, violet or green; it must stay
  the louder of the two.
- The Keeper's turn shows on the dunes: their other side comes into the light.

## Out of scope

The other three levels, until they have their music; lanes, enemies, towers; any number of the game.
