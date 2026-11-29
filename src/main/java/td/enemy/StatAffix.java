package td.enemy;

import td.damage.DamageType;
import td.stat.EnemyStat;
import td.term.TermNumbers;
import td.term.TermText;

import java.util.List;

/** The affixes that make an enemy tougher in one stat: {@link AffixFamily#STAT}. */
public enum StatAffix implements Affix {
    ARMORED("Armored") {
        private final AdaptiveResist armor = AdaptiveResist.against(DamageType.PHYSICAL, 25f, 400f);

        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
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
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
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
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withAdditionalTraits(List.of(IdentifiedTrait.of(this,
                    new RegenerationTrait(context.memberHealthPoints(definition) * this.share))));
        }

        @Override
        public boolean excludes(Affix other) {
            return other == TrickAffix.WITHERED;
        }

        @Override
        public TermText describe() {
            return TermText.of("restores " + TermNumbers.percent(this.share) + " of its health every second");
        }
    },
    PLATED("Plated") {
        private final AdaptiveResist plating = AdaptiveResist.perHitAgainst(DamageType.PHYSICAL, 5f, 30f);

        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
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
    };

    private final String title;

    StatAffix(String title) {
        this.title = title;
    }

    @Override
    public String title() {
        return this.title;
    }

    @Override
    public AffixFamily family() {
        return AffixFamily.STAT;
    }
}
