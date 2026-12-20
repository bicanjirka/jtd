package td.ui.tower;

import td.ui.being.BeingPoint;
import td.ui.render.TowerCue;
import td.ui.render.TowerPose;

import java.util.List;

/** How a Mortar's barrels stand together, by how it loads: one; three bound, for one target; three in a row, for a road. */
enum MortarBattery {
    SINGLE,
    BOUND,
    ROW;

    private static final int VOLLEY = 3;
    /** A bound barrel's width, and how far the barrels stand apart along and across the aim, in shares of one barrel's width. */
    private static final double BOUND_WIDE = 0.66;
    private static final double BOUND_ACROSS = 0.68;
    private static final double BOUND_BEHIND = 0.4;
    private static final double BOUND_AHEAD = 0.78;
    /** The same of a row's barrels, and how much further apart their mouths stand than their breeches. */
    private static final double ROW_WIDE = 0.62;
    private static final double ROW_ACROSS = 1.15;
    private static final double ROW_FAN = 0.45;

    /**
     * One barrel along {@code +x}: where its middle runs from and to, in cells, and how wide it is.
     */
    record Barrel(BeingPoint breech, BeingPoint mouth, double wide) {

        /** The point {@code share} of the way from its breech to its mouth. */
        BeingPoint at(double share) {
            return WorkCut.between(this.breech, this.mouth, share);
        }

        /** Its mouth once the battery points {@code heading}: in cells round the tower's centre, and up. */
        BeingPoint mouthAt(double heading) {
            double cos = Math.cos(heading);
            double sin = Math.sin(heading);
            return new BeingPoint(this.mouth.x() * cos - this.mouth.y() * sin, this.mouth.x() * sin + this.mouth.y() * cos,
                    this.mouth.z());
        }
    }

    static MortarBattery of(TowerPose pose) {
        return of(pose.has(TowerCue.BOUND_BARRELS), pose.has(TowerCue.BARREL_ROW));
    }

    static MortarBattery of(WorkPose pose) {
        return of(pose.has(TowerCue.BOUND_BARRELS), pose.has(TowerCue.BARREL_ROW));
    }

    private static MortarBattery of(boolean bound, boolean row) {
        return bound ? BOUND : row ? ROW : SINGLE;
    }

    /** How many of its barrels hold a shell, {@code reload} of the way through one: each in its turn, the last well before its end. */
    int loadedAt(float reload) {
        if (this == SINGLE) {
            return reload >= MortarPump.LOADED_AT ? 1 : 0;
        }
        return Math.min(VOLLEY, (int) Math.floor(reload * (VOLLEY + 1)));
    }

    /** The barrel on {@code s} that fires at {@code turn}, the first at 0: they fire from the one loaded last. */
    Barrel firing(MortarStrider s, int turn) {
        List<Barrel> barrels = this.barrels(s);
        return barrels.get(Math.max(0, barrels.size() - 1 - turn));
    }

    /** Its barrels on {@code s}, in the order a volley loads them. */
    List<Barrel> barrels(MortarStrider s) {
        double w = s.wide();
        return switch (this) {
            case SINGLE -> List.of(barrel(s, 0, 0, 0, w));
            case BOUND -> List.of(barrel(s, -w * BOUND_BEHIND, -w * BOUND_ACROSS, 0, w * BOUND_WIDE),
                    barrel(s, -w * BOUND_BEHIND, w * BOUND_ACROSS, 0, w * BOUND_WIDE),
                    barrel(s, w * BOUND_AHEAD, 0, 0, w * BOUND_WIDE));
            case ROW -> List.of(barrel(s, 0, -w * ROW_ACROSS, -w * ROW_FAN, w * ROW_WIDE),
                    barrel(s, 0, 0, 0, w * ROW_WIDE), barrel(s, 0, w * ROW_ACROSS, w * ROW_FAN, w * ROW_WIDE));
        };
    }

    private static Barrel barrel(MortarStrider s, double ahead, double across, double fan, double wide) {
        return new Barrel(new BeingPoint(ahead - 0.04, across, s.baseZ() - 0.04),
                new BeingPoint(s.mouthX() + ahead, across + fan, s.mouthZ()), wide);
    }
}
