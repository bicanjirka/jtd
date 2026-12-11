package td.ui.render;

/**
 * A thread of sand curling round an enemy that turned about as its lane turned over: from the way it went round to the
 * way it goes now.
 *
 * @param y       its foot
 * @param heading the way it goes now, in radians
 * @param radius  how wide the curl swings, in board pixels
 * @param share   how far round it has come, 0 to 1
 */
public record TurnAboutDraw(float x, float y, float heading, float radius, float share, float alpha) implements KeeperBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
