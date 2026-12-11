package td.enemy;

/** What just became of a caster's walk, for a trigger that answers it. True only on the tick it happens. */
public interface CasterCrossings {

    /** It came to the end of a piece of its course, and is off the board from the end of this tick on. */
    boolean justLeft();

    /** It came half way along a piece of its course, or is back on the board further along one than that. */
    boolean justCameHalfWay();

    /** It is back on the board from where it was away. */
    boolean justCameBack();

    /** It caught the shadow it chases. */
    boolean justCaughtItsShadow();
}
