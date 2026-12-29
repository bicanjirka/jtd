package td.enemy;

import td.effect.EffectKind;
import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

import java.util.OptionalInt;
import java.util.Set;

/**
 * Armor and magic resist for every other enemy within its {@code reach}, up to {@code mostAllies} of them if it holds
 * a most, but none while it is wet: a pack is hard to wear down, and one picked off alone is not; a whole hive is worn down only as the wave thins.
 */
public record HivemindTrait(float resistPerAlly, Reach reach, OptionalInt mostAllies) implements Trait {

    /** Whom it counts. */
    public enum Reach {
        /** The enemies standing near it. */
        NEAR,
        /** Every enemy on the board, wherever it stands. */
        BOARD
    }

    /** For every other enemy near it, up to {@code mostAllies} of them. */
    public static HivemindTrait near(float resistPerAlly, int mostAllies) {
        return new HivemindTrait(resistPerAlly, Reach.NEAR, OptionalInt.of(mostAllies));
    }

    /** For every other enemy on the board, up to {@code mostAllies} of them. */
    public static HivemindTrait onTheBoard(float resistPerAlly, int mostAllies) {
        return new HivemindTrait(resistPerAlly, Reach.BOARD, OptionalInt.of(mostAllies));
    }

    /** For every other enemy on the board, however many. */
    public static HivemindTrait wholeHive(float resistPerAlly) {
        return new HivemindTrait(resistPerAlly, Reach.BOARD, OptionalInt.empty());
    }

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        int allies = this.allies(context);
        if (allies == 0) {
            return StatModifiers.none();
        }
        StatModifier bonus = StatModifier.flat(this.resistPerAlly * allies);
        return StatModifiers.of(EnemyStat.ARMOR, bonus).and(EnemyStat.MAGIC_RESIST, bonus);
    }

    /** How much of its most it lends the mob of {@code stats} now, 0 to 1; with no most, all of it once any ally counts. */
    public float shareOf(MobStats stats) {
        int allies = this.allies(stats.traitContext());
        return this.mostAllies.isEmpty() ? Math.min(1, allies) : (float) allies / this.mostAllies.getAsInt();
    }

    /** The allies it counts in {@code context}. */
    private int allies(TraitContext context) {
        if (!this.worksIn(context)) {
            return 0;
        }
        int counted = this.reach == Reach.NEAR ? context.alliesNearby() : context.alliesOnBoard();
        return Math.min(counted, this.mostAllies.orElse(counted));
    }

    @Override
    public boolean worksIn(TraitContext context) {
        return !context.effects().contains(EffectKind.WET);
    }

    @Override
    public Set<TraitInput> reads() {
        return Set.of(TraitInput.ALLIES, TraitInput.EFFECTS);
    }

    @Override
    public TraitEntry entry() {
        String whom = this.reach == Reach.NEAR ? "within " + TermNumbers.cells(TraitContext.ALLY_REACH_CELLS) : "on the board";
        String most = this.mostAllies.stream().mapToObj(allies -> ", up to " + allies + " of them").findFirst().orElse(", however many");
        return TraitEntry.of(TraitTerm.HIVEMIND, TermText.of("+" + TermNumbers.number(this.resistPerAlly)
                + " armor and magic resist for every other enemy " + whom + most + "; none while ").plus(EffectKind.WET));
    }
}
