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
 * The affixes that make an enemy tougher in one stat, each at a tier: {@link AffixFamily#STAT}. A row holds its strong
 * value, what tier III gives at Boss; {@link AffixContext} turns it into what the tier and rank give. A defence towers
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
                    new RegenerationTrait(context.memberHealthPoints(definition) * context.tiered(this.strong())))));
        }

        @Override
        public TermText describe() {
            return TermText.of("restores up to " + TermNumbers.percent(this.strong()) + " of its health every second");
        }
    },
    FAST("Fast", EnemyStat.MOVE_SPEED, 0.6f, Growth.FLAT) {
        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withBaseSpeed(definition.baseSpeed() * (1f + context.tiered(this.strong())));
        }

        @Override
        public TermText describe() {
            return TermText.of("moves faster, up to " + TermNumbers.times(1f + this.strong()) + " its speed");
        }
    },
    TOUGH("Tough", 1f) {
        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withHealthAndPrice(Math.round(definition.baseHealth() * (1f + context.tiered(this.strong()))),
                    definition.price());
        }

        @Override
        public boolean changesHealth() {
            return true;
        }

        @Override
        public TermText describe() {
            return TermText.of("has more health, up to " + TermNumbers.times(1f + this.strong()) + " as much");
        }
    };

    private final String title;
    private final Optional<EnemyStat> stat;
    private final float strong;
    private final Growth growth;

    /**
     * @param stat   the stat it raises by a fixed trait, unless its row says otherwise
     * @param strong what tier III gives at Boss, in the stat's points; plating and insulation in points a hit
     * @param growth whether it climbs with rank
     */
    StatAffix(String title, EnemyStat stat, float strong, Growth growth) {
        this.title = title;
        this.stat = Optional.of(stat);
        this.strong = strong;
        this.growth = growth;
    }

    /** A row that raises health, which is no stat, by {@code strong} of it at tier III. */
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

    /** This affix carried at {@code tier}. */
    public CarriedAffix at(AffixTier tier) {
        return new CarriedAffix(this, Optional.of(tier));
    }

    @Override
    public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
        EnemyStat raised = this.stat.orElseThrow();
        float points = this.growth == Growth.CLIMBS ? context.climbing(this.strong) : context.tiered(this.strong);
        return definition.withAdditionalTraits(List.of(IdentifiedTrait.of(this,
                new FixedStatTrait(this, raised, StatModifier.flat(stored(raised, points))))));
    }

    @Override
    public TermText describe() {
        String most = TermNumbers.signed(Math.round(this.strong));
        return TermText.format(this.growth == Growth.CLIMBS
                ? "raises its {} by up to " + most + " at Boss, less at a lower rank or tier"
                : "raises its {} by up to " + most + ", less at a lower tier", this.stat.orElseThrow());
    }

    float strong() {
        return this.strong;
    }

    /** {@code points} as {@code stat} holds them: plating and insulation in hundredths of a point. */
    private static float stored(EnemyStat stat, float points) {
        return switch (stat) {
            case PLATING, INSULATION -> DamageUnits.ofPoints(points);
            case ARMOR, MAGIC_RESIST, MOVE_SPEED, PHYSICAL_DAMAGE_TAKEN, MAGIC_DAMAGE_TAKEN, RESILIENCE, AGILITY,
                 PERIODIC_DAMAGE_TAKEN, SPIRIT, REGENERATION, TENACITY, STEALTH -> points;
        };
    }

    /** Whether a row's value climbs the rank ladder or is the same at every rank. */
    private enum Growth {
        CLIMBS,
        FLAT
    }
}
