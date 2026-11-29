package td.enemy;

import td.effect.EffectKind;
import td.stat.EnemyStat;
import td.term.TermText;

import java.util.List;
import java.util.Set;

/**
 * The affixes that make an enemy immune to a tower's mechanic, each named after the effect it keeps out:
 * {@link AffixFamily#PROOF}. Every one leaves the player an answer; a partial resistance is a stat affix's job.
 */
public enum ProofAffix implements Affix {
    FIREPROOF("Fireproof", EffectKind.BURN),
    FROSTPROOF("Frostproof", EffectKind.FREEZE) {
        @Override
        public boolean excludes(Affix other) {
            return other == UNSTOPPABLE;
        }
    },
    DAZEPROOF("Dazeproof", EffectKind.DAZED) {
        @Override
        public boolean excludes(Affix other) {
            return other == UNSTOPPABLE;
        }
    },
    POISONPROOF("Poisonproof", EffectKind.POISON, EffectKind.BLIGHT),
    BLEEDPROOF("Bleedproof", EffectKind.BLEEDING),
    HEXPROOF("Hexproof", EffectKind.DOOM, EffectKind.BLIGHT, EffectKind.BACKLASH),
    UNSTOPPABLE("Unstoppable", EffectKind.CHILL, EffectKind.TARRED, EffectKind.DRAGGED, EffectKind.ANCHORED) {
        @Override
        public boolean excludes(Affix other) {
            return other == FROSTPROOF || other == DAZEPROOF;
        }
    },
    UNBREAKABLE("Unbreakable", EffectKind.SUNDERED, EffectKind.CRACKED, EffectKind.UNRAVELED, EffectKind.SINGED) {
        // A fixed defence would stand untouched beside an immunity to what strips it.
        private final Set<EnemyStat> defences = Set.of(EnemyStat.ARMOR, EnemyStat.MAGIC_RESIST, EnemyStat.PLATING,
                EnemyStat.INSULATION);

        @Override
        public boolean excludes(Affix other) {
            return other.changedStats().stream().anyMatch(this.defences::contains);
        }
    };

    private final String title;
    private final List<EffectKind> keepsOut;

    ProofAffix(String title, EffectKind... keepsOut) {
        this.title = title;
        this.keepsOut = List.of(keepsOut);
    }

    @Override
    public String title() {
        return this.title;
    }

    @Override
    public AffixFamily family() {
        return AffixFamily.PROOF;
    }

    @Override
    public EnemyDefinition applyTo(EnemyDefinition definition, AffixContext context) {
        return definition.withAdditionalTraits(this.keepsOut.stream()
                .map(kind -> IdentifiedTrait.of(this, new ImmunityTrait(kind))).toList());
    }

    @Override
    public TermText describe() {
        List<TermText> kinds = this.keepsOut.stream().map(TermText::of).toList();
        return TermText.join("", List.of(TermText.of("immune to "), kinds.size() == 1 ? kinds.getFirst()
                : TermText.join("", List.of(TermText.join(", ", kinds.subList(0, kinds.size() - 1)), TermText.of(" and "),
                        kinds.getLast()))));
    }
}
