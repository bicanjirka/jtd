package td.enemy;

import td.damage.AttackOrigin;
import td.damage.Damage;
import td.damage.DamageMix;
import td.effect.ShieldTemplate;
import td.enemy.MobMoments.Moment;

import java.util.Comparator;
import java.util.Optional;

/**
 * Where the last of those it sent ended, behind a shield against the damage type that hurt them more, always as large;
 * where neither did, it learned nothing and comes back bare.
 *
 * @param shieldShare the share of its full health the shield holds
 */
record ShieldedHomecoming(float shieldShare) implements Homecoming {

    /** Who each such shield is from: one for all, so a new one takes the place of what is left of a mob's last. */
    private static final AttackOrigin GUARD = AttackOrigin.fresh();

    @Override
    public void welcome(DefinedEnemyMob mob, MobErrand errand, int gameTime) {
        lastToEnd(errand, gameTime).ifPresent(last ->
                mob.shoveAlong(Math.max(0, mob.distanceToExit() - last.distanceToExit())));
        DamageMix taken = errand.taken();
        if (taken.lean(taken.dominant()) > 0f) {
            mob.applyEffect(ShieldTemplate.ofHealthUntilBroken(this.shieldShare, taken.dominant())
                    .sizedFor(mob.getMaxHealthPoints(), 0f).toEffect(ShieldedHomecoming::creditNoOne).from(GUARD));
        }
    }

    /** Of two that ended on one tick, the one further along. */
    private static Optional<DefinedEnemyMob> lastToEnd(MobErrand errand, int gameTime) {
        return errand.sent().stream().filter(DefinedEnemyMob::isDead).min(Comparator
                .comparingInt((DefinedEnemyMob other) -> other.moments().ticksSince(Moment.DEATH, gameTime).orElse(0))
                .thenComparingDouble(DefinedEnemyMob::distanceToExit));
    }

    /** A shield deals no damage, so this sink is never invoked. */
    private static void creditNoOne(Damage damage) {
    }
}
