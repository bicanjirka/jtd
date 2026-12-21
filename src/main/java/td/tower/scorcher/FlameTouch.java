package td.tower.scorcher;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.FuelHeir;
import td.effect.IceKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.tower.IceLedger;
import td.tower.TowerHits;
import td.tower.TowerStatPublisher;
import td.tower.TowerStats;
import td.tower.targeting.InRangeTargetQuery;
import td.util.ThreadConfined;
import td.util.TickRate;
import td.zone.ZoneEffects;
import td.zone.ZoneKind;
import td.zone.ZonePulse;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * What a Scorcher's fire does to an enemy it touches: each tick fuel for its pool and its Singe, a hot pool's Daze
 * once a second; for a fuel that feeds no pool, a cold pulse; and, with an aftermath that passes on, a pool that goes
 * to the nearest enemy once its carrier dies.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class FlameTouch {

    private static final ZonePulse.Slow COLD_CHILL = new ZonePulse.Slow(ScorcherFuel.CHILL,
            Math.round(ScorcherFuel.CHILL_SECONDS * TickRate.TICKS_PER_SECOND));
    private static final int SECOND_TICKS = Math.round(TickRate.TICKS_PER_SECOND);

    private final TowerHits hits;
    private final TowerStatPublisher published;
    private final EnemyRegistry enemies;
    private final int cellPixels;
    private final ScorcherIce ice;
    private final PossessionLeaps leaps;
    /** The heir its pools name now, and the fuel and aftermath it was made for. */
    private FuelHeir heir = FuelHeir.none();
    private ScorcherFuel heirFuel = ScorcherFuel.OIL;
    private Aftermath heirAftermath = Aftermath.none();

    FlameTouch(TowerHits hits, TowerStatPublisher published, EnemyRegistry enemies, int cellPixels, ScorcherIce ice,
               PossessionLeaps leaps) {
        this.hits = hits;
        this.published = published;
        this.enemies = enemies;
        this.cellPixels = cellPixels;
        this.ice = ice;
        this.leaps = leaps;
    }

    /** Whether a cold fire gives its pulse on the {@code ticks}th tick it has poured, or as it ends. */
    static boolean pulsesOn(int ticks, boolean ends) {
        return ticks % ScorcherFuel.PULSE_TICKS == 0 || ends;
    }

    /** Whether a fire looks for a hot pool on the {@code ticks}th tick it has poured: once a second. */
    static boolean checksHeatOn(int ticks) {
        return ticks % SECOND_TICKS == 0;
    }

    /**
     * {@code fuel} damage units into {@code enemy}'s pool, as armor and plating feed it, then this Scorcher's share of
     * Singe once it has the Singe and, when {@code checksHeat}, a hot pool's Daze; the part of the fuel it poured that
     * comes to burn the enemy.
     */
    float on(EnemyMob enemy, float fuel, ScorcherSpec spec, boolean checksHeat) {
        float fed = this.feed(enemy, Math.round(fuel * spec.followUp().meltAt(enemy.armorAndPlating())), spec);
        this.singe(enemy, spec);
        if (checksHeat && spec.followUp().dazes() && this.isHot(enemy, spec)) {
            this.hits.apply(enemy, sink -> Effect.dazed(CaptiveFollowUp.HOT_DAZE_TICKS, sink));
        }
        AttackProfile attack = this.attackOf(spec.fuel());
        return spec.fuel().pool().map(pool -> fed * enemy.burningShare(pool, attack)).orElse(0f);
    }

    /** This Scorcher's share of Singe on {@code enemy}, once it has the Singe. */
    void singe(EnemyMob enemy, ScorcherSpec spec) {
        if (spec.singes()) {
            this.hits.apply(enemy, sink -> Effect.shares(EffectKind.SINGED, spec.singe(), SingeMechanic.LINGER_TICKS,
                    sink));
        }
    }

    /**
     * A cold pulse of {@code fuel} damage units on {@code enemy}, from fire with {@code stats}: magic damage at once and
     * its Chill, as a frost ground's pulse with no ground, counting toward the follow-up's Freeze.
     */
    void pulse(EnemyMob enemy, float fuel, ScorcherSpec spec, TowerStats stats) {
        Optional<IceKind> iceBefore = this.iceBefore(enemy, spec);
        ZonePulse pulse = ZonePulse.of(Math.round(fuel)).withSlow(COLD_CHILL).withFreeze(spec.followUp().snap());
        ZoneEffects.touch(ZoneKind.FROST_GROUND, pulse, this.hits.zoneOwner(), enemy);
        this.watch(enemy, iceBefore, spec, stats);
    }

    /** A gust of a storm on {@code enemy}: a cold pulse of {@code fuel} damage units that counts toward no Freeze. */
    void gust(EnemyMob enemy, float fuel) {
        ZonePulse pulse = ZonePulse.of(Math.round(fuel)).withSlow(COLD_CHILL);
        ZoneEffects.touch(ZoneKind.FROST_GROUND, pulse, this.hits.zoneOwner(), enemy);
    }

    /** Dazes {@code enemy} for {@code ticks}. */
    void daze(EnemyMob enemy, int ticks) {
        this.hits.apply(enemy, sink -> Effect.dazed(ticks, sink));
    }

    /** Freezes {@code enemy} in the tower's frost for {@code ticks}. */
    void freeze(EnemyMob enemy, int ticks, ScorcherSpec spec, TowerStats stats) {
        Optional<IceKind> iceBefore = this.iceBefore(enemy, spec);
        this.hits.apply(enemy, sink -> Effect.freeze(ticks, sink));
        this.watch(enemy, iceBefore, spec, stats);
    }

    /** The ice {@code enemy} is in, when the ice the tower makes may burst; none otherwise, which is never watched. */
    private Optional<IceKind> iceBefore(EnemyMob enemy, ScorcherSpec spec) {
        return spec.aftermath().shatters() ? IceLedger.iceOn(enemy) : Optional.empty();
    }

    private void watch(EnemyMob enemy, Optional<IceKind> iceBefore, ScorcherSpec spec, TowerStats stats) {
        if (spec.aftermath().shatters()) {
            this.ice.touched(enemy, iceBefore, stats);
        }
    }

    /** {@code units} into {@code enemy}'s pool as they are; the fuel it poured. */
    private float feed(EnemyMob enemy, int units, ScorcherSpec spec) {
        if (units <= 0) {
            return 0f;
        }
        AttackProfile attack = this.attackOf(spec.fuel());
        spec.fuel().feeding(Damage.magic(units), this.heirOf(spec))
                .ifPresent(effect -> this.hits.apply(enemy, effect, attack));
        return units;
    }

    /** How the pool {@code fuel} feeds deals: as periodic damage, and Shadow for a fuel that deals it. */
    private AttackProfile attackOf(ScorcherFuel fuel) {
        AttackProfile periodic = this.published.stats().attack().asPeriodic();
        return fuel.dealsShadow() ? periodic.asShadow() : periodic;
    }

    /**
     * The heir the pools {@code spec} feeds name: while its aftermath passes them on, one that keeps the fuel and reach
     * they were poured with, made again only when those change, so a touch costs no more with it than without.
     */
    private FuelHeir heirOf(ScorcherSpec spec) {
        Aftermath aftermath = spec.aftermath();
        if (!aftermath.passesOn()) {
            return FuelHeir.none();
        }
        if (spec.fuel() != this.heirFuel || !aftermath.equals(this.heirAftermath)) {
            ScorcherFuel fuel = spec.fuel();
            float reach = aftermath.passReachCells() * this.cellPixels;
            this.heir = (share, x, y) -> this.passOn(share, x, y, fuel, reach);
            this.heirFuel = fuel;
            this.heirAftermath = aftermath;
        }
        return this.heir;
    }

    /**
     * {@code share}, what a carrier of {@code fuel}'s pool that fell at {@code (x, y)} still held, whole to the nearest
     * enemy within {@code reach} that can carry it, and to none if none can: nothing is added, so a pool that passes on
     * only burns down. It lands as the carrier's did, the tower sold or not, and deals through the tower's hits.
     */
    private void passOn(Function<DamageSink, Effect> share, double x, double y, ScorcherFuel fuel, float reach) {
        List<EnemyMob> near = InRangeTargetQuery.everyone(x, y, reach).matching(this.enemies);
        near.sort(Comparator.comparingDouble(enemy -> distanceSquared(enemy, x, y)));
        AttackProfile attack = this.attackOf(fuel);
        fuel.pool().ifPresent(pool -> {
            for (EnemyMob heir : near) {
                if (this.takes(heir, pool, share, attack)) {
                    this.leaps.leapt(x, y, heir);
                    return;
                }
            }
        });
    }

    /** Lands {@code share} of {@code pool} on {@code heir}: whether it took it, which an enemy that keeps it out does not. */
    private boolean takes(EnemyMob heir, EffectKind pool, Function<DamageSink, Effect> share, AttackProfile attack) {
        float before = fuelIn(heir, pool);
        heir.applyEffect(share.apply(damage -> this.hits.deal(heir, damage, attack)), this.hits.origin());
        return fuelIn(heir, pool) > before;
    }

    private static float fuelIn(EnemyMob enemy, EffectKind pool) {
        return enemy.activeEffect(pool).map(Effect::fuelLevel).orElse(0f);
    }

    private static double distanceSquared(EnemyMob enemy, double x, double y) {
        double dx = enemy.getX() - x;
        double dy = enemy.getY() - y;
        return dx * dx + dy * dy;
    }

    private boolean isHot(EnemyMob enemy, ScorcherSpec spec) {
        float held = spec.fuel().pool().flatMap(enemy::activeEffect).map(Effect::fuelLevel).orElse(0f);
        return held >= DamageUnits.ofPoints(spec.followUp().hotPoolPoints());
    }
}
