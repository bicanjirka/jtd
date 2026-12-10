package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.MobMoments.Moment;
import td.ui.enemy.CalderaPoses.Crust;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.CalderaCrustDraw;
import td.ui.render.CalderaCrustDraw.Layer;
import td.util.TickRate;

import java.util.OptionalInt;

/**
 * The plates of crust round the Caldera in one frame: they crack open as it is chilled, are flung wide as it freezes and
 * slam shut as it thaws. Its eruption throws them off, and fangs grow in their place.
 *
 * @param open  how far they stand open
 * @param cold  how frosted they are
 * @param risen how far they have grown out of the ground
 * @param shut  whether they shut last, rather than opened
 * @param flash how far through what breaks out as they do so it is; 1 once it is over
 */
record CalderaCrust(Crust state, float open, float cold, float risen, boolean shut, float flash) {

    private static final float CHILLED_OPEN = 0.46f;
    /** They lie flat past this. */
    private static final float LIES = 0.85f;
    /** How much they strain open as it gathers itself to erupt. */
    private static final float STRAIN = 0.4f;
    private static final float STRAIN_RATE = 31f;
    /** How far past open they are flung before they settle. */
    private static final float FLUNG = 0.22f;
    private static final int CRACK_TICKS = MomentLength.SHORT.ticks();
    private static final int BURST_TICKS = MomentLength.LONG.ticks();
    private static final int SHUT_TICKS = MomentLength.QUICK.ticks();
    private static final int SLAM_TICKS = MomentLength.BEAT.ticks();
    /** When in the eruption the fangs grow. */
    private static final float FANGS_FROM = 0.4f;
    private static final float FANGS_TO = 0.75f;

    static CalderaCrust of(BossFight fight, EnemyStatusSpot at) {
        Crust state = CalderaPoses.of(fight.mob()).crust();
        float gathered = BossFight.gathered(fight.mob());
        if (gathered < 1f) {
            float strain = STRAIN * gathered * gathered * (1f + 0.2f * (float) Math.sin(at.seconds() * STRAIN_RATE));
            return settled(state, openIn(state) + strain * (1f - openIn(state)), 1f);
        }
        float erupted = sinceErupted(fight) / CalderaPoses.ERUPTION_SECONDS;
        if (erupted >= 0f && erupted < 1f) {
            return settled(state, openIn(state), (float) Easing.inOut(FANGS_FROM, FANGS_TO, erupted));
        }
        float thawed = sinceLost(fight, EffectKind.FREEZE);
        float warmed = sinceLost(fight, EffectKind.CHILL);
        float chilled = sinceGained(fight, EffectKind.CHILL);
        float frozen = sinceGained(fight, EffectKind.FREEZE);
        return switch (state) {
            case FROZEN -> opened(state, chilled > frozen ? Crust.CHILLED : Crust.WARM, frozen / BURST_TICKS);
            case CHILLED -> thawed >= 0f && thawed < chilled ? shut(state, Crust.FROZEN, thawed)
                    : opened(state, Crust.WARM, chilled / CRACK_TICKS);
            case WARM -> thawed >= 0f && (warmed < 0f || thawed <= warmed) ? shut(state, Crust.FROZEN, thawed)
                    : shut(state, Crust.CHILLED, warmed);
        };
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

    private static CalderaCrust settled(Crust state, float open, float risen) {
        return new CalderaCrust(state, open, coldIn(state), risen, false, 1f);
    }

    /** {@code progress} of the way from {@code from} to a wider {@code to}: flung past it, and settling back. */
    private static CalderaCrust opened(Crust to, Crust from, float progress) {
        if (progress < 0f || progress >= 1f) {
            return settled(to, openIn(to), 1f);
        }
        float flung = FLUNG * (float) Math.sin(Math.PI * Easing.out(progress)) * (1f - progress);
        return new CalderaCrust(to, mix(openIn(from), openIn(to), (float) Easing.out(progress * 2) + flung),
                mix(coldIn(from), coldIn(to), progress), 1f, false, progress);
    }

    /** {@code since} ticks on the way from {@code from} to a narrower {@code to}: pulled in faster and faster until it hits. */
    private static CalderaCrust shut(Crust to, Crust from, float since) {
        if (since < 0f || since >= SHUT_TICKS + SLAM_TICKS) {
            return settled(to, openIn(to), 1f);
        }
        float progress = Math.min(1f, since / SHUT_TICKS);
        return new CalderaCrust(to, mix(openIn(from), openIn(to), progress * progress * progress),
                mix(coldIn(from), coldIn(to), progress), 1f, true, (since - SHUT_TICKS) / SLAM_TICKS);
    }

    private static float mix(float from, float to, float share) {
        return from + (to - from) * share;
    }

    private static float openIn(Crust state) {
        return switch (state) {
            case WARM -> 0f;
            case CHILLED -> CHILLED_OPEN;
            case FROZEN -> 1f;
        };
    }

    private static float coldIn(Crust state) {
        return state == Crust.WARM ? 0f : 1f;
    }

    /** The ticks since {@code kind} was gained, or a negative number if it never was. */
    private static float sinceGained(BossFight fight, EffectKind kind) {
        OptionalInt since = fight.mob().moments().ticksSinceEffectGained(kind, fight.gameTime());
        return since.isPresent() ? since.getAsInt() + fight.into() : -1f;
    }

    /** The ticks since {@code kind} was lost, or a negative number if it was not lately. */
    private static float sinceLost(BossFight fight, EffectKind kind) {
        OptionalInt since = fight.mob().moments().effectLostWithin(kind, fight.gameTime(), SHUT_TICKS + SLAM_TICKS);
        return since.isPresent() ? since.getAsInt() + fight.into() : -1f;
    }
}
