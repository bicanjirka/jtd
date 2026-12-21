package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * What a frame shows of the spell in the player's hand, in board pixels: what it would reach on the ground, and over it
 * what it would take and which tower would cast it. Red where a cast would not land.
 */
public sealed interface AimDraw extends BoardDraw permits AimGroundDraw, AimSignDraw {

    /** Whether a cast there would land. */
    boolean valid();

    /** A circle about {@code x}, {@code y}. */
    record Circle(float x, float y, float radius) {
    }

    /** A straight band from one end to the other, {@code width} across. */
    record Band(float fromX, float fromY, float toX, float toY, float width) {
    }

    /** A stretch of a lane along {@code points}, {@code width} across. */
    record Trail(List<Vec2> points, float width) {

        public Trail {
            points = List.copyOf(points);
        }
    }

    /** A square whose top left is {@code x}, {@code y}. */
    record Square(float x, float y, float side) {
    }

    /** Words at {@code x}, {@code y}, centred on it. */
    record Label(String text, float x, float y) {
    }
}
