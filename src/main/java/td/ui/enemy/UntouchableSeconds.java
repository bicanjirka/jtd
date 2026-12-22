package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.AbilityCast;
import td.enemy.CutAttackersRule;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobAppearance;
import td.path.PathPose;
import td.path.Vec2;
import td.stat.EnemyStat;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.UntouchableSecondsDraw.Second;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Places the Untouchable's doubles, each a man on a way of his own: the lane's, moved aside on the board and never
 * turned, so that he turns where he comes to a bend. He follows the boss in his own time, as what the boss walked over
 * his last ticks comes to, and whatever he does is his way's: he faces along it and steps by the distance he covers.
 */
final class UntouchableSeconds {

    /** As many as the art has room for; its fight may cut off no more towers than there are of them. */
    private static final Man[] MEN = {
        new Man(new Vec2(0.95, 0.95), 0.2, 14, 0.4),
        new Man(new Vec2(-1.0, -0.9), 0.3, 18, -0.6),
        new Man(new Vec2(1.25, -1.6), 0.4, 23, 0.7),
        new Man(new Vec2(-1.6, 1.45), 0.3, 16, -0.3),
        new Man(new Vec2(-2.2, -0.15), 0.2, 27, 0.5)};
    private static final float SIZE = 0.82f;
    /** Within this far of a point of the lane, in cells, his way cuts across its bends. */
    private static final double ROUNDS = 0.4;
    private static final int ROUND_SAMPLES = 6;
    /** How far aside his way strays, and over how many cells it sways there and back. */
    private static final double STRAYS = 0.15;
    private static final double STRAYS_OVER = 1.1;
    /** He springs forward once in so many cells, so far, over this share of them, and drops back at leisure. */
    private static final double SPRING_EVERY = 3.2;
    private static final double SPRING_CELLS = 0.55;
    private static final double SPRING_SHARE = 0.28;
    /** The last of a spring is a lunge. */
    private static final double LUNGE_FROM = 0.17;
    /** Below these paces, in cells a second, he stands, and turns to his guard. */
    private static final double STANDS_PACE = 0.08;
    private static final double GUARD_PACE = 0.3;
    private static final double BACK_PACE = 0.25;
    /** By the share of a turn's gathering: he faces the boss, has come to it, and has turned his back on it. */
    private static final double FACED = 0.16;
    private static final double CAME = 0.85;
    private static final double CLOSE = 0.25;
    /** By the share of its breaking out: he is back where he was, and then faces his way again. */
    private static final double FLUNG = 0.8;

    /** What takes its agility whole for as long as it lasts, and them with it. */
    private static final EffectKind[] HOLDS = {EffectKind.FREEZE, EffectKind.DAZED, EffectKind.TETHERED};
    /** How long they take out of it and back into it as such a hold ends or begins, and one more to be drawn as it takes its stance. */
    private static final int STEPS_OUT_TICKS = MomentLength.QUICK.ticks();
    private static final int DRAWN_TICKS = MomentLength.SHORT.ticks();

    private final DefinedEnemyMob mob;
    private final double cell;
    private final float into;
    private final EnemyBodyDraw boss;

    /**
     * One of them.
     *
     * @param aside how far he walks from the lane on the board, in cells
     * @param lags  how far behind the boss he keeps, in cells
     * @param ticks over how many ticks he takes up the boss's pace
     * @param guard how far he turns from his way where he stands
     */
    private record Man(Vec2 aside, double lags, int ticks, double guard) {
    }

    /** Where one is on his way, what his stride counts he has walked, how fast he goes and how far into a lunge he is. */
    private record Step(PathPose pose, double walked, double pace, double lunge) {

        Vec2 at() {
            return this.pose.position();
        }

        double heading() {
            return this.pose.facingRadians();
        }

        Step facing(double radians) {
            return new Step(new PathPose(this.at(), radians), this.walked, this.pace, 0);
        }

