package td.ui.board;

import td.enemy.EnemyMob;
import td.path.ArcLengthPath;
import td.ui.enemy.RemainsFrameBuilder;
import td.ui.enemy.TakenBoss;
import td.ui.place.PlaceFrameBuilder;
import td.ui.render.GroundPlanDraw;
import td.ui.render.PathMarkerDraw;
import td.ui.render.PlacedDraw;
import td.util.ThreadConfined;
import td.wave.WaveClock;
import td.world.LoadedLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

/**
 * Describes the lanes of a frame: their markers as far as they are lit, the signals that run along them, the ends an
 * Alarm lights and what bosses left by them, and what the ground bears of them: their walls, the level's sign and the place it lies in. It sketches a level's lanes once, the first frame it meets that level, and again only for a new one.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class LaneFrameBuilder {

    /** No lane's end is lit while no Alarm sounds. */
    static final IntPredicate NO_LANE = _ -> false;

    private LaneSketch sketch = LaneSketch.of(LoadedLevel.none());

    /** What a frame shows of the lanes, and whether they run {@code turned} over. */
    record Lanes(List<PathMarkerDraw> markers, List<PlacedDraw> placed, GroundPlanDraw plan, boolean turned) {
    }

    /**
     * The lanes of {@code level} at {@code gameTime}, with {@code enemies} on them and {@code sent} rounds sent by {@code waves}, the
     * end of each lane {@code alarmed} lets through lit.
     */
    Lanes build(LoadedLevel level, EnemyMob[] enemies, WaveClock waves, int sent, IntPredicate alarmed, int gameTime,
            double interpolationAlpha, double animationSeconds) {
        LaneSketch sketch = this.sketchOf(level);
        int scale = level.board().scale();
        SignalLaneFrameBuilder signals = new SignalLaneFrameBuilder(sketch, enemies, gameTime, interpolationAlpha);
        return new Lanes(signals.lit(PathMarkerFrameBuilder.build(sketch, scale, animationSeconds,
                        PathMarkerFrameBuilder.ranBack(enemies, gameTime, interpolationAlpha))),
                placed(signals.signals(), RemainsFrameBuilder.build(sketch.remains(), enemies),
                        LaneEndFrameBuilder.build(sketch, alarmed, scale, animationSeconds)),
                new GroundPlanDraw(sketch.walls(), sketch.signs(sent),
                        WallFrameBuilder.build(sketch, enemies, gameTime, interpolationAlpha, animationSeconds),
                        PlaceFrameBuilder.build(sketch.stages(), waves, sent, TakenBoss.seconds(enemies), gameTime, interpolationAlpha, animationSeconds)),
                sketch.turned());
    }

    /** Where each lane of {@code level} runs, of those long enough to have a course: the same list in every frame of it. */
    List<ArcLengthPath> lines(LoadedLevel level) {
        return this.sketchOf(level).lines();
    }

    private LaneSketch sketchOf(LoadedLevel level) {
        if (!this.sketch.isOf(level)) {
            this.sketch = LaneSketch.of(level);
        }
        return this.sketch;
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
