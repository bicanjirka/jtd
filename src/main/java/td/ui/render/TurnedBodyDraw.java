package td.ui.render;

/**
 * A body moved through time by the Keeper, or a copy of it where it was: its outline in one flat tone of sand.
 *
 * @param strength how strong the tone is, 0 to 1
 */
public record TurnedBodyDraw(EnemyBodyDraw body, float strength, Sand sand) implements KeeperBossDraw {

    /** What the sand is to the body, each in its own tone. */
    public enum Sand {
        /** A copy of it where it was, in the shade of the bodies it passes under. */
        COPY,
        /** Sand over it where time put it back. */
        CAST,
        /** The gold of its run forward through time. */
        FORWARD
    }

    @Override
    public DrawHeight drawHeight() {
        return this.sand == Sand.COPY ? DrawHeight.GROUND : DrawHeight.LOW_AIR;
    }
}