        /** {@code share} of the way on to {@code to}, walking there or back from there. */
        Step towards(Vec2 to, double share, boolean toIt) {
            double far = Math.hypot(to.x() - this.at().x(), to.y() - this.at().y());
            Vec2 there = new Vec2(this.at().x() + (to.x() - this.at().x()) * share, this.at().y() + (to.y() - this.at().y()) * share);
            return new Step(new PathPose(there, this.heading()), this.walked + far * (toIt ? share : -share), share > 0 ? Math.max(this.pace, GUARD_PACE) : this.pace, 0);
        }
    }

    /** @param boss the boss as it is drawn */
    UntouchableSeconds(BossFight fight, EnemyBodyDraw boss) {
        this.mob = fight.mob();
        this.cell = this.mob.cellSize();
        this.into = this.mob.isDead() ? 1f : fight.into();
        this.boss = boss;
    }

    /** How many doubles it has the agility for, and what share of the next: one for each tower its Cut would take. */
    static float agile(DefinedEnemyMob mob) {
        return doubles(mob, mob.stats().value(EnemyStat.AGILITY));
    }

    private static float doubles(DefinedEnemyMob mob, float agility) {
        Optional<CutAttackersRule> cut = mob.definition().fight().mechanic(CutAttackersRule.class);
        return cut.isPresent() ? Math.min(cut.get().towersFor(agility), MEN.length) : 0f;
    }

    /** How many show whether something holds it or not: one a stance has just given it is drawn over a few ticks. */
    private float shown(BossFight fight) {
        float agility = this.mob.stats().uncapped(EnemyStat.AGILITY);
        float all = doubles(this.mob, agility);
        Optional<AbilityCast> cast = this.mob.moments().lastAbilityCast();
        // The cast tells it on its very tick, the stack only on the next; another cast may have come since.
        OptionalInt stance = cast.isPresent() && cast.get().gives().isPresent() && cast.get().gives().get() == EffectKind.EN_GARDE
                ? OptionalInt.of(fight.gameTime() - cast.get().tick())
                : this.mob.moments().ticksSinceStackGained(EffectKind.EN_GARDE, fight.gameTime());
        if (!EnemyMomentFrameBuilder.within(stance, DRAWN_TICKS)) {
            return all;
        }
        float before = doubles(this.mob, agility - EffectKind.EN_GARDE.modifiersAt(1).get(EnemyStat.AGILITY).flat());
        return before + (all - before) * (float) Easing.inOut((stance.getAsInt() + this.into) / DRAWN_TICKS);
    }

    /** How far out of the boss they are, 0 to 1: on their way back into it as something takes hold of it, and out as it is let go. */
    private float steppedOut(BossFight fight) {
        float held = -1f;
        float freed = STEPS_OUT_TICKS;
        for (EffectKind kind : HOLDS) {
            if (this.mob.hasEffect(kind)) {
                held = Math.max(held, this.heldFor(kind, fight.gameTime()) + this.into);
            } else {
                freed = Math.min(freed, this.mob.moments().effectLostWithin(kind, fight.gameTime(), STEPS_OUT_TICKS).orElse(STEPS_OUT_TICKS) + this.into);
            }
        }
        return held >= 0f ? 1f - (float) Easing.inOut(held / STEPS_OUT_TICKS) : (float) Easing.out(freed / STEPS_OUT_TICKS);
    }

    /** The ticks since {@code kind} took hold; none for one that came after its last tick, whose gain is yet to be stamped. */
    private int heldFor(EffectKind kind, int gameTime) {
        OptionalInt gained = this.mob.moments().ticksSinceEffectGained(kind, gameTime);
        OptionalInt lost = this.mob.moments().effectLostWithin(kind, gameTime, BossFight.ANY_TIME);
        return gained.isEmpty() || lost.isPresent() && lost.getAsInt() < gained.getAsInt() ? 0 : gained.getAsInt();
    }

