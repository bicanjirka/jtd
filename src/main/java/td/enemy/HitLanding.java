package td.enemy;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageTally;
import td.damage.DamageUnits;
import td.damage.Delivery;
import td.effect.ActiveEffects;
import td.effect.EffectKind;
import td.effect.ShieldGauge;
import td.enemy.MobMoments.Moment;
import td.stat.EnemyStat;
import td.stat.StatCurves;
import td.stat.StatView;
import td.util.RandomSource;
import td.util.ThreadConfined;

/**
 * Lands one hit on one live mob, in the fixed order of {@link HitResolution}: the crit first, then the shields, each
 * worth what spirit makes it, then armor and the rest of the formula on what got past them, then the cap at health.
 * Damage over time, and a crit that pierces shields, go past the shields but one that holds everything. It marks the moments a hit makes and credits
 * the level's damage tally; whether the hit killed is the mob's to decide.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class HitLanding {

    private final MobHealth health;
    private final ActiveEffects effects;
    private final MobMoments moments;
    private final StatView stats;
    private final RandomSource random;
    private final DamageTally tally;

    HitLanding(MobHealth health, ActiveEffects effects, MobMoments moments, StatView stats, RandomSource random,
               DamageTally tally) {
        this.health = health;
        this.effects = effects;
        this.moments = moments;
        this.stats = stats;
        this.random = random;
        this.tally = tally;
    }

    /** Whether {@code attacker}'s hit of {@code damage} misses it, drawn from the world's random source as the hit would be. */
    boolean dodges(Damage damage, AttackProfile attacker, MobObserver observer) {
        boolean dodges = HitResolution.dodges(attacker, this.stats, this.random);
        if (dodges) {
            this.moments.markPending(Moment.DODGE);
            observer.dodged(attacker.origin(), damage);
        }
        return dodges;
    }

    /**
     * @return what reached health, capped at what was left so overkill is not credited, what a shield absorbed, and the
     * overkill; a lethal hit takes every shield it meets and what was left above any floor, and has none; a true hit
     * lands as what the shields and a boss's guard let through
     */
    HitResult land(Damage damage, AttackProfile attacker, MobObserver observer) {
        int healthBefore = this.health.current();
        Damage raw = damage.reducible() ? HitResolution.raw(damage, attacker, this.stats, this.random) : damage;
        int absorbed = this.shieldsTake(raw, attacker);
        Damage mitigated = switch (damage.measure()) {
            case REDUCED -> HitResolution.pastShields(new Damage(raw.amount() - absorbed, raw.type(), raw.critical()),
                    attacker, this.stats);
            case TRUE -> HitResolution.truePastShields(new Damage(raw.amount() - absorbed, raw.type(), raw.critical(),
                    Damage.Measure.TRUE), this.stats);
            case LETHAL -> new Damage(healthBefore, raw.type(), raw.critical(), Damage.Measure.LETHAL);
        };
        Damage landed = this.health.lose(mitigated);
        int overkill = damage.lethal() ? 0 : mitigated.amount() - landed.amount();
        HitResult result = new HitResult(landed, absorbed).withOverkill(overkill);
        observer.hit(damage, attacker, raw, this.stats, result, healthBefore, this.effects);
        this.tally.record(Damage.of(mitigated.type(), result.credited()), damage.measure() == Damage.Measure.TRUE);
        if (result.credited() > 0) {
            this.moments.markPending(Moment.DAMAGE_TAKEN);
        }
        if (landed.critical()) {
            this.moments.markPending(Moment.CRITICAL_HIT);
        }
        return result;
    }

    /** What the shields hold of {@code raw}, each worth what spirit makes it; all they can, of a lethal hit. */
    private int shieldsTake(Damage raw, AttackProfile attacker) {
        boolean pierces = attacker.delivery() != Delivery.HIT || attacker.piercesShields();
        boolean shielded = this.effects.has(EffectKind.SHIELD);
        ShieldGauge met = this.effects.shieldGauge();
        float worth = StatCurves.restoreFactor(this.stats.value(EnemyStat.SPIRIT));
        // A lethal hit meets the shields with more than all of them hold together, so every one it meets breaks.
        int meeting = raw.lethal()
                ? DamageUnits.ofPoints(met.remaining() * Math.max(1f, worth)) + 1
                : raw.amount();
        int absorbed = pierces ? this.effects.absorbPiercing(meeting, worth)
                : this.effects.absorb(raw.type(), meeting, worth);
        if (absorbed > 0) {
            this.moments.markPending(Moment.SHIELD_HIT);
            this.moments.recordShieldHit(new ShieldHit(Math.min(1f, DamageUnits.inPoints(absorbed) / met.max()), met.only()));
        }
        if (shielded && !this.effects.has(EffectKind.SHIELD)) {
            this.moments.markPending(Moment.SHIELD_BROKEN);
        }
        return absorbed;
    }
}
