package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.AbilityCast;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection;
import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.ui.paint.MomentLength;
import td.ui.render.RegrowthCordDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The tie of one tail to the Regrowth that shed it, along the lane: from where the tail is to where the boss is, both
 * as far as the boss walks to come there.
 *
 * @param sinceCast the ticks since the tail last fed the boss; negative if it never did
 * @param left      how much of it holds
 */
record RegrowthCord(List<Vec2> course, double from, double to, float sinceCast, float left, boolean held) {

    private static final float POINTS_APART_CELLS = 0.4f;
    private static final int PULSE_TICKS = MomentLength.LONG.ticks();
    private static final int FED_TICKS = MomentLength.BEAT.ticks();
    private static final int SNAP_TICKS = MomentLength.LONG.ticks();

    /** Every one that still holds or is just going. */
    static List<RegrowthCord> allOf(BossFight fight) {
        return of(fight, true);
    }

    /** The same, the course of each but the place of its tail, for what is drawn at its ends alone. */
    static List<RegrowthCord> endsOf(BossFight fight) {
        return of(fight, false);
    }

    private static List<RegrowthCord> of(BossFight fight, boolean isWhole) {
        List<RegrowthCord> cords = new ArrayList<>();
        for (DefinedEnemyMob tail : fight.mob().appearance().calledBodies()) {
            float left = tail.isDead() ? 1f - (tail.moments().ticksSince(Moment.DEATH, fight.gameTime()).orElse(0) + fight.into()) / SNAP_TICKS : 1f;
            if (left > 0f && tail.fate() != EnemyInspection.Fate.LEAKED && !BossFrameBuilder.isUnseen(tail, fight.gameTime())) {
                cords.add(of(fight, tail, left, isWhole));
            }
        }
        return cords;
    }

    private static RegrowthCord of(BossFight fight, DefinedEnemyMob tail, float left, boolean isWhole) {
        DefinedEnemyMob mob = fight.mob();
        double walked = mob.appearance().walked(1.0);
        double to = mob.appearance().walked(fight.into());
        double from = walked + mob.distanceToExit() - tail.distanceToExit();
        int steps = Math.max(2, (int) (Math.abs(to - from) / (POINTS_APART_CELLS * mob.cellSize())));
        List<Vec2> course = new ArrayList<>(isWhole ? steps + 1 : 1);
        for (int i = 0; i <= (isWhole ? steps : 0); i++) {
            course.add(mob.appearance().stoodBack(walked - from - (to - from) * i / steps));
        }
        Optional<AbilityCast> cast = tail.moments().lastAbilityCast();
        float since = cast.isPresent() ? fight.gameTime() - cast.get().tick() + fight.into() : -1f;
        return new RegrowthCord(course, from, to, since, left, tail.hasEffect(EffectKind.FREEZE) || tail.inDaylight());
    }

    RegrowthCordDraw drawn(float seconds, float alpha) {
        return new RegrowthCordDraw(this.course, this.pulse(), this.left, this.held, seconds, alpha);
    }

    /** How far through feeding the boss with what came along it, 0 to 1; outside that nothing does. */
    float fed() {
        return (this.sinceCast - PULSE_TICKS) / FED_TICKS;
    }

    /** Whether what it carries is within {@code near} of {@code distance} along the lane. */
    boolean runsPast(double distance, double near) {
        return this.pulse() >= 0f && this.pulse() <= 1f && Math.abs(this.from + (this.to - this.from) * this.pulse() - distance) < near;
    }

    private float pulse() {
        return this.sinceCast / PULSE_TICKS;
    }
}
