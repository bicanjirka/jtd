package td.tower.burst;

import td.damage.Damage;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;

/**
 * Whoever casts hexes, as its {@link HexKeeper} sees it: what the hexes pay out is credited to it, and a hex that
 * jumps on is its to send. A caster with no tower behind it pays out by the same rules.
 */
interface HexCaster {

    /** A Doom's payout: a shadow hit that never crits; {@code ranItsTime} unless something ended the Doom early. */
    void payDoom(EnemyMob target, Damage damage, boolean ranItsTime);

    /** {@code cells} in pixels. */
    float distance(float cells);

    /** Every enemy a hex may jump to. */
    EnemyRegistry enemies();

    /** Sends a hex on from an enemy that died with it. */
    void jump(HexJump jump);
}
