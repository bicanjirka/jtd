package td.ui.render;

import java.util.List;
import java.util.Optional;

/**
 * Every stream of the frame, painted in one pass so fires that meet burn as one flame; {@code cellPixels} is a cell's
 * size on the board, {@code seconds} the tick clock its tongues waver on. Under every tower; or, as a {@code neck}, one
 * stream's flame where it leaves its nozzle, over its own tower, so a flame aimed down the board is not hidden behind it.
 */
public record FlameDraw(List<Stream> streams, float cellPixels, float seconds, Optional<Neck> neck)
        implements TowerEffectDraw {

    public FlameDraw {
        streams = List.copyOf(streams);
    }

    /** Every stream of the frame, under every tower. */
    public static FlameDraw of(List<Stream> streams, float cellPixels, float seconds) {
        return new FlameDraw(streams, cellPixels, seconds, Optional.empty());
    }

    /** {@code stream}'s flame inside {@code neck} only. */
    public static FlameDraw neck(Stream stream, float cellPixels, float seconds, Neck neck) {
        return new FlameDraw(List.of(stream), cellPixels, seconds, Optional.of(neck));
    }

    /** The round over a tower's footing, centred on ({@code x}, {@code y}), where its stream's flame is painted over it. */
    public record Neck(float x, float y, float radius) {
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
     * @param liftX  how far the drawn nozzle stands across the board from where its cone starts on the ground
     * @param liftY  how far it stands down the board from there: the flame leaves the nozzle and comes down to the cone
     */
    public record Stream(float x, float y, float headingRadians, float inner, float reach, float halfWidthRadians,
                         float middleHalfWidthRadians, int middleHeat, float coreHalfWidthRadians, Fire fire,
                         float lit, float spent, float pulses, float liftX, float liftY) {
    }

    /** What a stream burns: the Scorcher's own flame, Dragon's Breath, Soulfire, or a cold breath. */
    public enum Fire {
        FLAME,
        DRAGON,
        SOUL,
        COLD
    }
}
