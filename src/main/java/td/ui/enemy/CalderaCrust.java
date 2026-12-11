package td.ui.enemy;

import td.enemy.MobMoments.Moment;
import td.ui.enemy.CalderaPoses.Crust;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.CalderaCrustDraw;
import td.ui.render.CalderaCrustDraw.Layer;
import td.util.TickRate;

/**
 * The plates of crust round the Caldera in one frame: they crack open as it is chilled, are flung wide as it freezes and
 * fall shut as it thaws ({@link CalderaSwing}). Its eruption throws them off, and fangs grow in their place.
 *
 * @param state the coldest it has been of late
 * @param open  how far they stand open
 * @param cold  how frosted they are
 * @param risen how far they have grown out of the ground
 * @param shut  whether they slammed shut last, rather than burst open
 * @param flash how far through what breaks out as they do so it is; 1 once it is over
 */
record CalderaCrust(Crust state, float open, float cold, float risen, boolean shut, float flash) {

    /** They lie flat past this. */
    private static final float LIES = 0.85f;
    /** How much they strain open as it gathers itself to erupt. */
    private static final float STRAIN = 0.4f;
    private static final float STRAIN_RATE = 31f;
    private static final int CRACK_TICKS = MomentLength.SHORT.ticks();
    private static final int BURST_TICKS = MomentLength.LONG.ticks();
    private static final int SLAM_TICKS = MomentLength.BEAT.ticks();
    /** When in the eruption the fangs grow. */
    private static final float FANGS_FROM = 0.4f;
    private static final float FANGS_TO = 0.75f;

    static CalderaCrust of(BossFight fight, EnemyStatusSpot at) {
        Crust state = CalderaPoses.of(fight.mob()).crust();
        CalderaSwing swing = CalderaSwing.of(fight.mob().appearance());
        float open = swing.open(fight.into());
        float cold = swing.cold(fight.into());
        float gathered = BossFight.gathered(fight.mob());
        if (gathered < 1f) {
            float strain = STRAIN * gathered * gathered * (1f + 0.2f * (float) Math.sin(at.seconds() * STRAIN_RATE));
            return new CalderaCrust(state, open + strain * (1f - open), cold, 1f, false, 1f);
        }
        float erupted = sinceErupted(fight) / CalderaPoses.ERUPTION_SECONDS;
        if (erupted >= 0f && erupted < 1f) {
            return new CalderaCrust(state, open, cold, (float) Easing.inOut(FANGS_FROM, FANGS_TO, erupted), false, 1f);
        }
        int flashTicks = swing.shut() ? SLAM_TICKS : state == Crust.FROZEN ? BURST_TICKS : CRACK_TICKS;
        return new CalderaCrust(state, open, cold, 1f, swing.shut(), (swing.sinceFlash() + fight.into()) / flashTicks);
    }

    /** How many seconds ago it erupted; a negative number before it has, and once what it threw off has cooled. */
    static float sinceErupted(BossFight fight) {
        if (fight.mob().appearance().phase().shown() == 0) {
            return -1f;
        }
        float broken = fight.broken();
        if (broken < 1f) {
            return broken * CalderaPoses.TURN_SECONDS;
        }
        float since = fight.since(Moment.PHASE_BEGAN, CalderaPoses.BURNING_TICKS);
        return since < 0f ? -1f : CalderaPoses.TURN_SECONDS + since / TickRate.TICKS_PER_SECOND;
    }

    boolean lies() {
        return this.open > LIES;
    }

    CalderaCrustDraw draw(Layer layer, BossFight fight, EnemyStatusSpot at, float footY) {
        return new CalderaCrustDraw(layer, at.x(), footY, at.hull(), fight.mob().appearance().headingRadians(), this.open,
                this.risen, this.cold, CalderaPoses.of(fight.mob()).erupted(), at.signAlpha());
    }
}
