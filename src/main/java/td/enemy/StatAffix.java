package td.enemy;

import td.damage.DamageUnits;
import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.term.TermNumbers;
import td.term.TermText;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The affixes that make an enemy tougher in one stat, each at an {@link AffixPower}: {@link AffixFamily#STAT}. A row holds its strong
 * value, what it gives at Champion at standard power; {@link AffixContext} turns it into what the power and rank give. A defence towers
 * strip more of as they upgrade climbs with rank; a share does not.
 */
public enum StatAffix implements Affix {
    ARMORED("Armored", EnemyStat.ARMOR, 400f, Growth.CLIMBS),
    RESISTANT("Resistant", EnemyStat.MAGIC_RESIST, 400f, Growth.CLIMBS),
    PLATED("Plated", EnemyStat.PLATING, 40f, Growth.CLIMBS),
    INSULATED("Insulated", EnemyStat.INSULATION, 40f, Growth.CLIMBS),
    RESILIENT("Resilient", EnemyStat.RESILIENCE, 100f, Growth.FLAT),
    AGILE("Agile", EnemyStat.AGILITY, 100f, Growth.FLAT),
    STUBBORN("Stubborn", EnemyStat.TENACITY, 100f, Growth.FLAT),
    BLESSED("Blessed", EnemyStat.SPIRIT, 100f, Growth.FLAT),
    REGENERATING("Regenerating", EnemyStat.REGENERATION, 0.04f, Growth.FLAT) {
        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withAdditionalTraits(List.of(IdentifiedTrait.of(this,
                    new RegenerationTrait(context.memberHealthPoints(definition) * context.powered(this.strong())))));
        }

        @Override
        TermText sentence(float value) {
            return TermText.of("restores " + TermNumbers.percent(value)
                    + " of its health every second");
        }
    },
    FAST("Fast", EnemyStat.MOVE_SPEED, 0.6f, Growth.FLAT) {
        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withBaseSpeed(definition.baseSpeed() * (1f + context.powered(this.strong())));
        }

        @Override
        TermText sentence(float value) {
            return TermText.of("moves " + TermNumbers.percent(value) + " faster");
        }
    },
    TOUGH("Tough", 1f) {
        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withHealthAndPrice(Math.round(definition.baseHealth() * (1f + context.powered(this.strong()))),
                    definition.price());
        }

        @Override
        public boolean changesHealth() {
            return true;
        }

        @Override
        TermText sentence(float value) {
            return TermText.of("has " + TermNumbers.percent(value) + " more health");
        }
    };

    private final String title;
    private final Optional<EnemyStat> stat;
    private final float strong;
    private final Growth growth;

    /**
     * @param stat   the stat it raises by a fixed trait, unless its row says otherwise
     * @param strong what it gives at Champion at standard power, in the stat's points; plating and insulation in points a hit
     * @param growth whether it climbs with rank
     */
    StatAffix(String title, EnemyStat stat, float strong, Growth growth) {
        this.title = title;
        this.stat = Optional.of(stat);
        this.strong = strong;
        this.growth = growth;
    }

    /** A row that raises health, which is no stat, by {@code strong} of it at standard power. */
    StatAffix(String title, float strong) {
        this.title = title;
        this.stat = Optional.empty();
        this.strong = strong;
        this.growth = Growth.FLAT;
    }

    @Override
    public String title() {
        return this.title;
    }

    @Override
    public AffixFamily family() {
        return AffixFamily.STAT;
    }

    @Override
    public Set<EnemyStat> changedStats() {
        return this.stat.map(Set::of).orElseGet(Set::of);
    }

    /** This affix carried at {@code power}. */
    public CarriedAffix at(AffixPower power) {
        return new CarriedAffix(this, Optional.of(power));
    }

    /** A bare word carries the standard power. */
    @Override
    public CarriedAffix plain() {
        return this.at(AffixPower.standard());
    }

    /** The strongest power it takes, in percent: past what its stat can hold, more would change nothing. */
    public int mostPercent() {
        float most = this.strong * AffixPower.MOST / 100f;
        float held = this.stat.map(raised -> raised.clamp(most)).orElse(most);
        return Math.round(held / this.strong * 100f);
    }

    @Override
    public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
        EnemyStat raised = this.stat.orElseThrow();
        float points = this.growth == Growth.CLIMBS ? context.climbing(this.strong) : context.powered(this.strong);
        return definition.withAdditionalTraits(List.of(IdentifiedTrait.of(this,
                new FixedStatTrait(this, raised, StatModifier.flat(stored(raised, points))))));
    }

    /** What it does at standard power, which an enemy may carry more or less of. */
    @Override
    public TermText describe() {
        return this.describe(AffixPower.standard()).plus(" (standard strength)");
    }

    /** What it does at {@code power}, the number that power gives. */
    public TermText describe(AffixPower power) {
        return this.sentence(this.strong * power.share());
    }

    /** What it does at {@code value}, its value at Champion for a row that climbs. */
    TermText sentence(float value) {
        String amount = TermNumbers.signed(Math.round(value));
        return TermText.format(this.growth == Growth.CLIMBS ? "raises its {} by " + amount + " at Champion, less at a lower rank"
                : "raises its {} by " + amount, this.stat.orElseThrow());
    }

    float strong() {
        return this.strong;
    }

    /** {@code points} as {@code stat} holds them: plating and insulation in hundredths of a point. */
    private static float stored(EnemyStat stat, float points) {
        return switch (stat) {
            case PLATING, INSULATION -> DamageUnits.ofPoints(points);
            case ARMOR, MAGIC_RESIST, MOVE_SPEED, PHYSICAL_DAMAGE_TAKEN, MAGIC_DAMAGE_TAKEN, RESILIENCE, AGILITY,
                 TRUE_DAMAGE_TAKEN, PERIODIC_DAMAGE_TAKEN, SPIRIT, REGENERATION, TENACITY, STEALTH, CAST_SPEED -> points;
        };
    }

    /** Whether a row's value climbs the rank ladder or is the same at every rank. */
    private enum Growth {
        CLIMBS,
        FLAT
    }
}
