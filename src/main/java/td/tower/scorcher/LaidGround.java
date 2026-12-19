package td.tower.scorcher;

import td.util.ThreadConfined;
import td.zone.Zone;
import td.zone.ZoneKind;
import td.zone.ZoneOwner;
import td.zone.ZonePulse;
import td.zone.ZoneRoster;

import java.util.ArrayList;
import java.util.List;

/**
 * The burning ground a Scorcher's fire leaves, and where that ground still burns, so no patch is laid over any of it: a
 * line that could feed itself stops here. What it keeps is fight state, which {@link #endFight()} replaces whole.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class LaidGround {

    private static final double TOUCH_SLACK_PIXELS = 0.5;

    private final ZoneRoster zones;
    private final ZoneOwner owner;
    private final int cellPixels;
    private List<Zone> laid = new ArrayList<>();

    LaidGround(ZoneRoster zones, ZoneOwner owner, int cellPixels) {
        this.zones = zones;
        this.owner = owner;
        this.cellPixels = cellPixels;
    }

    /** {@code line}'s patches from {@code (x, y)} along {@code heading}, one every step out to {@code length} pixels. */
    void layLine(double x, double y, double heading, float length, BurningLine line) {
        float step = line.stepCells() * this.cellPixels;
        double cos = Math.cos(heading);
        double sin = Math.sin(heading);
        for (int i = 1; i * step <= length; i++) {
            this.lay(x + cos * i * step, y + sin * i * step, line);
        }
    }

    /** One of {@code line}'s patches at {@code (x, y)}, unless it would overlap ground this tower laid that still burns. */
    void lay(double x, double y, BurningLine line) {
        this.laid.removeIf(zone -> !zone.isBurning());
        float radius = line.radiusCells() * this.cellPixels;
        for (Zone zone : this.laid) {
            double dx = zone.x() - x;
            double dy = zone.y() - y;
            // Patches a line lays side by side only touch; the slack keeps rounding from reading that as overlap.
            double apart = (double) zone.radius() + radius - TOUCH_SLACK_PIXELS;
            if (dx * dx + dy * dy < apart * apart) {
                return;
            }
        }
        Zone patch = new Zone(ZoneKind.BURNING_GROUND, x, y, radius, line.lifetimeTicks(),
                ZonePulse.of(line.pulseUnits()), this.owner);
        this.zones.add(patch);
        this.laid.add(patch);
    }

    /** A wave's end: the ground it laid is the board's to clear. */
    void endFight() {
        this.laid = new ArrayList<>();
    }
}
