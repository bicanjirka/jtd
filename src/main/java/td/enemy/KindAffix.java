package td.enemy;

import td.damage.DamageUnits;
import td.effect.InvisibleTemplate;
import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatUnit;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What an enemy is rather than how much of it: {@link AffixFamily#KIND}. Each has a few strengths and one fixed
 * weakness that tells the player what to bring. A row is a list of parts, its weakness last; armor, magic resist,
 * plating and insulation climb the rank ladder, everything else is the same at every rank.
 */
public enum KindAffix implements Affix {
    IRON("Iron", stat(EnemyStat.ARMOR, 250f), stat(EnemyStat.PLATING, 25f),
            stat(EnemyStat.MAGIC_DAMAGE_TAKEN, 0.25f)),
    HOLY("Holy", stat(EnemyStat.MAGIC_RESIST, 250f), stat(EnemyStat.INSULATION, 25f), stat(EnemyStat.SPIRIT, 50f),
            stat(EnemyStat.PHYSICAL_DAMAGE_TAKEN, 0.25f)),
    STONE("Stone", stat(EnemyStat.PHYSICAL_DAMAGE_TAKEN, -0.3f), stat(EnemyStat.MAGIC_DAMAGE_TAKEN, -0.3f),
            stat(EnemyStat.RESILIENCE, 60f), new Speed(0.8f)),
    HARDY("Hardy", stat(EnemyStat.PERIODIC_DAMAGE_TAKEN, -0.5f), stat(EnemyStat.TENACITY, 60f), new Regeneration(0.01f),
            stat(EnemyStat.RESILIENCE, -50f)),
    SLIPPERY("Slippery", stat(EnemyStat.AGILITY, 60f), stat(EnemyStat.TENACITY, 60f), new Health(0.8f)),
    DARK("Dark", new Phase(2f, 8f), stat(EnemyStat.AGILITY, 40f), stat(EnemyStat.MAGIC_DAMAGE_TAKEN, 0.25f)),
    WILD("Wild", new Speed(1.3f), new Regeneration(0.02f), stat(EnemyStat.AGILITY, -50f));

    private final String title;
    private final List<Part> parts;

    KindAffix(String title, Part... parts) {
        this.title = title;
        this.parts = List.of(parts);
    }

    @Override
    public String title() {
        return this.title;
    }

    @Override
    public AffixFamily family() {
        return AffixFamily.KIND;
    }

    @Override
    public boolean changesHealth() {
        return this.parts.stream().anyMatch(Health.class::isInstance);
    }

    @Override
    public Set<EnemyStat> changedStats() {
        return this.parts.stream().flatMap(part -> part.changed().stream()).collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Reshapes the body first, so a share of health measures the kind's own health, then adds every trait in one call:
     * traits added one at a time under the affix's id would replace each other.
     */
    @Override
    public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
        EnemyDefinition reshaped = this.parts.stream()
                .reduce(definition, (kind, part) -> part.reshape(kind, context, this), (_, b) -> b);
        return reshaped.withAdditionalTraits(this.parts.stream()
                .flatMap(part -> part.traits(reshaped, context, this).stream())
                .map(trait -> IdentifiedTrait.of(this, trait)).toList());
    }

    @Override
    public TermText describe() {
        List<Part> strengths = this.parts.subList(0, this.parts.size() - 1);
        String climbing = strengths.stream().filter(Part::climbs).map(Part::words).collect(Collectors.joining(" and "));
        Stream<String> atTop = climbing.isEmpty() ? Stream.empty() : Stream.of(climbing + " at Champion, less at a lower rank");
        String said = Stream.concat(atTop, strengths.stream().filter(part -> !part.climbs()).map(Part::words))
                .collect(Collectors.joining(", "));
        return TermText.of(said + ", but " + this.parts.getLast().words());
    }

    private static Part stat(EnemyStat stat, float value) {
        return new Stat(stat, value);
    }

    /** One piece of what a kind is. */
    private sealed interface Part {

        /** {@code definition} with its body or abilities changed by this piece, for {@code kind}. */
        default EnemyDefinition reshape(EnemyDefinition definition, AffixContext context, KindAffix kind) {
            return definition;
        }

        /** The traits this piece adds to {@code definition}, for {@code kind} at {@code context}'s rank. */
        default List<TraitTemplate> traits(EnemyDefinition definition, AffixContext context, KindAffix kind) {
            return List.of();
        }

        /** The stats it changes; health is no stat. */
        Set<EnemyStat> changed();

        /** What it does, as its row's sentence reads it. */
        String words();

        /** Whether it grows with rank, so the sentence gives its value at Champion. */
        default boolean climbs() {
            return false;
        }
    }

    /**
     * A fixed change to one stat, in the stat's points, damage taken as a share; plating and insulation in points a
     * hit. Armor-like defences climb the rank ladder.
     */
    private record Stat(EnemyStat stat, float value) implements Part {

        @Override
        public List<TraitTemplate> traits(EnemyDefinition definition, AffixContext context, KindAffix kind) {
            float shown = this.climbs() ? context.climbing(this.value) : this.value;
            float stored = this.stat == EnemyStat.PLATING || this.stat == EnemyStat.INSULATION
                    ? DamageUnits.ofPoints(shown) : shown;
            return List.of(new FixedStatTrait(kind, this.stat, StatModifier.flat(stored)));
        }

        @Override
        public Set<EnemyStat> changed() {
            return Set.of(this.stat);
        }

        @Override
        public String words() {
            String amount = this.stat.unit() == StatUnit.PERCENT ? TermNumbers.signedPercent(this.value)
                    : TermNumbers.signed(Math.round(this.value));
            return amount + " " + this.stat.title().toLowerCase(Locale.ROOT);
        }

        @Override
        public boolean climbs() {
            return Stream.of(EnemyStat.ARMOR, EnemyStat.MAGIC_RESIST, EnemyStat.PLATING, EnemyStat.INSULATION)
                    .anyMatch(this.stat::equals);
        }
    }

    /** Its speed, scaled. */
    private record Speed(float factor) implements Part {

        @Override
        public EnemyDefinition reshape(EnemyDefinition definition, AffixContext context, KindAffix kind) {
            return definition.withBaseSpeed(definition.baseSpeed() * this.factor);
        }

        @Override
        public Set<EnemyStat> changed() {
            return Set.of(EnemyStat.MOVE_SPEED);
        }

        @Override
        public String words() {
            return this.factor > 1f ? TermNumbers.times(this.factor) + " its speed"
                    : TermNumbers.percent(this.factor) + " of its speed";
        }
    }

    /** Its health, scaled. */
    private record Health(float factor) implements Part {

        @Override
        public EnemyDefinition reshape(EnemyDefinition definition, AffixContext context, KindAffix kind) {
            return definition.withHealthAndPrice(Math.round(definition.baseHealth() * this.factor), definition.price());
        }

        @Override
        public Set<EnemyStat> changed() {
            return Set.of();
        }

        @Override
        public String words() {
            return TermNumbers.percent(this.factor) + " of its health";
        }
    }

    /** A share of one member's health restored every second. */
    private record Regeneration(float share) implements Part {

        @Override
        public List<TraitTemplate> traits(EnemyDefinition definition, AffixContext context, KindAffix kind) {
            return List.of(new RegenerationTrait(context.memberHealthPoints(definition) * this.share));
        }

        @Override
        public Set<EnemyStat> changed() {
            return Set.of(EnemyStat.REGENERATION);
        }

        @Override
        public String words() {
            return "restores " + TermNumbers.percent(this.share) + " of its health a second";
        }
    }

    /** Invisible for a while, every so often. */
    private record Phase(float seconds, float everySeconds) implements Part {

        @Override
        public EnemyDefinition reshape(EnemyDefinition definition, AffixContext context, KindAffix kind) {
            return definition.withAdditionalAbilities(List.of(IdentifiedAbility.of(kind, new Ability(AbilityTerm.PHASE,
                    new PeriodicTrigger(ticks(this.everySeconds)),
                    new ApplyEffectAction(new InvisibleTemplate(ticks(this.seconds)), new SelfTarget())).withCast(CastTime.walking(10)))));
        }

        @Override
        public Set<EnemyStat> changed() {
            return Set.of(EnemyStat.STEALTH);
        }

        @Override
        public String words() {
            return "turns invisible for " + TermNumbers.seconds(this.seconds) + " of every "
                    + TermNumbers.seconds(this.everySeconds);
        }

        private static int ticks(float seconds) {
            return Math.round(seconds * TickRate.TICKS_PER_SECOND);
        }
    }
}
