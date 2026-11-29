package td.enemy;

import td.effect.EffectKind;
import td.term.TermText;

import java.util.List;

/** The affixes that make an enemy immune to a tower's mechanic: {@link AffixFamily#PROOF}. */
public enum ProofAffix implements Affix {
    COLDBLOODED("Coldblooded") {
        private final ShortenedEffectTrait freeze = new ShortenedEffectTrait(EffectKind.FREEZE, 0.5f);

        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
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
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
            return definition.withAdditionalTraits(List.of(IdentifiedTrait.of(this, this.daze)));
        }

        @Override
        public TermText describe() {
            return this.daze.entry().text();
        }
    },
    FIREPROOF("Fireproof") {
        @Override
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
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
        public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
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
    };

    private final String title;

    ProofAffix(String title) {
        this.title = title;
    }

    @Override
    public String title() {
        return this.title;
    }

    @Override
    public AffixFamily family() {
        return AffixFamily.PROOF;
    }
}
