package td.ui.enemy;

import td.enemy.CastEnd;
import td.enemy.CastOutcome;
import td.enemy.CastWindUp;
import td.enemy.MobMoments.Moment;
import td.enemy.MobSignals;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BlackoutBeamDraw;
import td.ui.render.BlackoutBossDraw;
import td.ui.render.BossDraw;

import java.util.List;
import java.util.Optional;

/**
 * The beam the Blackout throws over the dark board, of the lamp whose turn it is: it sweeps round, is drawn in as that
 * lamp is cast, and opens again in the next one's colour. As it dies all its beams come on, swing up and go out.
 */
final class BlackoutBeams {

    private static final int FOREVER = 1 << 20;
    private static final double SLOW = 0.42;
    private static final double FAST = 1.9;
    private static final float REACH_CELLS = 9f;
    private static final int OPENS_TICKS = MomentLength.BEAT.ticks();
    private static final int SPUTTERS_TICKS = MomentLength.LONG.ticks();
    private static final int LAST_TICKS = 36;

    private BlackoutBeams() {
    }

    /** One of its beams, {@code open} of the way out, 0 to 1. */
    record Beam(int lamp, double radians, float open) {

        BlackoutBeamDraw from(float x, float y, float cell, float alpha) {
            return new BlackoutBeamDraw(this.lamp, x, y, this.radians, REACH_CELLS * cell * (0.25f + 0.75f * this.open),
                    Math.min(1f, this.open * 2f) * alpha, false);
        }
    }

    /** The beam of {@code lamp}, the one whose turn it is, if it is out. */
    static Optional<Beam> sweeping(BossFight fight, int lamp, float seconds) {
        MobSignals signals = fight.mob().appearance().signals();
        boolean last = signals.lost().size() == BlackoutBossDraw.LAMPS - 1;
        float began = fight.since(Moment.PHASE_BEGAN, OPENS_TICKS);
        float open = opened(fight, last ? 1 : OPENS_TICKS) * (began < 0f ? 1f : Math.min(1f, began / OPENS_TICKS));
        return open <= 0.01f ? Optional.empty() : Optional.of(new Beam(lamp, seconds * (last ? FAST : SLOW), open));
    }

    private static float opened(BossFight fight, int waits) {
        Optional<CastWindUp> cast = fight.mob().moments().casting().windUp();
        if (cast.isPresent()) {
            return 1f - (float) Easing.inOut(cast.get().fill());
        }
        Optional<CastEnd> ended = fight.mob().moments().casting().endedWithin(fight.gameTime(), FOREVER);
        if (ended.isEmpty()) {
            return 1f;
        }
        float since = fight.gameTime() - ended.get().tick() + fight.into();
        if (ended.get().outcome() == CastOutcome.BROKEN) {
            if (since < SPUTTERS_TICKS) {
                return BossShapes.noise((int) (since / 3)) > 0.5 ? 0.7f * (1f - since / SPUTTERS_TICKS) : 0f;
            }
            since -= SPUTTERS_TICKS;
        }
        return (float) Easing.inOut(Math.clamp((since - waits) / OPENS_TICKS, 0f, 1f));
    }

    static void addLast(List<BossDraw> draws, float x, float y, float cell, float since) {
        if (since >= LAST_TICKS) {
            return;
        }
        float share = since / LAST_TICKS;
        float up = (float) Easing.inOut(Math.clamp((share - 0.2f) / 0.6f, 0f, 1f));
        float strength = Math.min(1f, since / 3f) * (1f - (float) Easing.inOut(Math.clamp((share - 0.6f) / 0.4f, 0f, 1f)));
        for (int lamp = 0; lamp < BlackoutBossDraw.LAMPS; lamp++) {
            double aside = lamp - (BlackoutBossDraw.LAMPS - 1) / 2.0;
            double radians = -Math.PI / 2 + aside * (1.5 - 1.2 * up);
            BlackoutBeamDraw beam = new BlackoutBeamDraw(lamp, x, y, radians, REACH_CELLS * cell * (1f + 0.4f * up), strength, false);
            draws.add(beam);
            draws.add(beam.over());
        }
    }
}
