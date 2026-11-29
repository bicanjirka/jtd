# `td.wave`

What a script can write lives in `docs/WAVE-SCRIPTS.md` alone: a change to the grammar changes it there in the same
commit.

- Spawn order is script order: a slot enters once the enemy before it has walked one slot of spacing, and a spacer is
  one more slot that enemy walks. Never time a slot from its index alone: a slow enemy would enter after the faster
  ones scripted behind it.
- `WaveContent.enemyCount()` counts members, not slots, and seeds the alive count; a spacer keeps its slot for timing
  and counts nothing.
- Formation scatter draws from a source seeded by the wave and its slot (a level's wave by its level, path and round),
  never from `GameWorld.random()`, which targeting also draws from, so formations reproduce.
