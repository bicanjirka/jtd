package td.zone;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.EnemyMob;

import java.util.function.Function;

/**
 * A {@link ZoneOwner} that puts each effect on its target with a sink that credits nobody, and hits it unaided; it
 * stays on the board until it leaves.
 */
final class FakeZoneOwner implements ZoneOwner {

    private boolean gone = false;

    @Override
    public void applyEffect(EnemyMob target, Function<DamageSink, Effect> effect) {
        target.applyEffect(effect.apply(DamageSink.none()));
    }

    @Override
    public void dealPeriodicDamage(EnemyMob target, Damage damage) {
        target.takeHit(damage, AttackProfile.none().asPeriodic());
    }

    @Override
    public boolean isGone() {
        return this.gone;
    }

    /** The owner leaves the board, as a sold tower does. */
    void leave() {
        this.gone = true;
    }
}
