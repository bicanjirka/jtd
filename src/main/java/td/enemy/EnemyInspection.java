package td.enemy;

import td.damage.DamageType;
import td.damage.DamageUnits;
import td.effect.ActiveEffects;
import td.effect.Bleed;
import td.effect.Effect;
import td.effect.EffectDynamics;
import td.effect.EffectKind;
import td.effect.HealShare;
import td.effect.ShieldShare;
import td.stat.EnemyStat;
import td.stat.StatBreakdown;
import td.stat.StatModifier;
import td.stat.StatPart;
import td.stat.StatRecorder;
import td.term.TermText;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * An immutable snapshot of one enemy for display: identity, health, every resolved stat, active
 * effects, the kinds they keep out, what the next freeze lasts, one line per trait, and what became
 * of it. Taken on the thread
 * that owns the mob and read anywhere: the panes read an enemy through this, never its live stats.
 *
 * @param health       current health in points
 * @param maxHealth    full health in points
 * @param stats        every stat's resolved value
 * @param effects      active effects in kind order
 * @param record       what it has been through so far
 * @param baseStats    every stat before traits and effects
 * @param immunities   what it cannot take now, and what keeps it out
 * @param affixes      the affixes its script gave it, in the order written, each with what it added
 * @param traitEntries every trait of its own as a term, with its sentence; an affix's is under its affix
 * @param abilityEntries every ability of its own as a term, with its sentence; an affix's is under its affix
 * @param casts        every ability that takes time to cast, an affix's too, as it stands now
 * @param breakdowns   what each shown stat is made of
 * @param leakCost     what it costs if it leaks
 */
