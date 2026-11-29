package td.enemy;

import td.damage.DamageType;
import td.effect.EffectKind;
import td.effect.EffectTemplate;
import td.effect.HealTemplate;
import td.effect.ResolveTemplate;
import td.effect.ShieldTemplate;
import td.effect.SprintTemplate;
import td.stat.DisruptionAura;
import td.stat.EnemyStat;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * An adjective a wave script puts before an enemy, each one generic twist on top of what its type and rank make
 * it. A row changes the definition once, when the script is parsed; what it adds is identified by the affix, so it stacks with
 * the enemy's own traits and abilities and never replaces a rank step. Rows apply in the order declared here:
 * Hulking first, so a share of health measures the hulking health, and Exalted next, so it doubles only the
 * enemy's own sheet. Each row holds its own numbers, a value for each rank where it grows with rank, so tuning an
 * affix edits its row alone.
 * <p>
 * A row measures itself against {@link AffixContext}, the rank or one member's health, so it means as much on a swarm
 * member as on a boss. What it adds is listed under the affix on the sheet, not beside the enemy's own. Spawns don't
 * inherit affixes.
 */
public enum Affix implements Term {
    HULKING("Hulking") {
        private final float health = 2.5f;
        private final float speed = 0.75f;
        private final float size = 1.4f;

        @Override
        EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition
                    .withHealthAndPrice(Math.round(definition.baseHealth() * this.health), definition.price())
                    .withBaseSpeed(definition.baseSpeed() * this.speed);
        }

        @Override
        public float sizeMultiplier() {
            return this.size;
        }

