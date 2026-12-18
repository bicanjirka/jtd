package td.ui.tower;

import td.ui.render.TowerLook;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Where the eggs of an Aerie's nest lie, in cells round the tower's ground centre: one clutch heaped in one bowl at the
 * front right of the foot, where nothing of the tower stands before it. The eggs touch, lean and differ a little in
 * size, the few at the heap's front the largest; the heap grows unevenly as places are added and packs tighter, and on
 * a low footing it shrinks to stay on it. The layout is fixed for a look, a tier and a count.
 *
 * @param z       the height the eggs lie at: the footing's top
 * @param unit    an egg's radius before its own size: the clutch's measure
 * @param centerX the clutch's middle
 * @param centerY the clutch's middle, along the board's rows
 * @param eggs    each place, the heap's front first
 */
record NestClutch(double z, double unit, double centerX, double centerY, List<Egg> eggs) {

    /** The most places a clutch lays out; more share the last layout. */
    static final int MOST_PLACES = 11;
    /** How high over its egg a missile has climbed out of it when it leaves, in cells. */
    static final double CLIMB = 0.2;

    /** Where the clutch lies round the foot: in front, to the right. */
    private static final double BEARING = Math.toRadians(62);
    /** Where each egg lies, in egg radii from the first: three, seven or eleven make one irregular mass, never a ring. */
    private static final double[][] HEAP = {
        {0, 0}, {1.75, 0.35}, {0.7, 1.5}, {-1.0, 1.2}, {2.4, 1.85}, {-1.6, -0.3}, {1.2, -1.3}, {-0.35, 2.85},
        {3.35, 0.2}, {-0.65, -1.6}, {1.75, 3.1}
    };
    /** Each egg's size against the clutch's: no two alike side by side. */
    private static final double[] SIZE = {1.06, 0.92, 1.1, 0.94, 0.86, 1.02, 0.9, 0.97, 0.88, 1.0, 0.93};
    /** The sizes of the eggs at the heap's front, nearest the eye first, against the clutch's. */
    private static final double[] FRONT = {1.34, 1.24, 1.16};
    private static final double BEHIND = 0.86;
    /** A larger egg stands this much further out from the heap's middle, so the heap does not overlap itself. */
    private static final double SPREAD = 0.8;
    /** How far past its middle an egg's bowl reaches, in egg radii. */
    private static final double BOWL_REACH = 1.6;
    /** How the eye ranks eggs front to back: lower on the screen, and a little to the left. */
    private static final double LEFT_FIRST = 0.4;
    /** The clutch's measure by how many places it holds, and how much smaller on a low footing. */
    private static final double[] UNIT = {0.05, 0.05, 0.05, 0.05, 0.047, 0.047, 0.044, 0.044, 0.04, 0.04, 0.037, 0.037};
    private static final double LOW = 0.8;
    /** How far out a footing of each tier gives a nest room: its top step's edge. */
    private static final double[] ROOM = {0.28, 0.31, 0.4, 0.46, 0.5};

    private static final NestClutch[][][] LAID = laid();

    /**
     * One place: which of the heap's places it is (its lean and kind of size come from it), where it lies in plan, and
     * its radius.
     */
    record Egg(int place, double x, double y, double size) {
    }

    /** The clutch of {@code look}'s nest at {@code tier} with {@code places} places. */
    static NestClutch of(TowerLook look, int tier, int places) {
        return LAID[designOf(look)][Math.clamp(tier, 0, WorkPose.TIERS - 1)][Math.clamp(places, 1, MOST_PLACES)];
    }

    /** How far out each design lays its nest, before the footing holds it in, and how its tiers thicken it. */
    private static int designOf(TowerLook look) {
        return switch (look) {
            case RUBY -> 1;
            case SHADE -> 2;
            case MOONSTONE -> 3;
            case BLOODSTONE -> 4;
            case AERIE, SNIPER, BURST, STORMCALLER, HEXER, OBELISK, RUNE_OF_STILLNESS, RUNE_OF_AGES, RUNE_OF_SHADOW, BEACON, MORTAR, SCORCHER,
                 SOULFIRE -> 0;
        };
    }

    private static NestClutch[][][] laid() {
        double[] out = {0.27, 0.34, 0.3, 0.33, 0.35};
        boolean[] thickens = {true, true, true, false, true};
        NestClutch[][][] laid = new NestClutch[out.length][WorkPose.TIERS][MOST_PLACES + 1];
        for (int design = 0; design < out.length; design++) {
            for (int tier = 0; tier < WorkPose.TIERS; tier++) {
                double k = thickens[design] ? WorkFooting.thick(tier) : 1;
                for (int places = 1; places <= MOST_PLACES; places++) {
                    laid[design][tier][places] = lay(out[design] * k, tier, places);
                }
            }
        }
        return laid;
    }

    /** A clutch of {@code places} eggs as far as {@code out} from the centre, the footing of {@code tier} allowing. */
    private static NestClutch lay(double out, int tier, int places) {
        double e = UNIT[places] * (tier <= 1 ? LOW : 1);
        double mx = 0;
        double my = 0;
        for (int i = 0; i < places; i++) {
            mx += HEAP[i][0] / places;
            my += HEAP[i][1] / places;
        }
        List<double[]> heap = new ArrayList<>(places);
        for (int i = 0; i < places; i++) {
            heap.add(new double[] {i, (HEAP[i][0] - mx) * e, (HEAP[i][1] - my) * e});
        }
        heap.sort(Comparator.comparingDouble(at -> -(at[2] - LEFT_FIRST * at[1])));
        List<Egg> eggs = new ArrayList<>(places);
        double reach = 0;
        for (int rank = 0; rank < places; rank++) {
            double[] at = heap.get(rank);
            int place = (int) at[0];
            double size = e * (rank < FRONT.length ? FRONT[rank] : SIZE[place] * BEHIND);
            double grow = 1 + (size / e - 1) * SPREAD;
            eggs.add(new Egg(place, at[1] * grow, at[2] * grow, size));
            reach = Math.max(reach, Math.hypot(at[1] * grow, at[2] * grow) + BOWL_REACH * e);
        }
        double at = Math.min(out, ROOM[tier] - reach);
        double cx = at * Math.cos(BEARING);
        double cy = at * Math.sin(BEARING);
        List<Egg> placed = eggs.stream().map(egg -> new Egg(egg.place(), cx + egg.x(), cy + egg.y(), egg.size())).toList();
        return new NestClutch(WorkFooting.top(tier), e, cx, cy, placed);
    }

    /** How many places it lays out. */
    int places() {
        return this.eggs.size();
    }

    /** How far its farthest egg lies from its middle, its own size included, in cells. */
    double reach() {
        double reach = 0;
        for (Egg egg : this.eggs) {
            reach = Math.max(reach, Math.hypot(egg.x() - this.centerX, egg.y() - this.centerY) + egg.size());
        }
        return reach;
    }
}
