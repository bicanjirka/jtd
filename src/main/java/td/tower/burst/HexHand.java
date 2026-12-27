package td.tower.burst;

import td.effect.EffectKind;
import td.enemy.EnemyMob;

/** What a hex may put on an enemy as it lands, credited to its Hexer, at the strength it was cast with. */
interface HexHand {

    /** The hex {@code kind} for {@code ticks}. */
    void curse(EnemyMob target, EffectKind kind, int ticks);

    /** Backlash for {@code ticks}, turning the next {@code points} that would heal or shield it. */
    void backlash(EnemyMob target, int ticks, float points);

    /** Blight for {@code ticks}: a slow growing by {@code slowPerTick} from {@code start}. */
    void blight(EnemyMob target, int ticks, float slowPerTick, float start);

    /** Poison whose fuel is {@code points} of physical damage. */
    void poison(EnemyMob target, float points);
}
