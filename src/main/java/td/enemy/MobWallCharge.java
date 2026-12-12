package td.enemy;

import td.damage.AttackOrigin;
import td.damage.DamageUnits;
import td.effect.DazeTemplate;
import td.effect.EffectKind;
import td.path.ArcLengthPath;
import td.path.Lane;
import td.path.Shortcut;
import td.path.Vec2;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/** How one mob's {@link WallChargeRule charges} go: the run it is on, and what each it ran came to. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobWallCharge implements MobMechanic {

    private final WallChargeRule rule;
    /** The walls it was staggered at, by number: it charges none of them again. */
    private final BitSet spent = new BitSet();

    private Optional<Run> run = Optional.empty();
    private int hurt;
    private float share;
    /** Replaced whole at each end of a run, so the frame build reads it as it is. */
    private List<Ended> ended = List.of();

    MobWallCharge(WallChargeRule rule) {
        this.rule = rule;
    }

    /**
     * A run at a wall, along the straight before it.
     *
     * @param from where the straight begins, along its course
     * @param wall where the wall stands, along its course
     */
    public record Run(Shortcut shortcut, double from, double wall) {
    }

    /**
     * How a run ended at {@code tick}.
     *
     * @param through whether it brought the wall down; else it was staggered
     * @param at      where it stood, in board pixels
     */
    public record Ended(int tick, int wall, boolean through, Vec2 at) {
    }

    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        double at = mob.motion().distance();
        this.run = this.run.flatMap(run -> this.goOn(run, mob, world, at, gameTime));
        if (this.run.isEmpty() && !mob.hasEffect(EffectKind.DAZED)) {
            this.run = this.begin(mob, at);
            this.run.ifPresent(run -> LaneBreaks.report(mob, "charges", run.shortcut()));
            this.hurt = 0;
        }
        this.share = this.run.map(run -> (float) Math.clamp((at - run.from()) / (run.wall() - run.from()), 0.0, 1.0)).orElse(0f);
        mob.stats().spurred(this.run.isPresent() ? 1 : 0);
    }

    @Override
    public void hurtBy(DefinedEnemyMob mob, AttackOrigin attacker, int units) {
        if (this.run.isPresent()) {
            this.hurt += units;
        }
    }

    /** The run it is on; empty while it walks. */
    public Optional<Run> run() {
        return this.run;
    }

    /** How far through its run it is, 0 as it sets off to 1 at the wall; 0 while it walks. */
    public float share() {
        return this.share;
    }

    /** Each run that ended, the first first. */
    public List<Ended> ended() {
        return this.ended;
    }

    private Optional<Run> begin(DefinedEnemyMob mob, double at) {
        Lane lane = mob.motion().lane();
        Optional<ArcLengthPath> course = mob.motion().course().filter(path -> path.pieces() == 1);
        if (course.isEmpty()) {
            return Optional.empty();
        }
        for (Shortcut shortcut : lane.standing()) {
            double wall = lane.distanceTo(shortcut).orElseThrow();
            double from = wall - course.get().straightTo(wall);
            if (!this.spent.get(shortcut.wall()) && at >= from && at < wall) {
                return Optional.of(new Run(shortcut, from, wall));
            }
        }
        return Optional.empty();
    }

    private Optional<Run> goOn(Run run, DefinedEnemyMob mob, GameWorld world, double at, int gameTime) {
        OptionalDouble wall = mob.motion().lane().distanceTo(run.shortcut());
        if (wall.isEmpty()) {
            LaneBreaks.report(mob, "finds-it-down", run.shortcut());
            return Optional.empty();
        }
        boolean dazed = mob.hasEffect(EffectKind.DAZED);
        if (dazed || this.isWorthStopping(run, mob)) {
            if (!dazed) {
                mob.applyEffect(new DazeTemplate(this.rule.dazeTicks()).toEffect(_ -> {
                }));
            }
            this.spent.set(run.shortcut().wall());
            this.end(mob, run, false, gameTime);
            LaneBreaks.report(mob, "staggered", run.shortcut());
            return Optional.empty();
        }
        if (at >= run.wall()) {
            this.end(mob, run, true, gameTime);
            LaneBreaks.open(world, mob, run.shortcut());
            return Optional.empty();
        }
        return Optional.of(run);
    }

    private boolean isWorthStopping(Run run, DefinedEnemyMob mob) {
        double cells = (run.wall() - run.from()) / mob.cellSize();
        return DamageUnits.inPoints(this.hurt) >= this.rule.worthIn(mob.stats().phase()) * cells * mob.getMaxHealthPoints();
    }

    private void end(DefinedEnemyMob mob, Run run, boolean through, int gameTime) {
        List<Ended> all = new ArrayList<>(this.ended);
        all.add(new Ended(gameTime, run.shortcut().wall(), through, new Vec2(mob.getX(), mob.getY())));
        this.ended = List.copyOf(all);
    }
}
