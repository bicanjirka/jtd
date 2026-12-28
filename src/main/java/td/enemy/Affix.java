package td.enemy;

import td.stat.EnemyStat;
import td.term.Term;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * An adjective a wave script puts before an enemy, each one generic twist on top of what its type and rank make
 * it. A row changes the definition once, when the script is parsed; what it adds is identified by the affix, so it
 * stacks with the enemy's own traits and abilities and never replaces a rank step. Each row holds its own numbers, a
 * value for each rank where it grows with rank, so tuning an affix edits its row alone. The rows live in one enum per
 * {@link AffixFamily}.
 * <p>
 * A row measures itself against {@link AffixContext}, the rank or one member's health, so it means as much on a swarm
 * member as on a boss. What it adds is listed under the affix on the sheet, not beside the enemy's own. Spawns don't
 * inherit affixes.
 */
public sealed interface Affix extends Term permits AuraAffix, TrickAffix, StatAffix, ProofAffix,
        KindAffix {

    /** The affix written as {@code word}, if any. */
    static Optional<Affix> of(String word) {
        return all().stream().filter(affix -> affix.word().equals(word)).findFirst();
    }

    /** Every affix: the families in the order a name lists them, each family's rows in declaration order. */
    static List<Affix> all() {
        return Stream.of(AuraAffix.values(), TrickAffix.values(), StatAffix.values(), ProofAffix.values(),
                        KindAffix.values())
                .flatMap(Arrays::stream).map(Affix.class::cast).toList();
    }

    /**
     * The order a slot's affixes apply in, whatever the order written: the ones that change health first, so a share of
     * health measures the final health, then the rest as {@link #all()} lists them.
     */
    static Comparator<Affix> applicationOrder() {
        List<Affix> all = all();
        return Comparator.comparing((Affix affix) -> !affix.changesHealth()).thenComparing(all::indexOf);
    }

    /**
     * The order an enemy's name lists its affixes in, whatever the order written: the ones that take no place first,
     * then as {@link #all()} lists them.
     */
    static Comparator<Affix> nameOrder() {
        List<Affix> all = all();
        return Comparator.comparing(Affix::takesAPlace).thenComparing(all::indexOf);
    }

    /** Its constant's name; every row is an enum constant. */
    String name();

    AffixFamily family();

    /** How a wave script writes it. */
    default String word() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    @Override
    default String key() {
        return "affix." + this.word();
    }

    /** This affix as a script's bare word carries it. */
    default CarriedAffix plain() {
        return new CarriedAffix(this, Optional.empty());
    }

    /** What it scales the enemy's body by. */
    default float sizeMultiplier() {
        return 1f;
    }

    /** What it scales the enemy's bounty by. */
    default float bountyMultiplier() {
        return 1f;
    }

    /** Whether a tower that picks one target must aim at an enemy carrying it. */
    default boolean taunts() {
        return false;
    }

    /** Whether an enemy carrying it keeps its place behind the one its wave sends before it. */
    default boolean follows() {
        return false;
    }

    /**
     * Whether no swarm may carry it: it works on the allies near it, so each member would cast it, and what allies get
     * from several casters adds up.
     */
    default boolean refusedOnSwarm() {
        return false;
    }

    /** Whether it changes the enemy's health. */
    default boolean changesHealth() {
        return false;
    }

    /**
     * The stats it changes by a fixed amount, a weakness included; a slot never carries two affixes that change the
     * same stat. One that reads the enemy's sheet or the level, rather than setting an amount, declares none.
     */
    default Set<EnemyStat> changedStats() {
        return Set.of();
    }

    /** Whether it takes one of the places a slot has for affixes. */
    default boolean takesAPlace() {
        return true;
    }

    /** Whether one slot may not carry both: they undo each other, or one would leave the other nothing to answer. */
    default boolean excludes(Affix other) {
        return false;
    }

    /** Why it cannot go on {@code definition}, if it cannot. */
    default Optional<String> problemWith(EnemyDefinition definition) {
        return Optional.empty();
    }

    /** {@code definition} with this affix's change, if any; {@link EnemyDefinition#withAffixes} records it. */
    default EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
        return definition;
    }
}