    /** Them round the boss, drawn in as it gathers itself for a phase and flung out again as it breaks into it. */
    List<Second> round(BossFight fight) {
        double gathered = BossFight.gathered(this.mob);
        // In play they have had no time to be drawn in, so they go on as they were.
        double broken = this.mob.appearance().phase().brokeInPlay() ? 1 : fight.broken();
        float out = this.steppedOut(fight);
        float shown = out > 0f ? this.shown(fight) : 0f;
        List<Second> seconds = new ArrayList<>();
        for (int i = MEN.length - 1; i >= 0; i--) {
            float drawn = Math.min(1f, shown - i);
            if (drawn > 0f) {
                Step step = this.step(MEN[i]);
                if (out < 1f) {
                    step = step.towards(this.stands(), 1 - out, this.mob.stats().value(EnemyStat.AGILITY) <= 0f);
                }
                this.add(seconds, i, gathered >= 1 && broken >= 1 ? step : this.turned(step, gathered, broken), drawn);
            }
        }
        return seconds;
    }

    /** Them {@code share} of the way into the boss as it falls. */
    List<Second> joining(float share) {
        float agile = agile(this.mob);
        List<Second> seconds = new ArrayList<>();
        for (int i = MEN.length - 1; i >= 0; i--) {
            float drawn = Math.min(1f, agile - i);
            if (drawn > 0f) {
                Step step = this.step(MEN[i]);
                Vec2 to = this.stands();
                this.add(seconds, i, step.facing(between(step.heading(), bearing(step.at(), to), share / FACED))
                        .towards(to, Easing.inOut(FACED / 2, 1, share), true), drawn);
            }
        }
        return seconds;
    }

    private void add(List<Second> seconds, int i, Step step, float drawn) {
        float lunge = drawn >= 1f ? (float) step.lunge() : 0f;
        seconds.add(new Second(this.drawn(step, i, lunge > 0f), drawn, lunge));
    }

    private Step turned(Step step, double gathered, double broken) {
        Vec2 boss = this.stands();
        double in = bearing(step.at(), boss);
        Vec2 close = new Vec2(boss.x() + (step.at().x() - boss.x()) * CLOSE, boss.y() + (step.at().y() - boss.y()) * CLOSE);
        if (gathered < 1) {
            double faces = between(step.heading(), in, gathered / FACED);
            return step.facing(gathered < CAME ? faces : in + Math.PI * Easing.inOut(CAME, 1, gathered))
                    .towards(close, Easing.inOut(FACED, CAME, gathered), true);
        }
        double left = 1 - Easing.out(broken / FLUNG);
        return step.facing(between(in + Math.PI, step.heading(), (broken - FLUNG) / (1 - FLUNG))).towards(close, left, false);
    }

    /** Where {@code man} is on his way. */
    private Step step(Man man) {
        double now = this.sprung(this.followed(man.ticks(), 0) / this.cell - man.lags(), man);
        double before = this.sprung(this.followed(man.ticks(), 1) / this.cell - man.lags(), man);
        double pace = (now - before) * TickRate.TICKS_PER_SECOND;
        double at = before + (now - before) * this.into;
        double phase = man.guard() * 7;
        double east = man.aside().x() + STRAYS * Math.sin(at / STRAYS_OVER + phase);
        double south = man.aside().y() + STRAYS * Math.cos(at / STRAYS_OVER + 2 * phase);
        Vec2 from = this.lane((at - ROUNDS) * this.cell);
        Vec2 to = this.lane((at + ROUNDS) * this.cell);
        double chord = Math.hypot(to.x() - from.x(), to.y() - from.y()) / (2 * ROUNDS * this.cell);
        double heading = chord < 0.05 ? this.boss.headingRadians() : Math.atan2(
                (to.y() - from.y()) / (2 * ROUNDS * this.cell) - STRAYS / STRAYS_OVER * Math.sin(at / STRAYS_OVER + 2 * phase),
                (to.x() - from.x()) / (2 * ROUNDS * this.cell) + STRAYS / STRAYS_OVER * Math.cos(at / STRAYS_OVER + phase));
        heading += pace < 0 ? Math.PI * Easing.inOut(-pace / BACK_PACE) : man.guard() * (1 - Easing.inOut(STANDS_PACE, GUARD_PACE, pace));
        Vec2 middle = this.rounded(at * this.cell);
        double beat = beat((this.followed(man.ticks(), 0)) / this.cell - man.lags(), man);
        double lunge = pace < STANDS_PACE || beat < LUNGE_FROM || beat > SPRING_SHARE ? 0
                : Math.sin(Math.PI * (beat - LUNGE_FROM) / (SPRING_SHARE - LUNGE_FROM));
        return new Step(new PathPose(new Vec2(middle.x() + east * this.cell, middle.y() + south * this.cell), heading), at * this.cell, Math.abs(pace), lunge);
    }