        @Override
        public TermText describe() {
            return TermText.of("has " + TermNumbers.times(this.health) + " health but moves at "
                    + TermNumbers.percent(this.speed) + " of its speed, and is bigger");
        }
    },
    EXALTED("Exalted") {
        private final float strength = 2f;
        private final float weakness = 0.5f;

        @Override
        EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return exaltedStats().reduce(definition, (exalted, stat) -> exalted.withBase(stat,
                    this.exaltedBase(stat, definition.baseStats().value(stat))), (_, b) -> b);
        }

        @Override
        public Optional<String> problemWith(EnemyDefinition definition) {
            return exaltedStats().anyMatch(stat -> definition.baseStats().value(stat) != stat.defaultBase())
                    ? Optional.empty()
                    : Optional.of("it has no stat off its default to raise");
        }

        @Override
        public TermText describe() {
            return TermText.of("is stronger in every stat it has off the usual, but not in its speed: each strength "
                    + TermNumbers.times(this.strength) + " as far from it, each weakness "
                    + TermNumbers.times(this.weakness) + " as far");
        }

        /** {@code base} made stronger for the enemy: a strength pushed further from the default, a weakness pulled back. */
        private float exaltedBase(EnemyStat stat, float base) {
            float offset = base - stat.defaultBase();
            float factor = switch (stat.direction()) {
                case LOWER -> offset < 0f ? this.weakness : this.strength;
                case HIGHER -> offset > 0f ? this.weakness : this.strength;
                // Neither way is stronger, so there is nothing to raise.
                case NEUTRAL -> 1f;
            };
            return stat.defaultBase() + offset * factor;
        }
    },
    ARMORED("Armored") {
        private final AdaptiveResist armor = AdaptiveResist.against(DamageType.PHYSICAL, 25f, 400f);

        @Override
        EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withAdditionalTraits(List.of(IdentifiedTrait.of(this, this.armor)));
        }

        @Override
        public boolean excludes(Affix other) {
            return other == PLATED;
        }

        @Override
        public TermText describe() {
            return this.armor.entry().text();
        }
    },
    ELUSIVE("Elusive") {
        private final RankValues<Float> agility = RankValues.of(15f, 20f, 25f, 30f, 40f);

        @Override
        EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withAgility(definition.baseStats().value(EnemyStat.AGILITY) + this.agility.at(context.rank()));
        }

        @Override
        public TermText describe() {
            return TermText.of("dodges aimed shots: " + TermNumbers.signed(this.agility.at(Rank.GRUNT))
                    + " agility at Grunt, up to " + TermNumbers.signed(this.agility.at(Rank.BOSS)) + " at Boss");
        }
    },
    REGENERATING("Regenerating") {
        private final float share = 0.02f;

        @Override
        EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withAdditionalTraits(List.of(IdentifiedTrait.of(this,
                    new RegenerationTrait(context.memberHealthPoints(definition) * this.share))));
        }

        @Override
        public boolean excludes(Affix other) {
            return other == WITHERED;
        }

        @Override
        public TermText describe() {
            return TermText.of("restores " + TermNumbers.percent(this.share) + " of its health every second");
        }
    },
    SHIELDED("Shielded") {
        private final float below = 0.5f;
        private final float share = 0.3f;

        @Override
        EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withAdditionalAbilities(List.of(IdentifiedAbility.of(this, new Ability(AbilityTerm.PANIC,
                    new HealthThresholdTrigger(this.below),
                    new ApplyEffectAction(ShieldTemplate.untilBroken(context.memberHealthPoints(definition) * this.share),
                            new SelfTarget())))));
        }

        @Override
        public TermText describe() {
            return TermText.format("throws up a {} worth " + TermNumbers.percent(this.share)
                    + " of its health once below " + TermNumbers.percent(this.below) + " of it", EffectKind.SHIELD);
        }
    },
    WITHERED("Withered") {
        private final float speed = 1.3f;
        private final float share = 0.02f;

        @Override
        EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withBaseSpeed(definition.baseSpeed() * this.speed)
                    .withAdditionalTraits(List.of(IdentifiedTrait.of(this,
                            new CrumbleTrait(context.memberHealthPoints(definition) * this.share))));
        }

        @Override
        public boolean excludes(Affix other) {
            return other == REGENERATING;
        }

        @Override
        public TermText describe() {
            return TermText.of("moves at " + TermNumbers.percent(this.speed) + " of its speed but loses "
                    + TermNumbers.percent(this.share) + " of its health every second, so what holds it back kills it");
        }
    },
    COMMANDING("Commanding") {
        private final RankValues<Integer> stacks = RankValues.of(10, 15, 20, 25, 30);
        private final float reachCells = 2.5f;
        private final int intervalTicks = Math.round(TickRate.TICKS_PER_SECOND);
        // Outlasts the interval, so an ally in reach stays covered and loses it soon after the commander falls.
        private final int holdTicks = Math.round(2 * TickRate.TICKS_PER_SECOND);

        @Override
        EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return this.castOnAllies(definition, AbilityTerm.COMMAND, new PeriodicTrigger(this.intervalTicks),
                    new ResolveTemplate(this.stacks.at(context.rank()), this.holdTicks), this.reachCells);
        }

        @Override
        public TermText describe() {
            return TermText.format("gives the allies near it {}, " + TermNumbers.percent(this.stacks.at(Rank.GRUNT) / 100f)
                    + " less damage taken at Grunt, up to " + TermNumbers.percent(this.stacks.at(Rank.BOSS) / 100f)
                    + " at Boss, while it lives", EffectKind.RESOLVE);
        }

        @Override
        public boolean actsOnAllies() {
            return true;
        }
    },
    VENGEFUL("Vengeful") {
        private final RankValues<Float> seconds = RankValues.of(1.5f, 2f, 2.5f, 3f, 4f);
        private final float reachCells = 2.5f;

        @Override
        EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return this.castOnAllies(definition, AbilityTerm.VENGEANCE, new OnDeathTrigger(),
                    new SprintTemplate(this.ticks(context.rank())), this.reachCells);
        }

        @Override
        public TermText describe() {
            return TermText.format("as it dies, sends the allies near it into a {} for "
                    + TermNumbers.seconds(this.ticks(Rank.GRUNT) / TickRate.TICKS_PER_SECOND) + " at Grunt, up to "
                    + TermNumbers.seconds(this.ticks(Rank.BOSS) / TickRate.TICKS_PER_SECOND) + " at Boss",
                    EffectKind.SPRINTING);
        }

        @Override
        public boolean actsOnAllies() {
            return true;
        }

        private int ticks(Rank rank) {
            return Math.round(this.seconds.at(rank) * TickRate.TICKS_PER_SECOND);
        }
    },
    WARDING("Warding") {
        private final RankValues<Float> points = RankValues.of(40f, 80f, 160f, 320f, 640f);
        private final float reachCells = 3.125f;
        private final int intervalTicks = Math.round(5 * TickRate.TICKS_PER_SECOND);
        private final int holdTicks = Math.round(3 * TickRate.TICKS_PER_SECOND);

        @Override
        EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return this.castOnAllies(definition, AbilityTerm.SHIELD_WALL, new PeriodicTrigger(this.intervalTicks),
                    ShieldTemplate.physicalOnly(this.points.at(context.rank()), this.holdTicks), this.reachCells);
        }

        @Override
        public TermText describe() {
            return TermText.format("gives the allies near it a {} against physical hits from time to time, worth "
                    + TermNumbers.whole(this.points.at(Rank.GRUNT)) + " at Grunt, up to "
                    + TermNumbers.whole(this.points.at(Rank.BOSS)) + " at Boss; magic goes straight through",
                    EffectKind.SHIELD);
        }

        @Override
        public boolean actsOnAllies() {
            return true;
        }
    },
    MENDING("Mending") {
        // What the heal restores a tick; less than a Mender's own, which is the healer.
        private final RankValues<Float> perTick = RankValues.of(0.1f, 0.25f, 0.5f, 1f, 2f);
        private final float reachCells = 2.5f;
        private final int intervalTicks = Math.round(TickRate.TICKS_PER_SECOND);
        // Outlasts the interval, as Command's does.
        private final int holdTicks = Math.round(2 * TickRate.TICKS_PER_SECOND);

        @Override
        EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return this.castOnAllies(definition, AbilityTerm.MEND, new PeriodicTrigger(this.intervalTicks),
                    new HealTemplate(this.perTick.at(context.rank()), this.holdTicks), this.reachCells);
        }

        @Override
        public TermText describe() {
            return TermText.format("gives the allies near it a {} while it lives, stronger with rank", EffectKind.HEAL);
        }

        @Override
        public boolean actsOnAllies() {
            return true;
        }
    },
    JAMMING("Jamming") {
        private final RankValues<DisruptionAura> jam = RankValues.of(new DisruptionAura(100f, 0.3f, 0.6f),
                new DisruptionAura(100f, 0.3f, 0.6f), new DisruptionAura(115f, 0.35f, 0.7f),
                new DisruptionAura(125f, 0.4f, 0.8f), new DisruptionAura(140f, 0.5f, 1f));

        @Override
        EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withDisruption(this.jam.at(context.rank()));
        }

        @Override
        public Optional<String> problemWith(EnemyDefinition definition) {
            return definition.disruption().isPresent() ? Optional.of("it jams towers already") : Optional.empty();
        }

        @Override
        public TermText describe() {
            return TermText.of("jams the towers near it: they fire more slowly and see less far while it is in range, "
                    + "more so with rank");
        }

        @Override
        public boolean actsOnAllies() {
            return true;
        }
    },
    TAUNTING("Taunting") {
        @Override
        public boolean taunts() {
            return true;
        }

        @Override
        public TermText describe() {
            return TermText.format("every tower that picks one target aims at it while it is in range, unless an "
                    + "enemy there carries {}", EffectKind.PRIORITY);
        }
    },
    COLDBLOODED("Coldblooded") {
        private final ShortenedEffectTrait freeze = new ShortenedEffectTrait(EffectKind.FREEZE, 0.5f);

        @Override
        EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withAdditionalTraits(List.of(IdentifiedTrait.of(this, this.freeze)));
        }

        @Override
        public boolean excludes(Affix other) {
            return other == UNSTOPPABLE;
        }

        @Override
        public TermText describe() {
            return this.freeze.entry().text();
        }
    },
    STEADFAST("Steadfast") {
        private final ShortenedEffectTrait daze = new ShortenedEffectTrait(EffectKind.DAZED, 1f / 3f);

        @Override
        EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withAdditionalTraits(List.of(IdentifiedTrait.of(this, this.daze)));
        }

        @Override
        public TermText describe() {
            return this.daze.entry().text();
        }
    },
    PLATED("Plated") {
        private final AdaptiveResist plating = AdaptiveResist.perHitAgainst(DamageType.PHYSICAL, 5f, 30f);

        @Override
        EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withAdditionalTraits(List.of(IdentifiedTrait.of(this, this.plating)));
        }

        @Override
        public boolean excludes(Affix other) {
            return other == ARMORED;
        }

        @Override
        public TermText describe() {
            return this.plating.entry().text();
        }
    },
    FIREPROOF("Fireproof") {
        @Override
        EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withAdditionalTraits(List.of(IdentifiedTrait.of(this, new ImmunityTrait(EffectKind.BURN))));
        }

        @Override
        public TermText describe() {
            return TermText.format("immune to {}, but not to {}", EffectKind.BURN, EffectKind.SOULFIRE);
        }
    },
    UNSTOPPABLE("Unstoppable") {
        private final List<EffectKind> keepsOut = List.of(EffectKind.CHILL, EffectKind.TARRED, EffectKind.DRAGGED,
                EffectKind.ANCHORED);

        @Override
        EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withAdditionalTraits(this.keepsOut.stream()
                    .map(kind -> IdentifiedTrait.of(this, new ImmunityTrait(kind))).toList());
        }

        @Override
        public boolean excludes(Affix other) {
            return other == COLDBLOODED;
        }

        @Override
        public TermText describe() {
            return TermText.format("immune to every slow: {}, {}, {} and {}; a {} or a {} still stops it",
                    EffectKind.CHILL, EffectKind.TARRED, EffectKind.DRAGGED, EffectKind.ANCHORED, EffectKind.FREEZE,
                    EffectKind.DAZED);
        }
    },
    POOR("Poor") {
        private final float bounty = 0.5f;

        @Override
        public float bountyMultiplier() {
            return this.bounty;
        }

        @Override
        public boolean excludes(Affix other) {
            return other == RICH;
        }

        @Override
        public TermText describe() {
            return TermText.of("pays " + TermNumbers.percent(this.bounty) + " of its bounty");
        }
    },
    RICH("Rich") {
        private final float bounty = 2f;

        @Override
        public float bountyMultiplier() {
            return this.bounty;
        }

        @Override
        public boolean excludes(Affix other) {
            return other == POOR;
        }

        @Override
        public TermText describe() {
            return TermText.of("pays " + TermNumbers.times(this.bounty) + " bounty");
        }
    };

    private final String title;

    Affix(String title) {
        this.title = title;
    }

    /** The affix written as {@code word}, if any. */
    public static Optional<Affix> of(String word) {
        return Stream.of(values()).filter(affix -> affix.word().equals(word)).findFirst();
    }

    /** How a wave script writes it. */
    public String word() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String key() {
        return "affix." + this.word();
    }

    @Override
    public String title() {
        return this.title;
    }

    /** What it scales the enemy's body by. */
    public float sizeMultiplier() {
        return 1f;
    }

    /** What it scales the enemy's bounty by. */
    public float bountyMultiplier() {
        return 1f;
    }

    /** Whether a tower that picks one target must aim at an enemy carrying it. */
    public boolean taunts() {
        return false;
    }

    /**
     * Whether it works on the allies near it, so no swarm may carry it: each member would cast it, and what allies get
     * from several casters adds up.
     */
    public boolean actsOnAllies() {
        return false;
    }

    /** Whether one slot may not carry both, because together they undo each other. */
    public boolean excludes(Affix other) {
        return false;
    }

    /** Why it cannot go on {@code definition}, if it cannot. */
    public Optional<String> problemWith(EnemyDefinition definition) {
        return Optional.empty();
    }

    /** {@code definition} with this affix's change, if any; {@link EnemyDefinition#withAffixes} records it. */
    EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
        return definition;
    }

    /** {@code definition} casting {@code template} on every ally within {@code reachCells} cells when {@code trigger} fires. */
    EnemyDefinition castOnAllies(EnemyDefinition definition, AbilityTerm term, AbilityTrigger trigger,
            EffectTemplate template, float reachCells) {
        return definition.withAdditionalAbilities(List.of(IdentifiedAbility.of(this,
                new Ability(term, trigger, new ApplyEffectAction(template, new RadiusTarget(reachCells))))));
    }

    /** Every stat but speed: health is no stat, and a doubled speed would be a different affix. */
    private static Stream<EnemyStat> exaltedStats() {
        return Stream.of(EnemyStat.values()).filter(stat -> stat != EnemyStat.MOVE_SPEED);
    }
}
