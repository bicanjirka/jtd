package td.enemy;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageTally;
import td.damage.DamageUnits;
import td.damage.Delivery;
import td.effect.ActiveEffects;
import td.effect.EffectKind;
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
     * overkill
     */
    HitResult land(Damage damage, AttackProfile attacker, MobObserver observer) {
        int healthBefore = this.health.current();
        Damage raw = HitResolution.raw(damage, attacker, this.stats, this.random);
        boolean pierces = attacker.delivery() != Delivery.HIT || attacker.piercesShields();
        boolean shielded = this.effects.has(EffectKind.SHIELD);
        float shieldFull = shielded ? this.effects.shieldGauge().max() : 0f;
        float worth = StatCurves.restoreFactor(this.stats.value(EnemyStat.SPIRIT));
        int absorbed = pierces ? this.effects.absorbPiercing(raw.amount(), worth)
                : this.effects.absorb(raw.type(), raw.amount(), worth);
        if (absorbed > 0) {
            this.moments.markPending(Moment.SHIELD_HIT);
            this.moments.recordShieldHit(Math.min(1f, DamageUnits.inPoints(absorbed) / shieldFull));
        }
        if (shielded && !this.effects.has(EffectKind.SHIELD)) {
            this.moments.markPending(Moment.SHIELD_BROKEN);
        }
        Damage mitigated = HitResolution.pastShields(new Damage(raw.amount() - absorbed, raw.type(), raw.critical()),
                attacker, this.stats);
        Damage landed = this.health.lose(mitigated);
        HitResult result = new HitResult(landed, absorbed).withOverkill(mitigated.amount() - landed.amount());
        observer.hit(damage, attacker, raw, this.stats, result, healthBefore, this.effects);
        this.tally.record(Damage.of(mitigated.type(), result.credited()));
        if (result.credited() > 0) {
            this.moments.markPending(Moment.DAMAGE_TAKEN);
        }
        if (landed.critical()) {
            this.moments.markPending(Moment.CRITICAL_HIT);
        }
        return result;
    }
}
