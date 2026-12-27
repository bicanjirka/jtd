package td.ui.enemy;

import td.path.Vec2;
import td.ui.paint.BoardProjection;
import td.ui.render.EnemyBodyDraw;

/**
 * Which of the Haunting's bodies is drawn: the phase whose cloth it wears, and whether all of it, its robe alone or its hood
 * alone, the two that come down once nobody holds them up. Where its hood sits and its lamp burns, in body radii,
 * is told here too, for what is drawn in their place.
 */
final class HauntingPoses {

    /** What of it is drawn. */
    enum Part {
        WHOLE, ROBE, HOOD
    }

    static final double TALL = 1.3;
    /** How far it floats off the ground. */
    static final double HOVER = 0.22;
    /** Which way its hood looks once nobody is in it. */
    static final double TO_THE_EYE = 2.1;
    private static final double TORN_GROWN = 1.14;
    private static final int CLOSED = 0;
    private static final int TORN = 3;
    /** How many phases the numbers have room for. */
    private static final int PHASES = 8;
    private static final PoseNumber NUMBER = new PoseNumber(Part.values().length, PHASES);

    private HauntingPoses() {
    }

    /** The number of {@code part} of the body numbered {@code whole}. */
    static int partOf(int whole, Part part) {
        return NUMBER.of(part.ordinal(), phase(whole));
    }

    static Part part(int number) {
        return Part.values()[NUMBER.digit(number, 0)];
    }

    /** Whether it comes with its hood shut and no lamp in it. */
    static boolean isClosed(int number) {
        return phase(number) == CLOSED;
    }

    /** Whether it is in strips, its lamp a free flame. */
    static boolean isTorn(int number) {
        return phase(number) == TORN;
    }

    static double grown(int number) {
        return isTorn(number) ? TORN_GROWN : 1;
    }

    /** How high its hood's foot is, before it is made {@link #TALL}. */
    static double hoodUp(int number) {
        return isClosed(number) ? 2.3 : 2.75;
    }

    static double hoodSize(int number) {
        return isClosed(number) ? 0.84 : 0.98;
    }

    /** How high over the ground its hood's foot is as it is drawn. */
    static double hoodHeight(int number) {
        return TALL * hoodUp(number) * grown(number) + HOVER;
    }

    /** How high over its hood's foot its lamp burns, and how far ahead of its middle. */
    static double lampHeight(int number) {
        return 0.62 * TALL * hoodSize(number) * grown(number);
    }

    static double lampAhead(int number) {
        return isTorn(number) ? 0.14 : 0.6;
    }

    /** Where in {@code body}, sunk to {@code tall} of its height, its lamp burns as its hood looks {@code looks}. */
    static Vec2 lamp(EnemyBodyDraw body, double tall, double looks) {
        double ahead = lampAhead(body.body()) * body.scale();
        double high = BoardProjection.LIFT * (hoodHeight(body.body()) * tall + lampHeight(body.body())) * body.scale();
        return new Vec2(body.x() + Math.cos(looks) * ahead, body.y() + Math.sin(looks) * ahead - high);
    }

    /** How high the peak of its hood stands, whichever way it faces. */
    static double peak(int number) {
        return hoodHeight(number) + 2.1 * TALL * hoodSize(number) * grown(number);
    }

    private static int phase(int number) {
        return NUMBER.digit(number, 1);
    }
}
