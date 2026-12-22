package td.ui.board;

import td.enemy.EnemyMob;
import td.ui.enemy.RemainsFrameBuilder;
import td.ui.render.GroundPlanDraw;
import td.ui.render.PathMarkerDraw;
import td.ui.render.PlacedDraw;
import td.util.ThreadConfined;
import td.world.LoadedLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

/**
 * Describes the lanes of a frame: their markers as far as they are lit, the signals that run along them, the ends an
 * Alarm lights and what bosses left by them, and what the ground bears of them: their walls and the level's sign. It sketches a level's lanes once, the first frame it meets that level, and again only for a new one.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class LaneFrameBuilder {

    private LaneSketch sketch = LaneSketch.of(LoadedLevel.none());

    /** What a frame shows of the lanes, and whether they run {@code turned} over. */
    record Lanes(List<PathMarkerDraw> markers, List<PlacedDraw> placed, GroundPlanDraw plan, boolean turned) {
    }

    /**
     * The lanes of {@code level} at {@code gameTime}, with {@code enemies} on them and {@code sent} rounds sent, the
     * end of each lane {@code alarmed} lets through lit.
     */
    Lanes build(LoadedLevel level, EnemyMob[] enemies, int sent, IntPredicate alarmed, int gameTime,
            double interpolationAlpha, double animationSeconds) {
        if (!this.sketch.isOf(level)) {
            this.sketch = LaneSketch.of(level);
        }
        int scale = level.board().scale();
        SignalLaneFrameBuilder signals = new SignalLaneFrameBuilder(this.sketch, enemies, gameTime, interpolationAlpha);
        return new Lanes(signals.lit(PathMarkerFrameBuilder.build(this.sketch, scale, animationSeconds,
                        PathMarkerFrameBuilder.ranBack(enemies, gameTime, interpolationAlpha))),
                placed(signals.signals(), RemainsFrameBuilder.build(this.sketch.remains(), enemies, sent),
                        LaneEndFrameBuilder.build(this.sketch, alarmed, scale, animationSeconds)),
                new GroundPlanDraw(this.sketch.walls(), this.sketch.signs(sent),
                        WallFrameBuilder.build(this.sketch, enemies, gameTime, interpolationAlpha, animationSeconds)),
                this.sketch.turned());
    }

    private static List<PlacedDraw> placed(List<PlacedDraw> signals, List<PlacedDraw> remains, List<PlacedDraw> ends) {
        if (remains.isEmpty() && ends.isEmpty()) {
            return signals;
        }
        List<PlacedDraw> placed = new ArrayList<>(signals);
        placed.addAll(remains);
        placed.addAll(ends);
        return placed;
    }
}
