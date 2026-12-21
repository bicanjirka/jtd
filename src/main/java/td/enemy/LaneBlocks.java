package td.enemy;

import td.path.ArcLengthPath;
import td.util.ThreadConfined;
import td.zone.ZoneKind;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * The stones standing on the lanes: no enemy walks into one, and the crowd waits behind it. Only a walk is stopped;
 * a flight, a carry, a shove or a throw goes where it goes, and an Airborne enemy passes over.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class LaneBlocks {

    private List<LaneBlock> blocks = List.of();

    /** Whether no stone stands: then a tick asks nothing of a walker. */
    public boolean isEmpty() {
        return this.blocks.isEmpty();
    }

    /**
     * {@code block} falls onto the lanes: every walker inside it that others may move is shoved back along its own
     * course to just outside where it came in. Whom it shoved, in the order {@code enemies} holds them.
     */
    public List<EnemyMob> stand(LaneBlock block, EnemyRegistry enemies) {
        List<LaneBlock> next = new ArrayList<>(this.blocks);
        next.add(block);
        this.blocks = List.copyOf(next);
        List<EnemyMob> shoved = new ArrayList<>();
        for (EnemyMob enemy : enemies.getEnemies()) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            if (mob.validTarget() && walks(mob) && mob.getRank().swayedByOthers()) {
                double at = mob.motion().distance();
                mob.motion().course().map(course -> block.entryAround(course, at)).orElse(OptionalDouble.empty())
                        .ifPresent(entry -> {
                            mob.shoveAlong(entry - LaneBlock.HAIR - at);
                            shoved.add(mob);
                        });
            }
        }
        return shoved;
    }

    /** Every stone is gone from the lanes: the level is built anew. */
    void clear() {
        this.blocks = List.of();
    }

    /** {@code block} is gone from the lanes. */
    public void fall(LaneBlock block) {
        this.blocks = this.blocks.stream().filter(standing -> standing != block).toList();
    }

    /** How far of {@code step} {@code mob} may walk this tick: the least any stone ahead of it allows. */
    double allowed(DefinedEnemyMob mob, double step) {
        for (int i = 0; i < this.blocks.size(); i++) {
            if (!this.blocks.get(i).stands()) {
                this.blocks = this.blocks.stream().filter(LaneBlock::stands).toList();
                break;
            }
        }
        Optional<ArcLengthPath> course = mob.motion().course();
        if (course.isEmpty() || !walks(mob)) {
            return step;
        }
        double at = mob.motion().distance();
        double allowed = step;
        for (int i = 0; i < this.blocks.size(); i++) {
            allowed = Math.min(allowed, this.blocks.get(i).allowed(mob, course.get(), at, step));
        }
        return allowed;
    }

    /** Whether {@code mob} walks its course on the ground: not flying, carried or Airborne. */
    static boolean walks(DefinedEnemyMob mob) {
        // An Airborne enemy is told by the ground it floats over, which never reaches it.
        return !mob.motion().isFlying() && !mob.motion().isCarried() && mob.standsOn(ZoneKind.TAR);
    }
}
