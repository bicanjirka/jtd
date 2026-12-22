package td.tower;

import td.damage.AttackProfile;
import td.stat.DisruptionPenalty;
import td.stat.ResolvedStats;
import td.stat.StatModifiers;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * A tower's current stats as one immutable value. They are correlated and recomputed on the EDT after a purchase
 * and on the game loop in its tick, while both read them, so they are swapped as a whole by compare-and-set.
 *
 * @param values     every {@link TowerStat}, resolved
 * @param rangeReal  range in pixels
 * @param rangeReal2 {@code rangeReal} squared
 * @param attack     what every hit carries: crit chance and multiplier, penetration
 * @param disruption the enemy disruption these stats already include
 * @param reachReal  range in pixels before disruption: how far a tower sees for XP
 * @param received   what other towers' emissions give this one
 * @param capabilities what its nodes and statuses let it do
 */
public record TowerStats(ResolvedStats<TowerStat> values, float rangeReal, float rangeReal2, AttackProfile attack,
                         DisruptionPenalty disruption, float reachReal, StatModifiers<TowerStat> received,
                         Set<TowerCapability> capabilities) {

    public TowerStats {
        capabilities = capabilities.isEmpty() ? Set.of() : Collections.unmodifiableSet(EnumSet.copyOf(capabilities));
    }

    /**
     * Resolves the base with the tower's own modifiers, what it receives, and the disruption scaled by
     * what reaches it; {@code scale} converts range from cells to pixels.
     */
    public static TowerStats of(TowerBaseStats base, StatModifiers<TowerStat> own, StatModifiers<TowerStat> received,
                                DisruptionPenalty disruption, int scale, Set<TowerCapability> capabilities) {
        StatModifiers<TowerStat> buffs = own.plus(received);
        ResolvedStats<TowerStat> undisrupted = ResolvedStats.resolve(base.stats(), buffs, TowerStat.class);
        ResolvedStats<TowerStat> values = undisrupted;
        if (!disruption.isNone()) {
            float taken = undisrupted.value(TowerStat.DISRUPTION_TAKEN);
            values = ResolvedStats.resolve(base.stats(), buffs
                    .plus(TowerModifiers.attackSpeed(-disruption.attackSpeed() * taken))
                    .plus(TowerModifiers.range(-disruption.rangeCells() * taken)), TowerStat.class);
        }
        float rangeReal = values.value(TowerStat.RANGE) * scale;
        AttackProfile attack = AttackProfile.critChance(values.value(TowerStat.CRIT_CHANCE))
                .withAccuracy(values.value(TowerStat.ACCURACY))
                .withCritMultiplier(values.value(TowerStat.CRIT_MULTIPLIER))
                .withArmorPenetration(0f, values.value(TowerStat.ARMOR_PENETRATION_FLAT))
                .withMagicPenetration(values.value(TowerStat.MAGIC_PENETRATION));
        if (capabilities.contains(TowerCapability.GUARANTEED_CRIT)) {
            attack = attack.withGuaranteedCrit();
        }
        return new TowerStats(values, rangeReal, rangeReal * rangeReal, attack, disruption,
                undisrupted.value(TowerStat.RANGE) * scale, received, capabilities);
    }

    public boolean has(TowerCapability capability) {
        return this.capabilities.contains(capability);
    }

    public float value(TowerStat stat) {
        return this.values.value(stat);
    }

    /** Damage per hit, in hundredths. */
    public int damage() {
        return Math.round(this.value(TowerStat.DAMAGE));
    }

    /** What a crit deals, in hundredths, before armor, resilience and hit bonuses. */
    public int critDamage() {
        return Math.round(this.damage() * this.attack.critMultiplier());
    }

    /** Range in cells. */
    public float range() {
        return this.value(TowerStat.RANGE);
    }

    /** How many times its base rate the tower attacks; {@code 1} is the base. */
    public double attackRate() {
        return 1.0 + this.value(TowerStat.ATTACK_SPEED);
    }

    /** Chance in {@code [0, 1]} that a hit is critical, before the target's own stats. */
    public float critChance() {
        return this.value(TowerStat.CRIT_CHANCE);
    }

    /** Chance in {@code [0, 1]} that a hit misses because enemies blind the tower, after what reaches it. */
    public float missChance() {
        return this.disruption.missChance() * this.value(TowerStat.DISRUPTION_TAKEN);
    }

    /** Whether enemies slow the tower's fire or shorten its reach, after what reaches it. */
    public boolean isJammed() {
        return (this.disruption.attackSpeed() + this.disruption.rangeCells()) * this.value(TowerStat.DISRUPTION_TAKEN) > 0f;
    }

    /**
     * How hard enemies disrupt the tower, from 0 to 1, after what reaches it: the largest of the share of its attack speed
     * taken, the share of its reach taken and the chance its hits miss.
     */
    public float disruptionStrength() {
        if (this.disruption.isNone()) {
            return 0f;
        }
        float taken = this.value(TowerStat.DISRUPTION_TAKEN);
        float reachLost = this.reachReal > 0f ? 1f - this.rangeReal / this.reachReal : 0f;
        float strongest = Math.max(this.disruption.attackSpeed() * taken, Math.max(reachLost, this.missChance()));
        return Math.clamp(strongest, 0f, 1f);
    }

    /** The share of a kill's bounty paid on top in credits. */
    public float bountyBonus() {
        return this.value(TowerStat.BOUNTY);
    }

    /** The factor on how long the tower's own timed buffs last. */
    public float timedBuffLength() {
        return this.value(TowerStat.BUFF_DURATION);
    }
}
