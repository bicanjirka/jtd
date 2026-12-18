package td.enemy;

import td.util.ThreadConfined;

import java.util.function.IntSupplier;

/**
 * The questions towers ask of where the enemies stand, each answered from one read of the roster a tick however many
 * towers ask: who stands at a lane's end, and who winds up a cast a shot could break.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class EnemyWatches {

    private final ExitWatch exits;
    private final CastWatch casts;

    /** Watches over {@code roster}'s mobs, on a board of {@code cellPixels} to a cell as that is now. */
    public EnemyWatches(EnemyRoster roster, IntSupplier cellPixels) {
        this.exits = new ExitWatch(roster, cellPixels);
        this.casts = new CastWatch(roster);
    }

    /** Who stands at the end of a lane, which everything that listens there asks. */
    public ExitWatch exits() {
        return this.exits;
    }

    /** The casts a shot could still break, which every tower that breaks casts asks. */
    public CastWatch casts() {
        return this.casts;
    }
}
