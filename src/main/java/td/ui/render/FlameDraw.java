package td.ui.render;

import java.util.List;

/**
 * Every stream of the frame, painted in one pass so fires that meet burn as one flame; {@code cellPixels} is a cell's
 * size on the board, {@code seconds} the tick clock its tongues waver on.
 */
public record FlameDraw(List<Stream> streams, float cellPixels, float seconds)
        implements TowerEffectDraw {

    public FlameDraw {
        streams = List.copyOf(streams);
    }

    /**
     * One stream along {@code headingRadians} from its tower's centre at ({@code x}, {@code y}), shown from its nozzle,
     * {@code inner} out, to {@code reach}, {@code halfWidthRadians} wide either side. {@code middleHalfWidthRadians} and
     * {@code coreHalfWidthRadians} are the half-widths of the bands its nodes give it (0 for none), {@code middleHeat}
     * how many nodes heat its middle; {@code fire} is what it burns.
     *
     * @param lit   how far it has shot out of its nozzle since it lit, 0 to 1
     * @param spent how far its tail has left the nozzle since it ended, 0 while it streams to 1 gone
     * @param pulses how many pulses a cold stream has breathed, the part of the one under way counted
     */
    public record Stream(float x, float y, float headingRadians, float inner, float reach, float halfWidthRadians,
                         float middleHalfWidthRadians, int middleHeat, float coreHalfWidthRadians, Fire fire,
                         float lit, float spent, float pulses) {
    }

    /** What a stream burns: the Scorcher's own flame, Dragon's Breath, Soulfire, or a cold breath. */
    public enum Fire {
        FLAME,
        DRAGON,
        SOUL,
        COLD
    }
}
