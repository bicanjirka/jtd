package td.enemy;

import td.damage.DamageMix;
import td.damage.DamageUnits;
import td.effect.EffectKind;
import td.stat.BaseStats;
import td.stat.DisruptionAura;
import td.stat.EnemyStat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A data-driven enemy type at one {@link Rank}: id, base stats, body, and the {@link Trait}s and
 * {@link Ability}s that give it behaviour. Built once at registration and shared by every mob
 * spawned from it.
 *
 * @param id            the wave-script token it spawns under
 * @param displayName   first line of the in-game info text
 * @param description   second line of the in-game info text
 * @param baseHealth    this rank's health, before {@code healthDivisor} and spawn-shape scaling
 * @param price         bounty per kill, and the score lost if it leaks
 * @param baseSpeed     pixels per tick; {@code 0} never moves
 * @param healthDivisor divides {@code baseHealth} before any other scaling; {@code 1} for none
 * @param traitSlots    always-on traits, resolved per mob at spawn, identified so
 * {@link #withAdditionalTraits} can replace one by id
 * @param abilitySlots  triggered abilities, identified the same way
 * @param baseStats     authored stat bases; speed comes from {@code baseSpeed}, not from here
 * @param disruption    what it does to towers near it, if anything
 * @param livesOnLeak   the lives it takes if it reaches the end of the path, {@link #ALL_LIVES} for every one left
 * @param phases        the phases it fights through, if it is a boss
 * @param way           the course it walks from its lane to its exit
 * @param affixes       the affixes a wave script put on it, in the order written; already applied to the rest
 */
public record EnemyDefinition(
        String id,
        String displayName,
        String description,
        int baseHealth,
        int price,
        float baseSpeed,
        float healthDivisor,
        BodyArchetype archetype,
        List<IdentifiedTrait> traitSlots,
        List<IdentifiedAbility> abilitySlots,
        BaseStats<EnemyStat> baseStats,
        Optional<DisruptionAura> disruption,
        int livesOnLeak,
        List<CarriedAffix> affixes,
        Optional<BossScore> bossScore,
        Phases phases,
        Way way) {

    /**
     * A {@code livesOnLeak} that ends the level: more than any level starts with, yet finite, so a play given lives
     * that cannot run out plays on past it.
     */
    public static final int ALL_LIVES = 1000;

    public EnemyDefinition {
        traitSlots = List.copyOf(traitSlots);
        abilitySlots = List.copyOf(abilitySlots);
        affixes = List.copyOf(affixes);
    }

    /**
     * The required shape: no description, no divisor, traits or
     * abilities. Add the rest with the {@code withX} copies.
     */
    public static EnemyDefinition of(String id, String displayName, int baseHealth, int price, float baseSpeed,
            BodyArchetype archetype) {
        return new EnemyDefinition(id, displayName, "", baseHealth, price, baseSpeed, 1f,
                archetype, List.of(), List.of(), BaseStats.defaults(EnemyStat.class), Optional.empty(),
                1, List.of(), Optional.empty(), Phases.none(), Way.lane());
    }

    /** The affixes' titles in {@link Affix#nameOrder()}, then the noun: {@code "Rich Taunting Walker"}. */
    public String title() {
        return Stream.concat(this.affixes.stream().map(CarriedAffix::affix).sorted(Affix.nameOrder()).map(Affix::title),
                Stream.of(this.displayName)).collect(Collectors.joining(" "));
    }

    /** Whether one of its affixes draws every single-target tower's aim; asked for every enemy in range each tick. */
    public boolean taunts() {
        for (CarriedAffix carried : this.affixes) {
            if (carried.affix().taunts()) {
                return true;
            }
        }
        return false;
    }

    /** What its affixes scale its body by. */
    public float sizeMultiplier() {
        return this.affixes.stream().map(carried -> carried.affix().sizeMultiplier()).reduce(1f, (a, b) -> a * b);
    }

    /** What one member sent at full health pays: its price as its affixes scale it, rounded only once a slot is summed. */
    public float bounty() {
        return this.affixes.stream().map(carried -> carried.affix().bountyMultiplier()).reduce((float) this.price, (a, b) -> a * b);
    }

    /**
     * Applies {@code written} and records it. The affixes apply in {@link Affix#applicationOrder()}, whatever the order
     * written, so one that measures health measures what an earlier one added; the title lists them in its own order.
     */
    public EnemyDefinition withAffixes(List<CarriedAffix> written, AffixContext context) {
        EnemyDefinition applied = written.stream().sorted(Comparator.comparing(CarriedAffix::affix, Affix.applicationOrder()))
                .reduce(this, (definition, carried) -> carried.affix().applyTo(definition, context.applying(carried)),
                        (_, b) -> b);
        List<CarriedAffix> affixes = new ArrayList<>(this.affixes);
        affixes.addAll(written);
        return new EnemyDefinition(applied.id, applied.displayName, applied.description, applied.baseHealth,
                applied.price, applied.baseSpeed, applied.healthDivisor, applied.archetype,
                applied.traitSlots, applied.abilitySlots, applied.baseStats, applied.disruption, applied.livesOnLeak,
                affixes, applied.bossScore, applied.phases, applied.way);
    }

    /** The traits a mob of the authored health spawned against {@code mix} carries, each slot resolved once. */
    public List<Trait> traitsFor(DamageMix mix) {
        return this.traitsFor(mix, this.baseHealth);
    }

    /** The traits one mob born with {@code healthPoints} against {@code mix} carries, each slot resolved once. */
    List<Trait> traitsFor(DamageMix mix, int healthPoints) {
        return this.traitSlots.stream()
                .flatMap(slot -> slot.template().sizedFor(healthPoints).resolvedFor(mix).stream()).toList();
    }

    /** Abilities without their ids. */
    public List<Ability> abilities() {
        return this.abilitySlots.stream().map(IdentifiedAbility::ability).toList();
    }

    /**
     * The largest radius any ability casts at, with the kind it applies; empty if nothing is cast
     * at a radius. The aura ring is drawn from this, never by walking the abilities.
     */
    public Optional<SupportAura> supportAura() {
        SupportAura largest = null;
        for (Ability ability : this.abilities()) {
            Optional<SupportAura> candidate = supportAuraFor(ability.action());
            if (candidate.isPresent() && (largest == null || candidate.get().radiusCells() > largest.radiusCells())) {
                largest = candidate.get();
            }
        }
        return Optional.ofNullable(largest);
    }

    private static Optional<SupportAura> supportAuraFor(AbilityAction action) {
        return switch (action) {
            case ApplyEffectAction apply -> switch (apply.target()) {
                case RadiusTarget radiusTarget -> Optional.of(new SupportAura(apply.template().kind(), radiusTarget.radiusCells()));
                case SelfTarget _, BoundTarget _ -> Optional.empty();
            };
            case BirthAction _, FellCalledAction _ -> Optional.empty();
            case LeaveZoneAction ignored -> Optional.empty();
            case ShoveAlliesAction ignored -> Optional.empty();
            case RewindAction rewind -> switch (rewind.target()) {
                case RadiusTarget radiusTarget -> Optional.of(new SupportAura(EffectKind.HEAL, radiusTarget.radiusCells()));
                case SelfTarget _, BoundTarget _ -> Optional.empty();
            };
            case CleanseAction _, PurgeAction _, AbsorbShadowAction _, MistAction _ -> Optional.empty();
            case FreezeTowersAction ignored -> Optional.empty();
        };
    }

    /**
     * Authors every base stat at once, replacing what an earlier step set; each parameter means what its
     * named method says, plating and insulation in points.
     */
    public EnemyDefinition withStats(float armor, float magicResist, float plating, float insulation,
                                     float agility, float tenacity, float resilience, float spirit) {
        return this.withArmor(armor)
                .withMagicResist(magicResist)
                .withPlating(plating)
                .withInsulation(insulation)
                .withAgility(agility)
                .withTenacity(tenacity)
                .withResilience(resilience)
                .withSpirit(spirit);
    }

    /** Physical mitigation in points: a physical hit is multiplied by {@code 100 / (100 + armor)}. */
    public EnemyDefinition withArmor(float points) {
        return this.withBase(EnemyStat.ARMOR, points);
    }

    /** Magic mitigation in points: a magic hit is multiplied by {@code 100 / (100 + resist)}. */
    public EnemyDefinition withMagicResist(float points) {
        return this.withBase(EnemyStat.MAGIC_RESIST, points);
    }

    /** Points every physical hit loses after mitigation, never below zero. */
    public EnemyDefinition withPlating(float points) {
        return this.withBase(EnemyStat.PLATING, DamageUnits.ofPoints(points));
    }

    /** Points every magic hit loses after mitigation, never below zero. */
    public EnemyDefinition withInsulation(float points) {
        return this.withBase(EnemyStat.INSULATION, DamageUnits.ofPoints(points));
    }

    /**
     * Each point removes 1% of an attacker's crit chance and crit bonus; 100 is crit-immune, and below zero
     * crits land harder.
     */
    public EnemyDefinition withResilience(float points) {
        return this.withBase(EnemyStat.RESILIENCE, points);
    }

    /**
     * An aimed hit misses with chance {@code agility / (agility + 100)}, after the attacker's accuracy; below zero, crits
     * find it more often.
     */
    public EnemyDefinition withAgility(float points) {
        return this.withBase(EnemyStat.AGILITY, points);
    }

    /** How long what doesn't help it lasts on it, in points: see {@link td.stat.StatCurves#durationFactor}. */
    public EnemyDefinition withTenacity(float points) {
        return this.withBase(EnemyStat.TENACITY, points);
    }

    /**
     * Scales the heals and shields it receives by {@code 1 + spirit / 100} and paces its debuffs; below zero
     * both work against it.
     */
    public EnemyDefinition withSpirit(float points) {
        return this.withBase(EnemyStat.SPIRIT, points);
    }

    /** Authors the base of {@code stat} before any trait or effect modifies it; a later step replaces it. */
    EnemyDefinition withBase(EnemyStat stat, float base) {
        return new EnemyDefinition(this.id, this.displayName, this.description, this.baseHealth, this.price,
                this.baseSpeed, this.healthDivisor, this.archetype, this.traitSlots,
                this.abilitySlots, this.baseStats.with(stat, base), this.disruption, this.livesOnLeak, this.affixes, this.bossScore, this.phases, this.way);
    }

    /** Weakens every tower within the aura's radius while this enemy is alive on the board. */
    public EnemyDefinition withDisruption(DisruptionAura aura) {
        return new EnemyDefinition(this.id, this.displayName, this.description, this.baseHealth, this.price,
                this.baseSpeed, this.healthDivisor, this.archetype, this.traitSlots,
                this.abilitySlots, this.baseStats, Optional.of(aura), this.livesOnLeak, this.affixes, this.bossScore, this.phases, this.way);
    }

    /** Takes {@code lives} if it reaches the end of the path; {@link #ALL_LIVES} ends the level. */
    public EnemyDefinition withLivesOnLeak(int lives) {
        return new EnemyDefinition(this.id, this.displayName, this.description, this.baseHealth, this.price,
                this.baseSpeed, this.healthDivisor, this.archetype, this.traitSlots,
                this.abilitySlots, this.baseStats, this.disruption, lives, this.affixes, this.bossScore, this.phases, this.way);
    }

    /** What killing it scores in place of its bounty weighed by rank: a Boss's own score. */
    public EnemyDefinition withBossScore(BossScore score) {
        return new EnemyDefinition(this.id, this.displayName, this.description, this.baseHealth, this.price,
                this.baseSpeed, this.healthDivisor, this.archetype, this.traitSlots,
                this.abilitySlots, this.baseStats, this.disruption, this.livesOnLeak, this.affixes, Optional.of(score), this.phases, this.way);
    }

    /** The phases it fights through as a boss. */
    public EnemyDefinition withPhases(Phases phases) {
        return new EnemyDefinition(this.id, this.displayName, this.description, this.baseHealth, this.price,
                this.baseSpeed, this.healthDivisor, this.archetype, this.traitSlots,
                this.abilitySlots, this.baseStats, this.disruption, this.livesOnLeak, this.affixes, this.bossScore, phases, this.way);
    }

    /** The course it walks, in place of its lane once. */
    public EnemyDefinition withWay(Way way) {
        return new EnemyDefinition(this.id, this.displayName, this.description, this.baseHealth, this.price,
                this.baseSpeed, this.healthDivisor, this.archetype, this.traitSlots,
                this.abilitySlots, this.baseStats, this.disruption, this.livesOnLeak, this.affixes, this.bossScore, this.phases, way);
    }

    /** A rank step's usual change: new health and bounty, everything else kept. */
    public EnemyDefinition withHealthAndPrice(int baseHealth, int price) {
        return new EnemyDefinition(this.id, this.displayName, this.description, baseHealth, price,
                this.baseSpeed, this.healthDivisor, this.archetype, this.traitSlots,
                this.abilitySlots, this.baseStats, this.disruption, this.livesOnLeak, this.affixes, this.bossScore, this.phases, this.way);
    }

    /** The same enemy under another wave-script id; a clone starts here. */
    public EnemyDefinition withId(String id) {
        return new EnemyDefinition(id, this.displayName, this.description, this.baseHealth, this.price,
                this.baseSpeed, this.healthDivisor, this.archetype, this.traitSlots,
                this.abilitySlots, this.baseStats, this.disruption, this.livesOnLeak, this.affixes, this.bossScore, this.phases, this.way);
    }

    public EnemyDefinition withDisplayName(String displayName) {
        return new EnemyDefinition(this.id, displayName, this.description, this.baseHealth, this.price,
                this.baseSpeed, this.healthDivisor, this.archetype, this.traitSlots,
                this.abilitySlots, this.baseStats, this.disruption, this.livesOnLeak, this.affixes, this.bossScore, this.phases, this.way);
    }

    /** Pixels per tick; {@code 0} never moves. */
    public EnemyDefinition withBaseSpeed(float baseSpeed) {
        return new EnemyDefinition(this.id, this.displayName, this.description, this.baseHealth, this.price,
                baseSpeed, this.healthDivisor, this.archetype, this.traitSlots,
                this.abilitySlots, this.baseStats, this.disruption, this.livesOnLeak, this.affixes, this.bossScore, this.phases, this.way);
    }

    public EnemyDefinition withDescription(String description) {
        return new EnemyDefinition(this.id, this.displayName, description, this.baseHealth, this.price,
                this.baseSpeed, this.healthDivisor, this.archetype, this.traitSlots,
                this.abilitySlots, this.baseStats, this.disruption, this.livesOnLeak, this.affixes, this.bossScore, this.phases, this.way);
    }

    public EnemyDefinition withHealthDivisor(float healthDivisor) {
        return new EnemyDefinition(this.id, this.displayName, this.description, this.baseHealth, this.price,
                this.baseSpeed, healthDivisor, this.archetype, this.traitSlots,
                this.abilitySlots, this.baseStats, this.disruption, this.livesOnLeak, this.affixes, this.bossScore, this.phases, this.way);
    }

    /** The body it is drawn as; a clone wears its own look this way. */
    public EnemyDefinition withArchetype(BodyArchetype archetype) {
        return new EnemyDefinition(this.id, this.displayName, this.description, this.baseHealth, this.price,
                this.baseSpeed, this.healthDivisor, archetype, this.traitSlots,
                this.abilitySlots, this.baseStats, this.disruption, this.livesOnLeak, this.affixes, this.bossScore, this.phases, this.way);
    }

    /**
     * Replaces every trait, each anonymous. Use {@link #withAdditionalTraits} to add or replace by
     * id.
     */
    public EnemyDefinition withTraits(List<? extends TraitTemplate> traits) {
        return withIdentifiedTraits(traits.stream().map(IdentifiedTrait::anonymous).toList());
    }

    public EnemyDefinition withIdentifiedTraits(List<IdentifiedTrait> traitSlots) {
        return new EnemyDefinition(this.id, this.displayName, this.description, this.baseHealth, this.price,
                this.baseSpeed, this.healthDivisor, this.archetype, traitSlots,
                this.abilitySlots, this.baseStats, this.disruption, this.livesOnLeak, this.affixes, this.bossScore, this.phases, this.way);
    }

    /**
     * Adds traits by id: one whose id matches a trait it had before replaces it in place, the rest are
     * appended, so several added at once under one id all stay.
     */
    public EnemyDefinition withAdditionalTraits(List<IdentifiedTrait> additions) {
        return withIdentifiedTraits(compose(this.traitSlots, additions, IdentifiedTrait::id));
    }

    /** Drops the trait named {@code name}, if a step before this one authored it. */
    public EnemyDefinition withoutTrait(String name) {
        TraitId id = TraitId.named(name);
        return withIdentifiedTraits(this.traitSlots.stream().filter(slot -> !slot.id().equals(id)).toList());
    }

    public EnemyDefinition withAbilities(List<Ability> abilities) {
        return withIdentifiedAbilities(abilities.stream().map(IdentifiedAbility::anonymous).toList());
    }

    public EnemyDefinition withIdentifiedAbilities(List<IdentifiedAbility> abilitySlots) {
        return new EnemyDefinition(this.id, this.displayName, this.description, this.baseHealth, this.price,
                this.baseSpeed, this.healthDivisor, this.archetype, this.traitSlots,
                abilitySlots, this.baseStats, this.disruption, this.livesOnLeak, this.affixes, this.bossScore, this.phases, this.way);
    }

    /** Adds abilities by id, like {@link #withAdditionalTraits}. */
    public EnemyDefinition withAdditionalAbilities(List<IdentifiedAbility> additions) {
        return withIdentifiedAbilities(compose(this.abilitySlots, additions, IdentifiedAbility::id));
    }

    /** Drops the ability named {@code name}, if a step before this one authored it. */
    public EnemyDefinition withoutAbility(String name) {
        TraitId id = TraitId.named(name);
        return withIdentifiedAbilities(this.abilitySlots.stream().filter(slot -> !slot.id().equals(id)).toList());
    }

    private static <T> List<T> compose(List<T> existing, List<T> additions, Function<T, TraitId> idOf) {
        List<T> result = new ArrayList<>(existing);
        for (T addition : additions) {
            TraitId id = idOf.apply(addition);
            int index = indexOfId(existing, id, idOf);
            if (index >= 0) {
                result.set(index, addition);
            } else {
                result.add(addition);
            }
        }
        return List.copyOf(result);
    }

    private static <T> int indexOfId(List<T> items, TraitId id, Function<T, TraitId> idOf) {
        for (int i = 0; i < items.size(); i++) {
            if (idOf.apply(items.get(i)).equals(id)) {
                return i;
            }
        }
        return -1;
    }
}
