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
        double first = this.rule.firstCells() * mob.cellSize();
        double apart = this.rule.apartCells() * mob.cellSize();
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
            boolean keeps = behind <= first + next * apart;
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

    private static boolean sharesCourse(DefinedEnemyMob mob, DefinedEnemyMob body) {
        return body.pathIndex() == mob.pathIndex() && body.motion().lane().runsBackwards() == mob.motion().lane().runsBackwards()
                && length(body) == length(mob);
    }

    private static double length(DefinedEnemyMob mob) {
        return mob.motion().course().map(ArcLengthPath::totalLength).orElse(0.0);
    }
}
