package td.enemy;

import td.effect.EffectKind;
import td.effect.EffectTemplate;
import td.effect.HealTemplate;
import td.effect.ResolveTemplate;
import td.effect.ShieldTemplate;
import td.effect.SprintTemplate;
import td.stat.DisruptionAura;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;

import java.util.List;
import java.util.Optional;

/**
 * The affixes that work on the allies near the enemy, stronger with its rank: {@link AffixFamily#AURA}. No swarm
 * carries one.
 */
public enum AuraAffix implements Affix {
    COMMANDING("Commanding") {
        private final RankValues<Integer> stacks = RankValues.of(10, 15, 20, 25, 30);
        private final float reachCells = 2.5f;
        private final int intervalTicks = Math.round(TickRate.TICKS_PER_SECOND);
        // Outlasts the interval, so an ally in reach stays covered and loses it soon after the commander falls.
        private final int holdTicks = Math.round(2 * TickRate.TICKS_PER_SECOND);

        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return this.castOnAllies(definition, AbilityTerm.COMMAND, new PeriodicTrigger(this.intervalTicks), CastTime.instant(),
                    new ResolveTemplate(this.stacks.at(context.rank()), this.holdTicks), this.reachCells);
        }

        @Override
        public TermText describe() {
            return TermText.format("gives the allies near it {}, " + TermNumbers.percent(this.stacks.at(Rank.GRUNT) / 100f)
                    + " less damage taken at Grunt, up to " + TermNumbers.percent(this.stacks.at(Rank.CHAMPION) / 100f)
                    + " at Champion, while it lives", EffectKind.RESOLVE);
        }
    },
    SCREAMING("Screaming") {
        private final RankValues<Float> seconds = RankValues.of(1.5f, 2f, 2.5f, 3f, 4f);
        private final float reachCells = 2.5f;

        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return this.castOnAllies(definition, AbilityTerm.VENGEANCE, new OnDeathTrigger(), CastTime.instant(),
                    new SprintTemplate(this.ticks(context.rank())), this.reachCells);
        }

        @Override
        public TermText describe() {
            return TermText.format("as it dies, sends the allies near it into a {} for "
                    + TermNumbers.seconds(this.ticks(Rank.GRUNT) / TickRate.TICKS_PER_SECOND) + " at Grunt, up to "
                    + TermNumbers.seconds(this.ticks(Rank.CHAMPION) / TickRate.TICKS_PER_SECOND) + " at Champion",
                    EffectKind.SPRINTING);
        }

        private int ticks(Rank rank) {
            return Math.round(this.seconds.at(rank) * TickRate.TICKS_PER_SECOND);
        }
    },
    WARDING("Warding") {
        private final RankValues<Float> points = RankValues.of(22f, 41f, 137f, 352f, 720f);
        private final float reachCells = 3.125f;
        private final int intervalTicks = Math.round(5 * TickRate.TICKS_PER_SECOND);
        private final int holdTicks = Math.round(3 * TickRate.TICKS_PER_SECOND);

        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return this.castOnAllies(definition, AbilityTerm.SHIELD_WALL, new PeriodicTrigger(this.intervalTicks), CastTime.walking(10),
                    ShieldTemplate.physicalOnly(this.points.at(context.rank()), this.holdTicks), this.reachCells);
        }

        @Override
        public TermText describe() {
            return TermText.format("gives the allies near it a {} against physical hits from time to time, worth "
                    + TermNumbers.whole(this.points.at(Rank.GRUNT)) + " at Grunt, up to "
                    + TermNumbers.whole(this.points.at(Rank.CHAMPION)) + " at Champion",
                    EffectKind.SHIELD);
        }
    },
    HEALING("Healing") {
        // What the heal restores a tick; less than a Mender's own, which is the healer.
        private final RankValues<Float> perTick = RankValues.of(0.1f, 0.25f, 0.5f, 1f, 2f);
        private final float reachCells = 2.5f;
        private final int intervalTicks = Math.round(TickRate.TICKS_PER_SECOND);
        // Outlasts the interval, as Command's does.
        private final int holdTicks = Math.round(2 * TickRate.TICKS_PER_SECOND);

        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return this.castOnAllies(definition, AbilityTerm.MEND, new PeriodicTrigger(this.intervalTicks), CastTime.instant(),
                    new HealTemplate(this.perTick.at(context.rank()), this.holdTicks), this.reachCells);
        }

        @Override
        public TermText describe() {
            return TermText.format("gives the allies near it a {} while it lives, stronger with rank", EffectKind.HEAL);
        }
    },
    JAMMING("Jamming") {
        private final RankValues<DisruptionAura> jam = RankValues.of(new DisruptionAura(3.125f, 0.3f, 0.6f),
                new DisruptionAura(3.125f, 0.3f, 0.6f), new DisruptionAura(3.59375f, 0.35f, 0.7f),
                new DisruptionAura(3.90625f, 0.4f, 0.8f), new DisruptionAura(4.375f, 0.5f, 1f));

        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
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
    };

    private final String title;

    AuraAffix(String title) {
        this.title = title;
    }

    @Override
    public String title() {
        return this.title;
    }

    @Override
    public AffixFamily family() {
        return AffixFamily.AURA;
    }

    @Override
    public boolean refusedOnSwarm() {
        return true;
    }

    /**
     * {@code definition} casting {@code template} on every ally within {@code reachCells} cells when {@code trigger}
     * fires, as {@code cast} says.
     */
    EnemyDefinition castOnAllies(EnemyDefinition definition, AbilityTerm term, AbilityTrigger trigger, CastTime cast,
            EffectTemplate template, float reachCells) {
        return definition.withAdditionalAbilities(List.of(IdentifiedAbility.of(this,
                new Ability(term, trigger, new ApplyEffectAction(template, new RadiusTarget(reachCells)), cast))));
    }
}
