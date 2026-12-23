package td.ui.tower;

import td.tower.obelisk.ObeliskTower;
import td.ui.paint.MomentLength;
import td.ui.render.TowerGaugeDraw;
import td.ui.render.TowerPose;

import java.util.OptionalInt;

/** What an Obelisk's stone shows of it: its pose. */
final class ObeliskPoses {

    /** How long a knell throws the stone about. */
    private static final int KNELL_TICKS = MomentLength.SHORT.ticks();
    /** The rune lights and dies down over this long. */
    private static final int LIGHT_TICKS = MomentLength.SHORT.ticks();
    /** Yesterday's colour crosses over across this many moments, so many ticks apart. */
    private static final int YESTERDAY_SAMPLES = 9;
    private static final int YESTERDAY_SAMPLE_TICKS = 3;

    private ObeliskPoses() {
    }

    /**
     * The pose an Obelisk is in: its rune lit, in steps, while it holds an enemy at all the Toll it can give; as it rings, thrown
     * about and settling over the knell's moment; between waves, once {@code calm} settles, its beat the hour its shadow
     * tells at {@code sunSeconds}, one sun for every stone.
     */
    static TowerPose poseOf(ObeliskTower tower, int gameTime, double sunSeconds, float calm) {
        TowerPose pose = TowerPose.idle()
                .withStacks(ObeliskWorks.litStep(tower.fullTollShare(LIGHT_TICKS, gameTime)))
                .withBeat(ObeliskWorks.hourBeat(sunSeconds, calm));
        OptionalInt since = tower.ticksSinceKnell(gameTime);
        return since.isPresent() && since.getAsInt() < KNELL_TICKS
                ? pose.reloading(since.getAsInt() / (float) KNELL_TICKS) : pose;
    }

    /**
     * How far what tells {@code tower}'s hour has taken Yesterday's colour: the share of the moments round this one at
     * which its sun runs back, so the colour crosses over at a backward day's ends.
     */
    static float yesterdayOf(ObeliskTower tower, int gameTime, double interpolationAlpha) {
        int back = 0;
        for (int i = 0; i < YESTERDAY_SAMPLES; i++) {
            if (tower.shadowRunsBackward(sampleOf(gameTime, i), interpolationAlpha)) {
                back++;
            }
        }
        return back / (float) YESTERDAY_SAMPLES;
    }

    /**
     * The notches of {@code tower}'s days, crossing to Yesterday's colour and back as its shadow does; while they cross,
     * they fill and empty with it, one after another.
     */
    static TowerGaugeDraw.Notches notchesOf(ObeliskTower tower, int gameTime) {
        float backward = yesterdayOf(tower, gameTime, 0.0);
        if (backward == 0f) {
            return new TowerGaugeDraw.Notches(tower.dayNotches(), tower.fullNotches(gameTime), 0f);
        }
        int full = 0;
        for (int i = 0; i < YESTERDAY_SAMPLES; i++) {
            full += tower.fullNotches(sampleOf(gameTime, i));
        }
        return new TowerGaugeDraw.Notches(tower.dayNotches(), full / (float) YESTERDAY_SAMPLES, backward);
    }

    private static int sampleOf(int gameTime, int sample) {
        return gameTime + (sample - YESTERDAY_SAMPLES / 2) * YESTERDAY_SAMPLE_TICKS;
    }
}
