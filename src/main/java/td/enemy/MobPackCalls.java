package td.enemy;

import td.board.BoardGeometry;
import td.path.ArcLengthPath;
import td.path.Vec2;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.List;
import java.util.Optional;

/** Which of its {@link PackCallRule packs} one mob calls next, and where and when it called the last. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobPackCalls implements SquadLane {

    private final PackCallRule rule;
    private final int ownLane;

    private int called;
    private Optional<PackCall> last = Optional.empty();

    MobPackCalls(PackCallRule rule, int ownLane) {
        this.rule = rule;
        this.ownLane = ownLane;
    }

    /**
     * A pack it called.
     *
     * @param at   where the lane came onto the board as it called
     * @param tick the tick it called on
     */
    public record PackCall(int lane, Vec2 at, int tick) {
    }

    /** The lane of the pack it calls or called last; its own before it has. */
    @Override
    public int squadLane() {
        return this.last.map(PackCall::lane).orElse(this.ownLane);
    }

    /** The last pack it called, if it has. */
    public Optional<PackCall> last() {
        return this.last;
    }

    /** Calls the next pack where the next lane begins as it runs now. */
    void callNext(MobAbilityContext cast) {
        GameWorld world = cast.world();
        int lane = (this.ownLane + 1 + this.called) % Math.max(1, world.level().pathCount());
        Vec2 at = world.level().laneAt(lane).course().map(course -> comesIn(course, world.getBoard()))
                .orElse(new Vec2(cast.caster().getX(), cast.caster().getY()));
        this.last = Optional.of(new PackCall(lane, at, cast.gameTime()));
        List<SquadAction> pack = this.rule.packs().get(this.called % this.rule.packs().size());
        this.called++;
        pack.forEach(cast::bringForth);
    }

    /** Half a cell past where {@code course} first comes onto {@code board}, or its end if it never does. */
    private static Vec2 comesIn(ArcLengthPath course, BoardGeometry board) {
        double step = board.scale() / 2.0;
        double along = 0;
        while (along < course.totalLength() && !on(course.poseAt(along).position(), board)) {
            along += step;
        }
        return course.poseAt(Math.min(along + step, course.totalLength())).position();
    }

    private static boolean on(Vec2 point, BoardGeometry board) {
        return board.containsPixel((int) Math.floor(point.x()), (int) Math.floor(point.y()));
    }
}
