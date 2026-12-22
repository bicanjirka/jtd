package td.ui.render;

/**
 * Honey lying where a feeder's cord to the Warden's seal begins and where all of them end: a puddle round the feet of each
 * feeder, and one pool on the amber.
 *
 * @param reach how far round ({@code x, y}) it lies whole
 * @param share how much of it there is: spreading as a feeder is tied, drawn in as its cord is cut
 * @param fed   whether it is the pool on her shell
 */
public record WardenHoneyDraw(float x, float y, float reach, float share, boolean fed, float alpha) implements WardenBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return this.fed ? DrawHeight.SIGNAL : DrawHeight.GROUND;
    }
}
