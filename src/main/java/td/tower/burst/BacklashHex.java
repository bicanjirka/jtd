package td.tower.burst;

import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.targeting.FurthestAlongPathSelector;

import java.util.List;
import java.util.Optional;

/**
 * Hex of Backlash: what helps the enemy hurts it, up to a pool of points. Picks the enemy closest to leaking, without
 * Backlash, that regenerates or has an ability that gives effects.
 */
public final class BacklashHex implements Hex {

    private static final float SECONDS = 8f;
    /** What one hex turns of what would heal or shield its enemy, in points, before it ends. */
    private static final float POOL_POINTS = 400f;

    @Override
    public EffectKind kind() {
        return EffectKind.BACKLASH;
    }

    @Override
    public float seconds() {
        return SECONDS;
    }

    @Override
    public Optional<EnemyMob> target(List<EnemyMob> candidates) {
        return new FurthestAlongPathSelector().selectFrom(candidates.stream()
                .filter(enemy -> (enemy.appliesEffects() || enemy.regenerates())
                        && !enemy.hasEffect(EffectKind.BACKLASH))
                .toList());
    }

    @Override
    public void lay(EnemyMob target, int ticks, float grownSlow, HexHand hand) {
        hand.backlash(target, ticks, POOL_POINTS);
    }

    @Override
    public TermText describe() {
        return TermText.of(EffectKind.BACKLASH, TermText.of("for " + TermNumbers.seconds(SECONDS) + ", what its Regeneration, a Heal or a Shield"
                + " would give it strikes it as magic damage instead, up to " + TermNumbers.number(POOL_POINTS)
                + " points; cast on an enemy that regenerates or whose abilities give effects"));
    }
}
