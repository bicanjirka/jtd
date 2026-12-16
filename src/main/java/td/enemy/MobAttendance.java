package td.enemy;

import td.path.ArcLengthPath;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Which of the bodies one mob called walk with it now, by its {@link AttendRule}. A body that ticks before its caller
 * reads the caller's pace a tick late, which no one can see.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobAttendance implements MobMechanic {

    private final AttendRule rule;
    /** Filled afresh each tick, and published only when it changed. */
    private final List<Long> stepping = new ArrayList<>();

    private int living;
    private boolean letGo;
    /** Replaced whole, so the frame build reads it as it is. */
    private List<Long> inStep = List.of();

    MobAttendance(AttendRule rule) {
        this.rule = rule;
    }

    /** Each body of its kin that lives and shares its course walks to its place, or keeps there. */
    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        int came = 0;
        int inTow = 0;
        this.living = 0;
        this.stepping.clear();
        for (DefinedEnemyMob body : mob.life().calledBodies()) {
            if (!this.attends(body)) {
                continue;
            }
            int number = came++;
            if (body.isDead()) {
                continue;
            }
            this.living++;
            if (!sharesCourse(mob, body)) {
                walksFree(body);
                continue;
            }
            double missing = mob.motion().distance() - body.motion().distance()
                    + this.rule.places().cellsAhead(number, inTow) * mob.cellSize();
            inTow++;
            RetinuePlaces.Step step = this.rule.places().step(missing, mob.getSpeed(), body.stats().isSlowed());
            walks(body, step.cap(), step.lift());
            if (step.keeps()) {
                this.stepping.add(body.id());
            }
        }
        if (!this.stepping.equals(this.inStep)) {
            this.inStep = List.copyOf(this.stepping);
        }
    }

    /**
     * Each body of its kin that lives and has entered, shares its course, stands further than {@code reach} pixels from it
     * and has yet to come to its place flies straight to that place, over a cut of their lane, Airborne, at {@code flies}
     * pixels a tick or what its own speed's share now makes of that, and walks on from there.
     */
    void callIn(DefinedEnemyMob mob, double reach, float flies) {
        int came = 0;
        int inTow = 0;
        for (DefinedEnemyMob body : mob.life().calledBodies()) {
            if (!this.attends(body)) {
                continue;
            }
            int number = came++;
            if (body.isDead() || !sharesCourse(mob, body)) {
                continue;
            }
            double place = mob.motion().distance() + this.rule.places().cellsAhead(number, inTow) * mob.cellSize();
            inTow++;
            if (!body.life().isWaiting() && Math.hypot(body.getX() - mob.getX(), body.getY() - mob.getY()) > reach) {
                body.flyTo(place, flies);
            }
        }
    }

    private static void walksFree(DefinedEnemyMob body) {
        walks(body, OptionalDouble.empty(), 1f);
    }

    /** One in flight keeps the speed it flies at until it lands. */
    private static void walks(DefinedEnemyMob body, OptionalDouble cap, float lift) {
        body.stats().paced(cap);
        if (!body.motion().isFlying()) {
            body.stats().lifted(lift);
        }
    }

    /** The ids of the bodies that walk in step with it now, having come up to their places. */
    public List<Long> inStep() {
        return this.inStep;
    }

    /** Whether {@code body} is of the kin it walks in its retinue, whether or not it has come up to its place. */
    boolean attends(DefinedEnemyMob body) {
        return this.rule.kinId().equals(body.definition().id());
    }

    /** Once, as it lies dead: every body of its kin it called walks at its own pace again. */
    @Override
    public void lies(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        if (this.letGo) {
            return;
        }
        this.letGo = true;
        this.inStep = List.of();
        for (DefinedEnemyMob body : mob.life().calledBodies()) {
            if (this.attends(body)) {
                walksFree(body);
            }
        }
    }

    @Override
    public Optional<TraitEntry> traitEntry(DefinedEnemyMob mob) {
        return Optional.of(this.rule.places().told(this.living));
    }

    /** One flying to its place keeps it: it lands back on the course it left. */
    private static boolean sharesCourse(DefinedEnemyMob mob, DefinedEnemyMob body) {
        return body.pathIndex() == mob.pathIndex() && body.motion().lane().runsBackwards() == mob.motion().lane().runsBackwards()
                && (body.motion().isFlying() || length(body) == length(mob));
    }

    private static double length(DefinedEnemyMob mob) {
        return mob.motion().course().map(ArcLengthPath::totalLength).orElse(0.0);
    }
}
