package td.zone;

import td.damage.AttackOrigin;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.EnemyMob;

import java.util.function.Function;

/** The tower that made a zone: what a zone puts on an enemy is credited to it. */
public interface ZoneOwner {

    /**
     * The owner of a zone an enemy leaves: what it puts on an enemy is credited to no one, and comes from this owner
     * alone, so the heals of two zones add up while one zone's pulses only refresh its own.
     */
    static ZoneOwner nobody() {
        AttackOrigin source = AttackOrigin.fresh();
        return new ZoneOwner() {
            @Override
            public void applyEffect(EnemyMob target, Function<DamageSink, Effect> effect) {
                target.applyEffect(effect.apply(DamageSink.none()).from(source));
            }

            // What an effect from no one deals goes nowhere, and so does this: no enemy's ground hurts enemies.
            @Override
            public void dealPeriodicDamage(EnemyMob target, Damage damage) {
                DamageSink.none().apply(damage);
            }

            @Override
            public boolean isGone() {
                return false;
            }
        };
    }

    void applyEffect(EnemyMob target, Function<DamageSink, Effect> effect);

    /** Deals {@code damage} to {@code target} at once, as periodic damage: it never crits. */
    void dealPeriodicDamage(EnemyMob target, Damage damage);

    /** Whether the owner has left the board, sold or torn down: its zones fade out as at a wave's clear. */
    boolean isGone();
}
