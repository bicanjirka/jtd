package td.tower.scorcher;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.tower.TowerHits;
import td.tower.TowerStatPublisher;
import td.util.TickRate;
import td.zone.ZoneEffects;
import td.zone.ZoneKind;
import td.zone.ZonePulse;

/**
 * What a Scorcher's stream does to an enemy it touches: each tick fuel for its pool and its Singe, a hot pool's Daze
 * once a second; and, for a fuel that feeds no pool, a cold pulse.
 */
final class FlameTouch {

    private static final ZonePulse.Slow COLD_CHILL = new ZonePulse.Slow(ScorcherFuel.CHILL,
            Math.round(ScorcherFuel.CHILL_SECONDS * TickRate.TICKS_PER_SECOND));

    private final TowerHits hits;
    private final TowerStatPublisher published;

    FlameTouch(TowerHits hits, TowerStatPublisher published) {
        this.hits = hits;
        this.published = published;
    }

    /**
     * {@code fuel} damage units into {@code enemy}'s pool, as armor and plating feed it, then this Scorcher's share of
     * Singe once it has the Singe and, when {@code checksHeat}, a hot pool's Daze; the fuel it poured.
     */
    float on(EnemyMob enemy, float fuel, ScorcherSpec spec, boolean checksHeat) {
        float fed = this.feed(enemy, fuel, spec);
        this.singe(enemy, spec);
        if (checksHeat && spec.followUp().dazes() && this.isHot(enemy, spec)) {
            this.hits.apply(enemy, sink -> Effect.dazed(CaptiveFollowUp.HOT_DAZE_TICKS, sink));
        }
        return fed;
    }

    /** This Scorcher's share of Singe on {@code enemy}, once it has the Singe. */
    void singe(EnemyMob enemy, ScorcherSpec spec) {
        if (spec.singes()) {
            this.hits.apply(enemy, sink -> Effect.shares(EffectKind.SINGED, spec.singe(), SingeMechanic.LINGER_TICKS,
                    sink));
        }
    }

    /**
     * A cold pulse of {@code fuel} damage units on {@code enemy}: magic damage at once and its Chill, as a frost
     * ground's pulse with no ground, counting toward the follow-up's Freeze.
     */
    void pulse(EnemyMob enemy, float fuel, ScorcherSpec spec) {
        ZonePulse pulse = ZonePulse.of(Math.round(fuel)).withSlow(COLD_CHILL).withFreeze(spec.followUp().snap());
        ZoneEffects.touch(ZoneKind.FROST_GROUND, pulse, this.hits.zoneOwner(), enemy);
    }

    /** The fuel it poured. */
    private float feed(EnemyMob enemy, float fuel, ScorcherSpec spec) {
        Damage poured = Damage.magic(Math.round(fuel * spec.followUp().meltAt(enemy.armorAndPlating())));
        if (poured.amount() <= 0) {
            return 0f;
        }
        AttackProfile periodic = this.published.stats().attack().asPeriodic();
        AttackProfile attack = spec.fuel().dealsShadow() ? periodic.asShadow() : periodic;
        spec.fuel().feeding(poured).ifPresent(effect -> this.hits.apply(enemy, effect, attack));
        return poured.amount();
    }

    private boolean isHot(EnemyMob enemy, ScorcherSpec spec) {
        float held = spec.fuel().pool().flatMap(enemy::activeEffect).map(Effect::fuelLevel).orElse(0f);
        return held >= DamageUnits.ofPoints(CaptiveFollowUp.HOT_POOL_POINTS);
    }
}
