package td.tower.scorcher;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerStat;
import td.tower.TowerTerm;

import java.util.Set;

/**
 * What a captive's fire does once it is over, which its second follow-up brings: a pool that passes on as its carrier
 * dies, ground that burns on along a breath's line as the breath ends, ice that bursts as it thaws; or nothing.
 *
 * @param passReachCells    how far from a dead carrier its pool passes on, whole, to the nearest enemy, in cells; 0
 *                          for none
 * @param line              the ground a breath leaves along its line as it ends
 * @param shatterReachCells how far the ice the tower made bursts as it ends, in cells; 0 for none
 */
public record Aftermath(float passReachCells, BurningLine line, float shatterReachCells) {

    private static final float POSSESS_REACH_CELLS = 2f;
    private static final float SHATTER_REACH_CELLS = 1f;

    private static final Aftermath NONE = new Aftermath(0f, BurningLine.none(), 0f);

    /** Nothing goes on once the fire is over. */
    public static Aftermath none() {
        return NONE;
    }

    /** Possession: a dead carrier's pool passes on. */
    public static Aftermath possession() {
        return new Aftermath(POSSESS_REACH_CELLS, BurningLine.none(), 0f);
    }

    /** Scorched Earth: a breath's line burns on. */
    public static Aftermath scorchedEarth() {
        return new Aftermath(0f, BurningLine.scorchedEarth(), 0f);
    }

    /** Shatter: the ice it made bursts as it ends. */
    public static Aftermath shatter() {
        return new Aftermath(0f, BurningLine.none(), SHATTER_REACH_CELLS);
    }

    /** Whether a dead carrier's pool passes on. */
    public boolean passesOn() {
        return this.passReachCells > 0f;
    }

    /** Whether the ice it made bursts as it ends. */
    public boolean shatters() {
        return this.shatterReachCells > 0f;
    }

    /** What it puts on an enemy, the pool it passes on being {@code pool}. */
    Set<Term> applies(Term pool) {
        if (this.passesOn()) {
            return Set.of(pool);
        }
        if (this.line.burns()) {
            return Set.of(EffectKind.BURN);
        }
        return this.shatters() ? Set.of(TowerTerm.SHATTER) : Set.of();
    }

    /** What the node that brings it says, the pool it passes on being {@code pool}. */
    TermText describe(Term pool) {
        TermText text = TermText.empty();
        if (this.passesOn()) {
            text = text.plus("when an enemy carrying its ").plus(pool).plus(" dies, the fuel it still holds passes on, "
                    + "whole, to the nearest enemy within " + TermNumbers.cells(this.passReachCells) + " that can carry it, "
                    + "and from that enemy on again as it dies; nothing is added on the way, so it only dwindles");
        }
        if (this.line.burns()) {
            text = text.plus("when a breath ends, the line it lay on stays alight, and a loose dragon's flight lays "
                    + "the same along its way: " + this.line.describe()).plus(EffectKind.BURN)
                    .plus("; no patch is laid over its own ground still alight");
        }
        if (this.shatters()) {
            text = text.plus("when a ").plus(EffectKind.FREEZE).plus(" its frost made ends, the ice bursts in a ")
                    .plus(TowerTerm.SHATTER).plus(": every other enemy within " + TermNumbers.cells(this.shatterReachCells)
                            + " takes its ").plus(TowerStat.SHATTER_DAMAGE).plus(" as magic damage");
        }
        return text;
    }
}
