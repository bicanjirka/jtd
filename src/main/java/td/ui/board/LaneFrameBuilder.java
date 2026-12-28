package td.ui.board;

import td.enemy.EnemyMob;
import td.ui.enemy.BossGround;
import td.ui.enemy.RemainsFrameBuilder;
import td.ui.enemy.TakenBoss;
import td.ui.enemy.WaitingBoss;
import td.ui.place.PlaceFrameBuilder;
import td.ui.place.PlaceStages;
import td.ui.place.TurnTimes;
import td.ui.place.WindClock;
import td.ui.render.GroundPlanDraw;
import td.ui.render.PathMarkerDraw;
import td.ui.render.PlaceDraw;
import td.ui.render.PlacedDraw;
import td.ui.render.Scenery;
import td.util.ThreadConfined;
import td.wave.WaveClock;
import td.world.LoadedLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.IntPredicate;

/**
 * Describes the lanes of a frame: their markers as far as they are lit, the signals that run along them, the ends an
 * Alarm lights and what bosses left by them, what the ground bears of them (their walls, the level's sign and the place it lies in) and what stands on that place. It sketches a level's lanes once, the first frame it meets that level, and again only for a new one.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class LaneFrameBuilder {

    /** No lane's end is lit while no Alarm sounds. */
    static final IntPredicate NO_LANE = _ -> false;

    private final WindClock wind = new WindClock();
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
        OptionalDouble taken = TakenBoss.seconds(enemies);
        Optional<PlaceDraw> place = this.blownOn(withBossLeft(PlaceFrameBuilder.build(sketch.stages(), waves, sent, taken, gameTime,
                interpolationAlpha, animationSeconds), enemies, waves, gameTime, interpolationAlpha));
        List<PathMarkerDraw> markers;
        if (place.isPresent() && TurnTimes.turnsRoads(place.get())) {
            markers = PathMarkerFrameBuilder.turning(sketch, scale, animationSeconds, place.get());
        } else if (place.isPresent() && TurnTimes.endsRoads(place.get())) {
            markers = PathMarkerFrameBuilder.ending(sketch, scale, animationSeconds, TurnTimes.arrowsLeft(place.get()));
        } else {
            // With a round out every lane may be walked, however far its ground has spread.
            int laid = waves.out() || place.isEmpty() ? sketch.laneCount() : sketch.stages().laidBefore(PlaceFrameBuilder.past(waves, sent, taken));
            markers = PathMarkerFrameBuilder.build(sketch, scale, animationSeconds, PathMarkerFrameBuilder.ranBack(enemies, gameTime, interpolationAlpha), laid);
        }
        return new Lanes(signals.lit(markers),
                placed(signals.signals(), RemainsFrameBuilder.build(sketch.remains(), enemies),
                        LaneEndFrameBuilder.build(sketch, alarmed, scale, animationSeconds)),
                new GroundPlanDraw(sketch.walls(), sketch.signs(sent),
                        WallFrameBuilder.build(sketch, enemies, gameTime, interpolationAlpha, animationSeconds), place),
                sketch.turned());
    }

    private Optional<PlaceDraw> blownOn(Optional<PlaceDraw> place) {
        return place.isPresent() ? Optional.of(this.wind.blowOn(place.get())) : place;
    }

    /** {@code place} with how far its boss has left it, which only the last round, once it is out, has to tell. */
    private static Optional<PlaceDraw> withBossLeft(Optional<PlaceDraw> place, EnemyMob[] enemies, WaveClock waves, int gameTime,
            double interpolationAlpha) {
        if (!waves.out() || place.isEmpty() || !place.get().stage().isBeforeLast()) {
            return place;
        }
        return Optional.of(place.get().withLeft(WaitingBoss.steppedOut(enemies, interpolationAlpha),
                WaitingBoss.faded(enemies, gameTime, interpolationAlpha)));
    }

    /**
     * What stands on the place {@code level} lies in, at the stage a frame shows with {@code enemies} on the board and
     * {@code sent} rounds sent by {@code waves}. Asked before the enemies are visited: one under what stands takes its row
     * from it.
     */
    Scenery standing(LoadedLevel level, EnemyMob[] enemies, WaveClock waves, int sent) {
        PlaceStages stages = this.sketchOf(level).stages();
        return stages.standsNothing() ? Scenery.none() : stages.standing(PlaceFrameBuilder.past(waves, sent, TakenBoss.seconds(enemies)));
    }

    /** The ground of {@code level} as what a boss leaves on it is told by it, in the frame that shows {@code lanes}. */
    BossGround bossGround(LoadedLevel level, Lanes lanes) {
        Optional<PlaceDraw> place = lanes.plan().place();
        return new BossGround(this.sketchOf(level).lines(), place.isPresent() ? (float) TurnTimes.quieted(place.get()) : 0f);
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
