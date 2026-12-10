package td.tower.scorcher;

import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.tower.TowerHits;
import td.tower.TowerStatPublisher;

/** What a Scorcher's stream does each tick to an enemy it touches: fuel for its burn, its Singe and its Heatstroke. */
final class FlameTouch {

    private final TowerHits hits;
    private final TowerStatPublisher published;

    FlameTouch(TowerHits hits, TowerStatPublisher published) {
        this.hits = hits;
        this.published = published;
    }

    /**
     * {@code fuel} damage units into {@code enemy}'s pool, as Thermal Shock and Meltdown make it, then this Scorcher's
     * share of Singe once it has the Singe and, when {@code checksHeat}, a hot burn's Heatstroke; the fuel it poured.
     */
    float on(EnemyMob enemy, float fuel, ScorcherSpec spec, boolean checksHeat) {
        float fed = this.feed(enemy, fuel, spec);
        if (spec.singe()) {
            this.hits.apply(enemy, sink -> Effect.singed(SingeMechanic.LINGER_TICKS, sink));
        }
        if (checksHeat && fuelOf(enemy, spec.fire()) >= DamageUnits.ofPoints(HeatstrokeMechanic.HOT_FUEL_POINTS)) {
            this.hits.apply(enemy, sink -> Effect.dazed(HeatstrokeMechanic.DAZE_TICKS, sink));
        }
        return fed;
    }

    /** The fuel it poured. */
    private float feed(EnemyMob enemy, float fuel, ScorcherSpec spec) {
        boolean held = enemy.hasEffect(EffectKind.CHILL) || enemy.hasEffect(EffectKind.FREEZE);
        float amount = fuel * (held ? spec.thermalShock() : 1f) * spec.meltdownAt(enemy.armorAndPlating());
        Damage poured = Damage.magic(Math.round(amount));
        if (poured.amount() <= 0) {
            return 0f;
        }
        if (spec.soulfire()) {
            this.hits.apply(enemy, sink -> Effect.soulfire(poured, sink), this.published.stats().attack().asPeriodic().asShadow());
        } else {
            this.hits.apply(enemy, sink -> Effect.burn(poured, sink));
        }
        return poured.amount();
    }

    private static float fuelOf(EnemyMob enemy, EffectKind fire) {
        return enemy.activeEffect(fire).map(Effect::fuelLevel).orElse(0f);
    }
}
