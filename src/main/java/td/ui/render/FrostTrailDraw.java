package td.ui.render;

/**
 * Frost on the ground from whoever breathes it to the tower it is meant for.
 *
 * @param reached how far along it is, 0 to 1
 */
public record FrostTrailDraw(float fromX, float fromY, float toX, float toY, float reached, float alpha) implements FrostDraw {

    /** One still on its way. */
    public static FrostTrailDraw creeping(float fromX, float fromY, float toX, float toY, float reached) {
        return new FrostTrailDraw(fromX, fromY, toX, toY, reached, 1f);
    }

    public FrostTrailDraw fadedTo(float shown) {
        return new FrostTrailDraw(this.fromX, this.fromY, this.toX, this.toY, this.reached, shown);
    }
}
