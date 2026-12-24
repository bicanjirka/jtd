package td.tower.obelisk;

import td.effect.EffectKind;
import td.enemy.Rank;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Ability;
import td.tower.ability.AbilityCharge;
import td.tower.ability.AbilityUnits;
import td.util.TickRate;

import java.util.Optional;

/**
 * Menhir: the player drops a stone like the Obelisk's own onto a path cell; no enemy walks into it, and the crowd behind
 * it gains Toll until it wears out or its time is over, when everyone near it takes a burst of Toll. Charged by the
 * Toll the enemies in the Obelisk's field gain.
 */
public final class MenhirMechanic implements ObeliskMechanic {

    static final int COST = 5;
    /** How much Toll the enemies in its field gain for one unit of the bar. */
    public static final int TOLLS_PER_UNIT = 10;
    static final float SECONDS = 8f;
    static final int TICKS = Math.round(SECONDS * TickRate.TICKS_PER_SECOND);
    static final float FALL_SECONDS = 0.5f;
    /** From the cast to its landing: until then it stops nobody. */
    public static final int FALL_TICKS = Math.round(FALL_SECONDS * TickRate.TICKS_PER_SECOND);
    /** How much wear it takes to break. */
    static final float STRENGTH = 100f;
    static final int DAZE_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    /** How long its crowd waits behind it, and how far round it its burst reaches, in cells. */
    public static final float SPREAD_CELLS = 2f;
    public static final int BURST_STACKS = 5;

    private static final float CHAMPION_WEAR = 16f;

    // Asked for every tick: one kept, so asking builds nothing.
    private final Optional<AbilityCharge> charge = Optional.of(new AbilityCharge(
            Ability.of(TowerTerm.MENHIR, TowerTerm.TITHE, COST).castByPlayer()));

    /** How much one enemy of {@code rank} waiting at it wears it a second: a Boss breaks it soon, the rest barely. */
    static float wearOf(Rank rank) {
        return switch (rank) {
            case BOSS -> STRENGTH;
            case CHAMPION -> CHAMPION_WEAR;
            case GRUNT, SOLDIER, VETERAN, ELITE -> 1f;
        };
    }

    /** {@link #TOLLS_PER_UNIT}'s share of a unit for each Toll gained. */
    static AbilityUnits unitsFor(int tolls) {
        return new AbilityUnits(AbilityUnits.whole(1).parts() * tolls / TOLLS_PER_UNIT);
    }

    @Override
    public Optional<AbilityCharge> ability() {
        return this.charge;
    }

    @Override
    public TermText describe() {
        return TermText.of("costs " + COST + " ").plus(TowerTerm.TITHE)
                .plus(": a stone dropped on a path cell for " + TermNumbers.seconds(SECONDS)
                        + ", down in " + TermNumbers.seconds(FALL_SECONDS) + "; no enemy walks into it, and the crowd behind it gains ").plus(EffectKind.TOLL)
                .plus(" as in the field; as it ends everyone within " + TermNumbers.cells(SPREAD_CELLS) + " gains "
                        + BURST_STACKS + " more; a Boss soon breaks it");
    }
}
