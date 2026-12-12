package td.ui.render;

import td.path.ArcLengthPath;

/**
 * A mark a level's sign lays in its ground, in board pixels, painted into the ground's kept picture: under the dark a
 * boss brings and the level's air, as the ground's own.
 */
public sealed interface GroundSignDraw {

    /** A hairline crack along {@code course}, which zigzags through a point every {@link #STEP_CELLS} of a cell. */
    record Seam(ArcLengthPath course, float cell) implements GroundSignDraw {

        /** How far apart the points of a seam are, in cells: the Monolith's torn seam goes through the same ones. */
        public static final float STEP_CELLS = 0.25f;
    }

    /** A pale star burnt into the ground round ({@code x}, {@code y}), its rays {@code reach} long at most. */
    record Star(float x, float y, float reach, int seed) implements GroundSignDraw {
    }

    /** A scorched plate set in the ground at ({@code x}, {@code y}), soot fanned from it both ways along {@code facing} radians, {@code reach} long. */
    record Soot(float x, float y, float reach, float facing, int seed) implements GroundSignDraw {
    }

    /** A few husks of old eggs round ({@code x}, {@code y}), each {@code reach} across. */
    record Husks(float x, float y, float reach, int seed) implements GroundSignDraw {
    }

    /**
     * A thread of sand falling onto ({@code x}, {@code y}) and the heap under it, {@code heap} of its full size, 0 to 1,
     * {@code reach} wide at its fullest.
     */
    record Sand(float x, float y, float reach, float heap) implements GroundSignDraw {
    }

    /** A small inlay, a ring of hour marks, round ({@code x}, {@code y}), {@code reach} across, where the level's boss may come to stand. */
    record StandMark(float x, float y, float reach) implements GroundSignDraw {
    }
}