public record EnemyInspection(String name, String description, Rank rank, BodyArchetype archetype, int health,
                              int maxHealth, int bounty, Map<EnemyStat, Float> stats, List<EffectState> effects,
                              Fate fate,
                              EnemyRecord record, Map<EnemyStat, Float> baseStats, List<Immunity> immunities,
                              List<AffixEntry> affixes, List<TraitEntry> traitEntries, List<AbilityEntry> abilityEntries,
                              List<CastState> casts, Map<EnemyStat, StatBreakdown> breakdowns, LeakCost leakCost) {

    public EnemyInspection {
        stats = Collections.unmodifiableMap(new EnumMap<>(stats));
        effects = List.copyOf(effects);
        baseStats = Collections.unmodifiableMap(new EnumMap<>(baseStats));
        immunities = List.copyOf(immunities);
        affixes = List.copyOf(affixes);
        traitEntries = List.copyOf(traitEntries);
        abilityEntries = List.copyOf(abilityEntries);
        casts = List.copyOf(casts);
        breakdowns = breakdowns.isEmpty() ? Map.of() : Collections.unmodifiableMap(new EnumMap<>(breakdowns));
    }

    /**
     * {@code mob} as it is now, read from its parts, so a new field adds no public query to the mob;
     * {@link DefinedEnemyMob#inspect()} is the way in.
     */
    static EnemyInspection of(DefinedEnemyMob mob, EnemyCatalog catalog) {
        ActiveEffects live = mob.stats().live();
        EnemyDefinition definition = mob.definition();
        Map<EnemyStat, Float> stats = new EnumMap<>(EnemyStat.class);
        for (EnemyStat stat : EnemyStat.values()) {
            stats.put(stat, mob.stats().value(stat));
        }
        Map<EnemyStat, Float> baseStats = new EnumMap<>(EnemyStat.class);
        Map<EnemyStat, StatBreakdown> breakdowns = new EnumMap<>(EnemyStat.class);
        for (EnemyStat stat : EnemyStat.values()) {
            baseStats.put(stat, mob.stats().base().value(stat));
            if (StatRows.shows(stat, mob.stats().base().value(stat), stats.get(stat))) {
                breakdowns.put(stat, breakdown(mob, stat));
            }
        }
        Set<EffectKind> active = live.activeKinds();
        List<EffectState> effects = new ArrayList<>();
        for (EffectKind kind : mob.effectKindsByGain()) {
            EffectState state = active.contains(kind) ? activeState(live, kind) : EffectState.faded(kind);
            if (kind == EffectKind.SEALED) {
                state = state.withLetsThrough(mob.mechanics().find(MobSeal.class)
                        .map(seal -> OptionalDouble.of(seal.letsThrough())).orElse(OptionalDouble.empty()));
            }
            OptionalDouble nextShare = kind == EffectKind.FREEZE ? mob.effects().nextFreezeShare() : OptionalDouble.empty();
            effects.add(nextShare.isPresent() ? state.withNextShare((float) nextShare.getAsDouble()) : state);
        }
        List<Immunity> immunities = live.blockedKinds().stream()
                .map(kind -> new Immunity(kind, live.keptOutBy(kind))).toList();
        Predicate<TraitId> ownSlot = id -> !id.fromAffix();
        List<TraitEntry> traitEntries = new ArrayList<>(traitEntries(mob, ownSlot));
        definition.disruption().ifPresent(aura -> traitEntries
                .add(TraitEntry.of(TraitTerm.JAM, AbilityText.jam(aura))));
        traitEntries.addAll(mob.mechanics().traitEntries(mob));
        AbilityText.Words words = new AbilityText.Words(id -> catalog.contains(id) ? catalog.get(id).displayName() : id);
        List<AbilityEntry> abilityEntries = Stream.concat(definition.fight().mechanics().stream()
                        .flatMap(mechanic -> mechanic.entry().stream()
                                .map(entry -> new AbilityEntry(entry.term(), entry.text().plus(AbilityText.brought(mechanic.brings(), words))))),
                abilityEntries(definition, ownSlot, words).stream()).toList();
        List<AffixEntry> affixes = definition.affixes().stream()
                .map(carried -> new AffixEntry(carried, traitEntries(mob, TraitId.of(carried.affix())::equals),
                        abilityEntries(definition, TraitId.of(carried.affix())::equals, words))).toList();
        List<EffectKind> castBreakers = mob.effects().castBreakers();
        List<CastState> casts = mob.abilities().casts(mob.life().phase().reached(), mob.getHealthFraction(), words)
                .stream().map(cast -> cast.withBrokenBy(castBreakers)).toList();
        return new EnemyInspection(definition.title(), definition.description(), mob.getRank(), definition.archetype(),
                (mob.getHealth() + DamageUnits.PER_POINT - 1) / DamageUnits.PER_POINT, mob.getMaxHealthPoints(), mob.credits(), stats, effects,
                mob.fate(), mob.life().record(mob.dodges()), baseStats, immunities, affixes, traitEntries,
                abilityEntries, casts, breakdowns, definition.leakCost());
    }

    /**
     * What {@code stat} is made of on {@code mob} now: base, each trait and active effect that changes it, and the
     * result; for regeneration, also what spirit makes it worth, so the result is what a tick restores.
     */
    private static StatBreakdown breakdown(DefinedEnemyMob mob, EnemyStat stat) {
        TraitContext context = mob.stats().traitContext();
        ActiveEffects live = mob.stats().live();
        List<StatPart> parts = new ArrayList<>();
        for (Trait trait : mob.stats().traits()) {
            StatModifier modifier = trait.modifiers(context).get(stat);
            if (!modifier.equals(StatModifier.none())) {
                parts.add(new StatPart(TermText.of(trait.entry().term()), 1, stat, modifier));
            }
        }
        for (EffectKind kind : live.activeKinds()) {
            StatModifier modifier = StatRecorder.of(stat, acc -> live.contributionOf(kind, acc));
            if (!modifier.equals(StatModifier.none())) {
                parts.add(new StatPart(TermText.of(kind), Math.max(1, live.stacks(kind)), stat, modifier));
            }
        }
        float current = mob.stats().value(stat);
        float worth = mob.restoreFactor();
        if (stat == EnemyStat.REGENERATION && worth != 1f && current > 0f) {
            parts.add(new StatPart(TermText.of(EnemyStat.SPIRIT), 1, stat, StatModifier.times(worth)));
            current = current * worth;
        }
        return StatBreakdown.resolved(stat, mob.stats().base().value(stat), parts, current);
    }

    private static List<TraitEntry> traitEntries(DefinedEnemyMob mob, Predicate<TraitId> slotsBy) {
        TraitContext context = mob.stats().traitContext();
        return mob.definition().traitSlots().stream().filter(slot -> slotsBy.test(slot.id())).map(IdentifiedTrait::template)
                .map(trait -> trait.worksIn(context) ? trait.entry() : trait.entry().asDormant()).toList();
    }

    /** An ability that sets off a mechanic that says itself on the sheet is not said again. */
    private static List<AbilityEntry> abilityEntries(EnemyDefinition definition, Predicate<TraitId> slotsBy,
                                                     AbilityText.Words words) {
        return definition.abilitySlots().stream().filter(slot -> slotsBy.test(slot.id())).map(IdentifiedAbility::ability)
                .filter(ability -> !AbilityText.saidByItsMechanic(ability.action()))
                .map(ability -> new AbilityEntry(ability.term(), AbilityText.of(ability, words))).toList();
    }

    private static EffectState activeState(ActiveEffects live, EffectKind kind) {
        OptionalInt remaining = kind.isFuelPool() ? live.burnoutTicks(kind) : live.remainingTicks(kind);
        return EffectState.of(kind, remaining).withStacks(live.stacks(kind))
                .withLevel(live.slowNow(kind))
                .withClockTicks(live.clockTicks(kind))
                .withFullness(live.fullness(kind))
                .withFuel(live.find(kind).map(EnemyInspection::pointsLeft).orElse(OptionalDouble.empty()))
                .withShares(live.find(kind).map(EnemyInspection::sharesOf).orElse(List.of()))
                .withPhase(phaseOf(live, kind))
                .withSources(live.sources(kind));
    }

    /** What an effect that holds an amount has left of it; empty for any other. */
    private static OptionalDouble pointsLeft(Effect effect) {
        return switch (effect.dynamics()) {
            case EffectDynamics.Amount amount -> OptionalDouble.of(amount.pointsLeft());
            case EffectDynamics.OneClock _, EffectDynamics.Shares _ -> OptionalDouble.empty();
        };
    }

    private static Optional<CountPhase> phaseOf(ActiveEffects live, EffectKind kind) {
        if (!kind.isCount()) {
            return Optional.empty();
        }
        if (live.isHeld(kind)) {
            return Optional.of(CountPhase.HELD);
        }
        return live.find(kind).map(count -> count.remainingTicks() > 0 ? CountPhase.HOLDING : CountPhase.FADING);
    }

    private static List<ShareState> sharesOf(Effect effect) {
        List<ShareState> shares = new ArrayList<>();
        effect.healShares().forEach(heal -> shares.add(ShareState.of(heal)));
        effect.shieldShares().forEach(shield -> shares.add(ShareState.of(shield)));
        effect.bleeds().forEach(bleed -> shares.add(ShareState.of(bleed)));
        return shares;
    }


    /** An affix, with the traits and abilities it added to this enemy and what they do at its rank. */
    public record AffixEntry(CarriedAffix carried, List<TraitEntry> traits, List<AbilityEntry> abilities) {

        public AffixEntry {
            traits = List.copyOf(traits);
            abilities = List.copyOf(abilities);
        }
    }

    /** An effect kind this enemy cannot take now, and what keeps it out. */
    public record Immunity(EffectKind kind, Optional<EffectKind> keptOutBy) {
    }

    /** Whether a leak ends the level, whatever lives are left. */
    public boolean takesAllLives() {
        return this.leakCost == LeakCost.LEVEL;
    }

    public float stat(EnemyStat stat) {
        return this.stats.get(stat);
    }

    /** What happened to the enemy; a snapshot of a gone enemy keeps its last values. */
    public enum Fate {
        ALIVE,
        KILLED,
        LEAKED,
        HATCHED
    }

    /**
     * One active effect.
     *
     * @param remainingTicks ticks left, or until it next loses a stack; a fuel pool's until it burns out if nothing
     *                       feeds it; empty for a held count
     * @param stacks         a stacking kind's stack count, or how many Bleeds; {@code 0} for other kinds
     * @param level          how much speed a chill takes away, from {@code 0} to {@code 1}; {@code 0} for other kinds
     * @param fuel           the points a fuel pool has left to deal, or a Backlash to turn; empty for other kinds
     * @param shares         each source's heal or shield, or each Bleed; empty for other kinds
     * @param phase          where a count stands: held by its source, holding after an application, or fading; empty
     *                       for every other kind
     * @param sources        how many towers keep a share of a kind in shares of stacks; {@code 0} for other kinds
     */
    public record EffectState(EffectKind kind, OptionalInt remainingTicks, int stacks, float level,
                              OptionalInt clockTicks, OptionalDouble fullness, OptionalDouble fuel, boolean faded,
                              OptionalDouble nextShare, List<ShareState> shares, Optional<CountPhase> phase,
                              int sources, OptionalDouble letsThrough) {

        public EffectState {
            shares = List.copyOf(shares);
        }

        /** An effect with no stacks, level or shares; add them with the {@code withX} copies. */
        public static EffectState of(EffectKind kind, OptionalInt remainingTicks) {
            return new EffectState(kind, remainingTicks, 0, 0f, OptionalInt.empty(), OptionalDouble.empty(),
                    OptionalDouble.empty(), false, OptionalDouble.empty(), List.of(), Optional.empty(), 0, OptionalDouble.empty());
        }

        /** A freeze that ended while its meter still runs. */
        public static EffectState faded(EffectKind kind) {
            return new EffectState(kind, OptionalInt.empty(), 0, 0f, OptionalInt.empty(), OptionalDouble.empty(),
                    OptionalDouble.empty(), true, OptionalDouble.empty(), List.of(), Optional.empty(), 0, OptionalDouble.empty());
        }

        public EffectState withStacks(int stacks) {
            return new EffectState(this.kind, this.remainingTicks, stacks, this.level, this.clockTicks, this.fullness,
                    this.fuel, this.faded, this.nextShare, this.shares, this.phase, this.sources, this.letsThrough);
        }

        public EffectState withLevel(float level) {
            return new EffectState(this.kind, this.remainingTicks, this.stacks, level, this.clockTicks, this.fullness,
                    this.fuel, this.faded, this.nextShare, this.shares, this.phase, this.sources, this.letsThrough);
        }

        public EffectState withClockTicks(OptionalInt clockTicks) {
            return new EffectState(this.kind, this.remainingTicks, this.stacks, this.level, clockTicks, this.fullness,
                    this.fuel, this.faded, this.nextShare, this.shares, this.phase, this.sources, this.letsThrough);
        }

        public EffectState withFullness(OptionalDouble fullness) {
            return new EffectState(this.kind, this.remainingTicks, this.stacks, this.level, this.clockTicks, fullness,
                    this.fuel, this.faded, this.nextShare, this.shares, this.phase, this.sources, this.letsThrough);
        }

        public EffectState withFuel(OptionalDouble fuel) {
            return new EffectState(this.kind, this.remainingTicks, this.stacks, this.level, this.clockTicks,
                    this.fullness, fuel, this.faded, this.nextShare, this.shares, this.phase, this.sources, this.letsThrough);
        }

        public EffectState withNextShare(float nextShare) {
            return new EffectState(this.kind, this.remainingTicks, this.stacks, this.level, this.clockTicks,
                    this.fullness, this.fuel, this.faded, OptionalDouble.of(nextShare), this.shares, this.phase,
                    this.sources, this.letsThrough);
        }

        public EffectState withShares(List<ShareState> shares) {
            return new EffectState(this.kind, this.remainingTicks, this.stacks, this.level, this.clockTicks,
                    this.fullness, this.fuel, this.faded, this.nextShare, shares, this.phase, this.sources, this.letsThrough);
        }

        public EffectState withPhase(Optional<CountPhase> phase) {
            return new EffectState(this.kind, this.remainingTicks, this.stacks, this.level, this.clockTicks,
                    this.fullness, this.fuel, this.faded, this.nextShare, this.shares, phase, this.sources, this.letsThrough);
        }

        public EffectState withLetsThrough(OptionalDouble letsThrough) {
            return new EffectState(this.kind, this.remainingTicks, this.stacks, this.level, this.clockTicks,
                    this.fullness, this.fuel, this.faded, this.nextShare, this.shares, this.phase, this.sources, letsThrough);
        }

        public EffectState withSources(int sources) {
            return new EffectState(this.kind, this.remainingTicks, this.stacks, this.level, this.clockTicks,
                    this.fullness, this.fuel, this.faded, this.nextShare, this.shares, this.phase, sources, this.letsThrough);
        }
    }

    /** Where a count stands, for the inspector. */
    public enum CountPhase {
        /** A pool, a field or an aura holds it: it loses nothing while that lasts. */
        HELD,
        /** An application's hold runs: it loses nothing until that ends. */
        HOLDING,
        /** Nothing holds it: it loses a stack each fade step. */
        FADING
    }

    /**
     * One source's heal or shield, or one Bleed.
     *
     * @param amount         a heal's regeneration in points a second, what a shield has left in points, or what a cell
     *                       walked costs under a Bleed in points
     * @param max            the pool a shield was cast with; a heal's or a Bleed's own amount
     * @param restrictedTo   the one damage type a shield takes; empty for every type, for a heal and for a Bleed
     * @param remainingTicks ticks left; empty for a shield that lasts until broken
     */
    public record ShareState(float amount, float max, Optional<DamageType> restrictedTo, OptionalInt remainingTicks) {

        static ShareState of(HealShare heal) {
            float perSecond = DamageUnits.inPoints(heal.perTick()) * TickRate.TICKS_PER_SECOND;
            return new ShareState(perSecond, perSecond, Optional.empty(), OptionalInt.of(heal.remainingTicks()));
        }

        static ShareState of(Bleed bleed) {
            float perCell = DamageUnits.inPoints(bleed.perCell().amount());
            return new ShareState(perCell, perCell, Optional.empty(), OptionalInt.of(bleed.remainingTicks()));
        }

        static ShareState of(ShieldShare shield) {
            return new ShareState(DamageUnits.inPoints(shield.remaining()), DamageUnits.inPoints(shield.max()),
                    shield.restrictedTo(), shield.remainingTicks() == Effect.LASTING_TICKS ? OptionalInt.empty()
                            : OptionalInt.of(shield.remainingTicks()));
        }
    }
}
