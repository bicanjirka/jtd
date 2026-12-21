package td.enemy;

import td.path.ArcLengthPath;
import td.util.ThreadConfined;
import td.zone.ZoneKind;

import java.util.ArrayList;
import java.util.List;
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
        if (!walks(mob)) {
            return step;
        }
        return mob.motion().course().map(course -> this.allowedOn(mob, course, step)).orElse(step);
    }

    private double allowedOn(DefinedEnemyMob mob, ArcLengthPath course, double step) {
        double at = mob.motion().distance();
        double allowed = step;
        for (int i = 0; i < this.blocks.size(); i++) {
            allowed = Math.min(allowed, this.blocks.get(i).allowed(mob, course, at, step));
        }
        return allowed;
    }

    /** Whether a stone standing now has its centre in the square {@code size} wide from {@code left}, {@code top}. */
    public boolean holdsSquare(double left, double top, double size) {
        for (int i = 0; i < this.blocks.size(); i++) {
            LaneBlock block = this.blocks.get(i);
            double x = block.centre().x() - left;
            double y = block.centre().y() - top;
            if (block.stands() && x >= 0 && x < size && y >= 0 && y < size) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether {@code mob} walks its course on the ground. The ground it stands on tells: none reaches one that flies,
     * is lifted on a carry or is Airborne, while one only marked for a carry still walks.
     */
    static boolean walks(DefinedEnemyMob mob) {
        return mob.standsOn(ZoneKind.TAR);
    }
}
