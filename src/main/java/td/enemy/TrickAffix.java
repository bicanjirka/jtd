package td.enemy;

import td.effect.EffectKind;
import td.effect.ShieldTemplate;
import td.stat.EnemyStat;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/** The affixes that change how an enemy plays, or what it pays: {@link AffixFamily#TRICK}. */
public enum TrickAffix implements Affix {
    HUGE("Huge") {
        private final float health = 2.5f;
        private final float speed = 0.75f;
        private final float size = 1.4f;

        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition
                    .withHealthAndPrice(Math.round(definition.baseHealth() * this.health), definition.price())
                    .withBaseSpeed(definition.baseSpeed() * this.speed);
        }

        @Override
        public boolean changesHealth() {
            return true;
        }

        @Override
        public Set<EnemyStat> changedStats() {
            return Set.of(EnemyStat.MOVE_SPEED);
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
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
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
    SHIELDED("Shielded") {
        private final float below = 0.5f;
        private final float share = 0.3f;

        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withAdditionalAbilities(List.of(IdentifiedAbility.of(this, new Ability(AbilityTerm.PANIC,
                    new HealthThresholdTrigger(this.below),
                    new ApplyEffectAction(ShieldTemplate.untilBroken(context.memberHealthPoints(definition) * this.share),
                            new SelfTarget())).withCast(CastTime.walking(10)))));
        }

        @Override
        public TermText describe() {
            return TermText.format("throws up a {} worth " + TermNumbers.percent(this.share)
                    + " of its health once below " + TermNumbers.percent(this.below) + " of it", EffectKind.SHIELD);
        }
    },
    ROTTING("Rotting") {
        private final float speed = 1.3f;
        private final float share = 0.02f;

        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withBaseSpeed(definition.baseSpeed() * this.speed)
                    .withAdditionalTraits(List.of(IdentifiedTrait.of(this,
                            new CrumbleTrait(context.memberHealthPoints(definition) * this.share))));
        }

        @Override
        public Set<EnemyStat> changedStats() {
            return Set.of(EnemyStat.MOVE_SPEED, EnemyStat.REGENERATION);
        }

        @Override
        public TermText describe() {
            return TermText.of("moves at " + TermNumbers.percent(this.speed) + " of its speed but loses "
                    + TermNumbers.percent(this.share) + " of its health every second, so what holds it back kills it");
        }
    },
    TAUNTING("Taunting") {
        @Override
        public boolean taunts() {
            return true;
        }

        @Override
        public TermText describe() {
            return TermText.of("a tower that picks one target aims at it while it is in range, but after an enemy with ").plus(EffectKind.PRIORITY).plus(" or one about to leak");
        }
    },
    ADAPTING("Adapting") {
        private final float armor = 400f;
        private final float perHit = 40f;

        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withAdditionalTraits(List.of(
                    IdentifiedTrait.of(this, AdaptiveResist.againstDominant(context.climbing(this.armor))),
                    IdentifiedTrait.of(this, AdaptiveResist.perHitAgainstDominant(context.climbing(this.perHit)))));
        }

        @Override
        public TermText describe() {
            return TermText.of("settles on armor and plating, or magic resist and insulation, against whichever damage"
                    + " type this level has dealt most, more the more one-sided it was: up to "
                    + TermNumbers.signed(Math.round(this.armor)) + " and " + TermNumbers.signed(Math.round(this.perHit))
                    + " a hit at Champion");
        }
    },
    INVISIBLE("Invisible") {
        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withBase(EnemyStat.STEALTH, 1f);
        }

        @Override
        public Set<EnemyStat> changedStats() {
            return Set.of(EnemyStat.STEALTH);
        }

        @Override
        public TermText describe() {
            return TermText.format("stays hidden: no tower can aim at it until a {}, a {} or a {} shows it", EffectKind.REVEALED, EffectKind.BURN, EffectKind.SOULFIRE);
        }
    },
    ENRAGED("Enraged") {
        private final HurtSpeedTrait rage = new HurtSpeedTrait(1.5f);

        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withAdditionalTraits(List.of(IdentifiedTrait.of(this, this.rage)));
        }

        @Override
        public Set<EnemyStat> changedStats() {
            return Set.of(EnemyStat.MOVE_SPEED);
        }

        @Override
        public TermText describe() {
            return this.rage.entry().text();
        }
    },
    BLINDING("Blinding") {
        private final LeaveZoneAction field = LeaveZoneAction.blindingField(2f,
                Math.round(6 * TickRate.TICKS_PER_SECOND), 0.75f);

        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withAdditionalAbilities(List.of(IdentifiedAbility.of(this,
                    new Ability(AbilityTerm.BLINDING_BURST, new OnDeathTrigger(), this.field))));
        }

        @Override
        public boolean refusedOnSwarm() {
            return true;
        }

        @Override
        public TermText describe() {
            return TermText.of("as it dies, blinds the towers within " + TermNumbers.cells(this.field.radiusCells())
                    + " for " + TermNumbers.seconds(this.field.lifetimeTicks() / TickRate.TICKS_PER_SECOND)
                    + ": they miss " + TermNumbers.percent(this.field.onTowers().missChance()) + " of their hits");
        }
    },
    UNITED("United") {
        private final float perAllyAtChampion = 20f;
        private final int mostAllies = 10;

        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withAdditionalTraits(List.of(IdentifiedTrait.of(this,
                    HivemindTrait.near(context.climbing(this.perAllyAtChampion), this.mostAllies))));
        }

        @Override
        public Set<EnemyStat> changedStats() {
            return Set.of(EnemyStat.ARMOR, EnemyStat.MAGIC_RESIST);
        }

        @Override
        public TermText describe() {
            return TermText.of("grows tougher for every ally beside it, up to " + this.mostAllies + " of them: up to "
                    + TermNumbers.signed(Math.round(this.perAllyAtChampion)) + " armor and magic resist each at Champion");
        }
    },
    FOLLOWING("Following") {
        @Override
        public boolean follows() {
            return true;
        }

        @Override
        public TermText describe() {
            return TermText.of("keeps its distance behind the enemy sent before it: walks at that one's pace, comes up at its"
                    + " own speed if left behind and waits if ahead; once that one is gone or carried off, it keeps to the one that one"
                    + " followed, or walks at its own pace");
        }
    },
    POOR("Poor") {
        private final float bounty = 0.5f;

        @Override
        public float bountyMultiplier() {
            return this.bounty;
        }

        @Override
        public boolean takesAPlace() {
            return false;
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
        public boolean takesAPlace() {
            return false;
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

    TrickAffix(String title) {
        this.title = title;
    }

    @Override
    public String title() {
        return this.title;
    }

    @Override
    public AffixFamily family() {
        return AffixFamily.TRICK;
    }

    /** Every stat but speed: health is no stat, and a doubled speed would be a different affix. */
    private static Stream<EnemyStat> exaltedStats() {
        return Stream.of(EnemyStat.values()).filter(stat -> stat != EnemyStat.MOVE_SPEED);
    }
}
