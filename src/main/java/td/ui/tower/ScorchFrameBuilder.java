package td.ui.tower;

import td.ui.paint.Noise;
import td.ui.render.FlatPiece;
import td.ui.render.PlacedDraw;
import td.ui.render.ScorchDraw;
import td.ui.render.TowerSpriteDraw;
import td.ui.render.ZoneLook;
import td.ui.render.ZoneStandingDraw;
import td.zone.HeatGrid;
import td.zone.Zone;
import td.zone.ZoneRoster;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes the ground a fire has left, plate by plate as far as each has cooled, and the few flames still standing on
 * its hottest plates. A plate the fire lies on shows nothing: the fire hides it.
 */
public final class ScorchFrameBuilder {

    /** How far a plate cools ahead of or behind the others, either way, as a share of the cooling: they never change as one. */
    private static final double UNEVEN = 0.1;
    /** Cold crust lies this long after a plate has burnt out, at the most, as a share of the time it burnt. */
    private static final double CRUST_LIES = 0.12;
    /** A flame stands on one plate in so many, while the plate is this hot; it shrinks over so much of the cooling. */
    private static final double FLAMES = 0.14;
    private static final double FLAME_FROM = 0.55;
    private static final double FLAME_SHRINKS = 0.25;
    private static final float FLAME_RISES_TICKS = 5f;
    private static final float FLAME_CELLS = 0.42f;
    private static final double FLAME_PHASES_A_SECOND = 0.13;
    /** No flame stands this near a tower's middle, in cells: it would pass for the tower's own. */
    private static final double TOWER_CLEAR_CELLS = 0.95;
    /** What tells the noises of one plate apart. */
    private static final int ROW_SEED = 53;
    private static final int COOLS_NOISE = 1;
    private static final int CRUST_NOISE = 2;
    private static final int FLAME_NOISE = 3;

    private ScorchFrameBuilder() {
    }

    /** Adds the scorched ground among {@code zones} to {@code placed}, its flames each at its foot, none at one of {@code towers}. */
    public static void place(ZoneRoster zones, List<TowerSpriteDraw> towers, int scale, double interpolationAlpha,
                             double animationSeconds, List<PlacedDraw> placed) {
        for (Zone zone : zones.zones()) {
            if (zone.heat().isPresent()) {
                add(zone, zone.heat().get(), towers, scale, interpolationAlpha, animationSeconds, placed);
            }
        }
    }

    private static void add(Zone zone, HeatGrid heat, List<TowerSpriteDraw> towers, int scale, double interpolationAlpha,
                            double animationSeconds, List<PlacedDraw> placed) {
        List<ScorchDraw.Plate> plates = new ArrayList<>();
        float shown = zone.lifeLeft();
        for (int row = 0; row < heat.rows(); row++) {
            for (int column = 0; column < heat.columns(); column++) {
                int since = heat.ticksSinceFire(column, row);
                if (since <= 0) {
                    continue;
                }
                double age = since - 1 + interpolationAlpha;
                double warm = 1 - age / heat.coolsForTicks();
                int seed = row * ROW_SEED + column;
                int step = stepOf(warm, seed);
                if (step > ScorchDraw.BURNING_STEPS) {
                    continue;
                }
                float x = (float) heat.middleX(column, row);
                float y = (float) heat.middleY(column, row);
                plates.add(new ScorchDraw.Plate(x, y, column % ScorchDraw.SHAPES_ALONG, row % ScorchDraw.SHAPES_ACROSS, step));
                if (warm > FLAME_FROM && Noise.of(seed, FLAME_NOISE) < FLAMES && !standsAtTower(x, y, towers, scale)) {
                    float up = (float) (Math.min(1, age / FLAME_RISES_TICKS) * Math.min(1, (warm - FLAME_FROM) / FLAME_SHRINKS));
                    double phase = animationSeconds * FLAME_PHASES_A_SECOND + Noise.of(seed);
                    placed.add(PlacedDraw.of(new ZoneStandingDraw(ZoneLook.BURNING, FlatPiece.FLAME, x, y, FLAME_CELLS,
                            seed, up * shown, (float) (phase - Math.floor(phase)), 0f), y));
                }
            }
        }
        if (!plates.isEmpty()) {
            placed.add(PlacedDraw.of(new ScorchDraw(plates, (float) heat.heading(), heat.platePixels(),
                    heat.rows() == ScorchDraw.EDGED_ROWS, shown), (float) zone.y()));
        }
    }

    /** How far a plate {@code warm} of its cooling has left has come: it glows for exactly as long as it burns. */
    private static int stepOf(double warm, int seed) {
        if (warm <= 0) {
            return warm > -CRUST_LIES * Noise.of(seed, CRUST_NOISE) ? ScorchDraw.BURNING_STEPS : ScorchDraw.BURNING_STEPS + 1;
        }
        double uneven = warm + UNEVEN * (2 * Noise.of(seed, COOLS_NOISE) - 1) * Math.min(1, warm / UNEVEN / 2);
        return Math.clamp((int) ((1 - uneven) * ScorchDraw.BURNING_STEPS), 0, ScorchDraw.BURNING_STEPS - 1);
    }

    private static boolean standsAtTower(float x, float y, List<TowerSpriteDraw> towers, int scale) {
        for (int i = 0; i < towers.size(); i++) {
            TowerSpriteDraw tower = towers.get(i);
            if (Math.hypot(x - tower.centerX(), y - tower.centerY()) < TOWER_CLEAR_CELLS * scale) {
                return true;
            }
        }
        return false;
    }
}
