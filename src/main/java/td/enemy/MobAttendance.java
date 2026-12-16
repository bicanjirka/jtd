package td.enemy;

import td.path.ArcLengthPath;
import td.term.TermText;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Which of the bodies one mob called walk with it now, by its {@link AttendRule}. A body that ticks before its caller
 * reads the caller's pace a tick late, which no one can see.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobAttendance implements MobMechanic {

    private static final float NO_PACE = Float.MAX_VALUE;

    private final AttendRule rule;
    /** Filled afresh each tick, and published only when it changed. */
    private final List<Long> stepping = new ArrayList<>();

    private boolean letGo;
    /** Replaced whole, so the frame build reads it as it is. */
    private List<Long> inStep = List.of();

    MobAttendance(AttendRule rule) {
        this.rule = rule;
    }

    /** Each body of its kin that lives and shares its course is paced once it has come up to its slot. */
    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        int next = 0;
        this.stepping.clear();
        for (DefinedEnemyMob body : mob.life().calledBodies()) {
            if (body.isDead() || !this.rule.kinId().equals(body.definition().id())) {
                continue;
            }
            if (!sharesCourse(mob, body)) {
                body.stats().paced(NO_PACE);
                continue;
            }
            double behind = mob.motion().distance() - body.motion().distance();
            boolean keeps = behind <= this.slotBehind(mob, next);
            body.stats().paced(keeps ? mob.getSpeed() : NO_PACE);
            if (keeps) {
                this.stepping.add(body.id());
            }
            next++;
        }
        if (!this.stepping.equals(this.inStep)) {
            this.inStep = List.copyOf(this.stepping);
        }
    }

    /**
     * Each body of its kin that lives and has entered, shares its course, stands further than {@code reach} pixels from it
     * and has yet to come to its slot flies straight to that slot.
     */
    void callIn(DefinedEnemyMob mob, double reach) {
        int next = 0;
        for (DefinedEnemyMob body : mob.life().calledBodies()) {
            if (body.isDead() || !this.rule.kinId().equals(body.definition().id()) || !sharesCourse(mob, body)) {
                continue;
            }
            double slot = mob.motion().distance() - this.slotBehind(mob, next);
            next++;
            if (!body.life().isWaiting() && Math.hypot(body.getX() - mob.getX(), body.getY() - mob.getY()) > reach) {
                body.flyTo(slot, this.rule.flies());
            }
        }
    }

    /** How far behind it, along their course, slot {@code number} is, the first being 0. */
    private double slotBehind(DefinedEnemyMob mob, int number) {
        return (this.rule.firstCells() + number * this.rule.apartCells()) * mob.cellSize();
    }

    /** The ids of the bodies that walk in step with it now, having come up to their slots. */
    public List<Long> inStep() {
        return this.inStep;
    }

    /** Whether {@code body} is of the kin it walks in its retinue, whether or not it has come up to its slot. */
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
            if (this.rule.kinId().equals(body.definition().id())) {
                body.stats().paced(NO_PACE);
            }
        }
    }

    @Override
    public Optional<TraitEntry> traitEntry(DefinedEnemyMob mob) {
        return Optional.of(TraitEntry.of(TraitTerm.IN_STEP, TermText.of("each of its retinue it called catches up with it at its own pace,"
                + " then walks behind it at its pace, and at its own again once it falls; what its retinue spreads on those near"
                + " never reaches it")));
    }

    /** One flying to its slot keeps it: it lands back on the course it left. */
    private static boolean sharesCourse(DefinedEnemyMob mob, DefinedEnemyMob body) {
        return body.pathIndex() == mob.pathIndex() && body.motion().lane().runsBackwards() == mob.motion().lane().runsBackwards()
                && (body.motion().isFlying() || length(body) == length(mob));
    }

    private static double length(DefinedEnemyMob mob) {
        return mob.motion().course().map(ArcLengthPath::totalLength).orElse(0.0);
    }
}