    /** How far on {@code man} is, {@code cells} behind the boss: ahead of that where he springs. */
    private double sprung(double cells, Man man) {
        double beat = beat(cells, man);
        return cells + SPRING_CELLS * (Easing.inOut(beat / SPRING_SHARE) - Easing.inOut(SPRING_SHARE, 1, beat));
    }

    /** How far through the stretch he springs once in he is, 0 to 1. */
    private static double beat(double cells, Man man) {
        return EnemyEffects.frac(cells / SPRING_EVERY + man.guard());
    }

    /** How far the boss had walked {@code back} ticks ago as one who takes {@code ticks} to follow it has it. */
    private double followed(int ticks, int back) {
        MobAppearance seen = this.mob.appearance();
        double sum = 0;
        double weights = 0;
        for (int tick = 0; tick < ticks; tick++) {
            double weight = Math.sin(Math.PI * (tick + 0.5) / ticks);
            sum += weight * weight * seen.walkedBefore(tick + back);
            weights += weight * weight;
        }
        return sum / weights;
    }

    /** The middle of the lane round where the boss stood as it had walked {@code walked}, its bends rounded off. */
    private Vec2 rounded(double walked) {
        double x = 0;
        double y = 0;
        for (int i = 0; i < ROUND_SAMPLES; i++) {
            Vec2 at = this.lane(walked + ((i + 0.5) * 2 / ROUND_SAMPLES - 1) * ROUNDS * this.cell);
            x += at.x() / ROUND_SAMPLES;
            y += at.y() / ROUND_SAMPLES;
        }
        return new Vec2(x, y);
    }

    private Vec2 stands() {
        MobAppearance seen = this.mob.appearance();
        return new Vec2(seen.prevX() + (this.mob.getX() - seen.prevX()) * this.into, seen.prevY() + (this.mob.getY() - seen.prevY()) * this.into);
    }

    private Vec2 lane(double walked) {
        MobAppearance seen = this.mob.appearance();
        return seen.stoodBack(seen.walked(1) - walked);
    }

    private EnemyBodyDraw drawn(Step step, int i, boolean lunges) {
        int pose = lunges ? UntouchablePoses.lunging() : step.pace() < STANDS_PACE ? UntouchablePoses.standing(i) : UntouchablePoses.walking(i);
        return new EnemyBodyDraw(this.boss.look(), (float) step.at().x(), (float) step.at().y(), step.heading(), this.boss.scale() * SIZE,
                this.boss.cloakProgress(), this.boss.rank(), (float) step.walked() + i * this.boss.scale(), 0f, pose, this.boss.affix());
    }

    private static double bearing(Vec2 from, Vec2 to) {
        return Math.atan2(to.y() - from.y(), to.x() - from.x());
    }

    /** {@code share} of the way round from one heading to another, the short way. */
    private static double between(double from, double to, double share) {
        return from + Math.IEEEremainder(to - from, Math.TAU) * Easing.inOut(share);
    }
}
