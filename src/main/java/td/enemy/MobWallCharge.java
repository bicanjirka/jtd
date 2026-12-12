package td.enemy;

import td.damage.AttackOrigin;
import td.effect.DazeTemplate;
import td.effect.EffectKind;
import td.effect.ShieldTemplate;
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
import java.util.OptionalInt;

/** How one mob's {@link WallChargeRule charges} go: the run it is on, its hide, and what each it ran came to. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobWallCharge implements MobMechanic {

    /** Whom every hide is from: one for all, so a new hide takes the place of what is left of the last. */
    private static final AttackOrigin HIDE = AttackOrigin.fresh();

    private final WallChargeRule rule;
    /** The walls it was stopped at, by number: it charges none of them again. */
    private final BitSet spent = new BitSet();

    private Optional<Run> run = Optional.empty();
    /** The tick its speed began to build from, at the start of the run or as its hide broke. */
    private int buildingSince;
    private boolean hidden;
    private OptionalInt hideBroke = OptionalInt.empty();
    private float share;
    private int ran;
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
     * @param through whether it brought the wall down; else it was stopped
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
            this.run.ifPresent(run -> this.setOff(mob, run, gameTime));
        }
        this.share = this.run.map(run -> (float) Math.clamp((at - run.from()) / (run.wall() - run.from()), 0.0, 1.0)).orElse(0f);
        this.ran = this.run.isPresent() ? gameTime - this.buildingSince + 1 : 0;
        mob.stats().spurred(this.ran);
    }

    /** The run it is on; empty while it walks. */
    public Optional<Run> run() {
        return this.run;
    }

    /** How far through its run it is, 0 as it sets off to 1 at the wall; 0 while it walks. */
    public float share() {
        return this.share;
    }

    /** For how many ticks its charge has built up speed, since it set off or its hide broke; 0 while it walks. */
    public int ran() {
        return this.ran;
    }

    /** The tick the hide of its run broke on; empty while it holds, and from the end of that run. */
    public OptionalInt hideBroke() {
        return this.hideBroke;
    }

    /** Each run that ended, the first first. */
    public List<Ended> ended() {
        return this.ended;
    }

    private void setOff(DefinedEnemyMob mob, Run run, int gameTime) {
        LaneBreaks.report(mob, "charges", run.shortcut());
        this.buildingSince = gameTime;
        this.hideBroke = OptionalInt.empty();
        mob.effects().spurBegins(mob.trace().observer());
        mob.applyEffect(ShieldTemplate.ofHealthUntilBroken(this.rule.hideIn(mob.stats().phase()))
                .sizedFor(mob.getMaxHealthPoints(), 0f).toEffect(_ -> {
                }).from(HIDE));
        this.hidden = mob.hasEffect(EffectKind.SHIELD);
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
            this.shed(mob);
            return Optional.empty();
        }
        if (this.hidden && !mob.hasEffect(EffectKind.SHIELD)) {
            // Breaking the hide makes it stumble: the charge drops back to its walk and builds again.
            this.hidden = false;
            this.buildingSince = gameTime;
            this.hideBroke = OptionalInt.of(gameTime);
        }
        // While it is still driven on, its own rule lets the Daze it gives itself in.
        if (mob.hasEffect(EffectKind.DAZED)) {
            this.spent.set(run.shortcut().wall());
            this.shed(mob);
            dazeFor(mob, this.rule.stoppedTicks());
            this.end(mob, run, false, gameTime);
            LaneBreaks.report(mob, "stopped", run.shortcut());
            return Optional.empty();
        }
        if (at >= run.wall()) {
            this.shed(mob);
            mob.life().phase().holdsStill(world.phaseTurn(), PhaseTurn.Occasion.WALL_BROKEN, gameTime);
            dazeFor(mob, this.rule.impactTicks());
            this.end(mob, run, true, gameTime);
            LaneBreaks.open(world, mob, run.shortcut());
            return Optional.empty();
        }
        return Optional.of(run);
    }

    /** The hide ends with its charge, so the stand after it is bare. */
    private void shed(DefinedEnemyMob mob) {
        if (this.hidden) {
            mob.breakShield(1f);
            this.hidden = false;
        }
        this.hideBroke = OptionalInt.empty();
    }

    /** A Daze that holds it {@code ticks} whatever its tenacity, at least as long as one already on it. */
    private static void dazeFor(DefinedEnemyMob mob, int ticks) {
        float tenacity = EffectAdmission.tenacityFactor(EffectKind.DAZED, mob.stats());
        mob.applyEffect(new DazeTemplate(Math.round(ticks / tenacity)).toEffect(_ -> {
        }));
    }

    private void end(DefinedEnemyMob mob, Run run, boolean through, int gameTime) {
        List<Ended> all = new ArrayList<>(this.ended);
        all.add(new Ended(gameTime, run.shortcut().wall(), through, new Vec2(mob.getX(), mob.getY())));
        this.ended = List.copyOf(all);
    }
}
