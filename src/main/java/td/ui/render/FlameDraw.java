package td.ui.render;

import java.util.List;

/**
 * Every stream of the frame, painted in one pass so cones that cross merge into one flame; {@code cellPixels} is a cell's size on the board, {@code seconds} the tick clock its tongues waver on.
 */
public record FlameDraw(List<Stream> streams, float cellPixels, float seconds)
        implements TowerEffectDraw {

    /** Heat added inside the Core, on top of the fuel the Core already adds. */
    public static final double CORE_HEAT = 0.25;

    public FlameDraw {
        streams = List.copyOf(streams);
    }

    /**
     * One stream along {@code headingRadians} from its tower's centre at ({@code x}, {@code y}), shown from its nozzle,
     * {@code inner} out, to {@code reach}, {@code halfWidthRadians} wide either side; {@code heat} 0..1 from its fuel.
     * {@code middleHalfWidthRadians} and {@code coreHalfWidthRadians} are the half-widths of the bands its nodes give
     * it (0 for none) and {@code coreHeat} how hot its core burns; {@code fire} is what it burns, and {@code flicker}
     * picks its tips.
     */
    public record Stream(float x, float y, float headingRadians, float inner, float reach, float halfWidthRadians,
                         float heat, float middleHalfWidthRadians, float coreHalfWidthRadians, float coreHeat,
                         Fire fire, int flicker) {
    }

    /** What a stream burns: the Scorcher's own flame, Dragon's Breath, Soulfire, or a cold breath. */
    public enum Fire {
        FLAME,
        DRAGON,
        SOUL,
        COLD
    }
}
