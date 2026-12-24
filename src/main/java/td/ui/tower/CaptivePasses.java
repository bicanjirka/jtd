package td.ui.tower;

import td.tower.scorcher.Breakout;
import td.tower.scorcher.LooseMark;
import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.SpentCaptive;
import td.ui.paint.MomentLength;
import td.ui.render.CaptivePass;

import java.util.List;
import java.util.Optional;

/** How long a Scorcher's captive passes into its element and out of it, and what goes on at its stand meanwhile. */
final class CaptivePasses {

    /** A captive passing is gone, or there, after this long; what its element throws off is seen for longer. */
    static final int BODY_TICKS = MomentLength.FLICKER.ticks();
    static final int PASS_TICKS = MomentLength.QUICK.ticks();
    /** That share of a pass. */
    static final float BODY_SHARE = BODY_TICKS / (float) PASS_TICKS;
    private static final int FORM_TICKS = MomentLength.LONG.ticks();

    private CaptivePasses() {
    }

    /**
     * What the stand of {@code tower} shows at {@code gameTime} and {@code alpha} of a tick past it.
     *
     * @param bare whether its captive is not on it, or not yet whole
     * @param pass the captive going from it or forming on it
     */
    record Stand(boolean bare, Optional<CaptivePass> pass) {

        private static final Stand CHAINED = new Stand(false, Optional.empty());
        private static final Stand EMPTY = new Stand(true, Optional.empty());

        static Stand of(ScorcherTower tower, int gameTime, double alpha) {
            Optional<Breakout> held = tower.streamLook().fuel().breakout();
            if (held.isEmpty()) {
                return CHAINED;
            }
            List<LooseMark> loose = tower.lingering().looseCaptives();
            if (!loose.isEmpty()) {
                float share = (loose.getFirst().ticksAway() - 1 + (float) alpha) / PASS_TICKS;
                return share < 1f ? passing(CaptivePass.Way.VANISHING, Math.max(0f, share)) : EMPTY;
            }
            // The last one is the one it waits for; another captive chained since has nothing to do with it.
            List<SpentCaptive> spent = tower.lingering().spentCaptives();
            return spent.isEmpty() || spent.getLast().last().breakout() != held.get() ? CHAINED
                    : returning(spent.getLast(), gameTime, (float) alpha);
        }

        private static Stand returning(SpentCaptive spent, int gameTime, float alpha) {
            int ticks = gameTime - spent.endedAtTick() - LooseCaptiveFrameBuilder.goneAfter(spent);
            if (ticks < 0) {
                return EMPTY;
            }
            return ticks < FORM_TICKS ? passing(CaptivePass.Way.FORMING, (ticks + alpha) / FORM_TICKS) : CHAINED;
        }

        private static Stand passing(CaptivePass.Way way, float share) {
            return new Stand(true, Optional.of(new CaptivePass(way, share)));
        }
    }
}
