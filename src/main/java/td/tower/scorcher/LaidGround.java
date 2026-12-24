package td.tower.scorcher;

import td.path.Vec2;
import td.tower.TowerSite;
import td.util.ThreadConfined;
import td.zone.HeatGrid;
import td.zone.Zone;
import td.zone.ZoneKind;
import td.zone.ZoneOwner;
import td.zone.ZonePulse;
import td.zone.ZoneRoster;

import java.util.Optional;

/**
 * The burning ground a Scorcher's fire leaves: one zone under its breath, kept while any of it is warm, and one along
 * each flight of its Dragon. What it keeps is fight state, which {@link #endFight()} replaces whole.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class LaidGround {

    /** How large a plate of it is: what burns or doesn't as one. */
    static final float PLATE_CELLS = 0.5f;
    /** The tower stands on this much of the ground round its middle. */
    private static final float FOOTING_CELLS = 0.5f;

    private final ZoneRoster zones;
    private final ZoneOwner owner;
    private final TowerSite site;
    private Optional<Breathed> breathed = Optional.empty();

    LaidGround(ZoneRoster zones, ZoneOwner owner, TowerSite site) {
        this.zones = zones;
        this.owner = owner;
        this.site = site;
    }

    /** The zone under a breath and the plates it burns in, which reach {@code reach} pixels out. */
    private record Breathed(Zone zone, HeatGrid heat, float reach) {
    }

    /**
     * A breath lies along {@code heading} this tick, {@code halfWidth} radians either side and out to {@code reach}, on
     * its way to {@code mostReach} at the longest: what it no longer covers burns as {@code ground}.
     */
    void breathe(double heading, double halfWidth, float reach, float mostReach, ScorchedGround ground) {
        double towerX = this.site.centerX();
        double towerY = this.site.centerY();
        double cos = Math.cos(heading);
        double sin = Math.sin(heading);
        double narrowest = Math.cos(Math.min(Math.PI, halfWidth));
        float footing = FOOTING_CELLS * this.site.cellPixels();
        this.under(Math.max(reach, mostReach), ground).light((x, y) -> {
            double dx = x - towerX;
            double dy = y - towerY;
            double out2 = dx * dx + dy * dy;
            double along = dx * cos + dy * sin;
            // Squares that keep their sign, so a cone wider than half round still counts what is behind it.
            return out2 <= reach * reach && out2 >= footing * footing
                    && along * Math.abs(along) >= out2 * narrowest * Math.abs(narrowest);
        });
    }

    /** The plates a breath {@code reach} long lies on: those it lay on last while they are warm and reach as far. */
    private HeatGrid under(float reach, ScorchedGround ground) {
        Optional<Breathed> warm = this.breathed.filter(last -> !last.zone().isGone() && last.reach() >= reach);
        if (warm.isEmpty()) {
            HeatGrid heat = HeatGrid.round(this.site.centerX(), this.site.centerY(), reach, this.platePixels(),
                    ground.coolsForTicks());
            warm = Optional.of(new Breathed(this.lay(heat, ground), heat, reach));
            this.breathed = warm;
        }
        return warm.orElseThrow().heat();
    }

    /** Cold plates along the way {@code from} one end {@code to} the other, {@code halfWidth} wide either side, for a flight to light. */
    HeatGrid along(Vec2 from, Vec2 to, float halfWidth, ScorchedGround ground) {
        HeatGrid heat = HeatGrid.along(from.x(), from.y(), Math.atan2(to.y() - from.y(), to.x() - from.x()),
                (float) Math.hypot(to.x() - from.x(), to.y() - from.y()), halfWidth, this.platePixels(), ground.coolsForTicks());
        this.lay(heat, ground);
        return heat;
    }

    private Zone lay(HeatGrid heat, ScorchedGround ground) {
        Zone zone = Zone.cooling(ZoneKind.BURNING_GROUND, heat, ZonePulse.of(ground.pulseUnits()), this.owner);
        this.zones.add(zone);
        return zone;
    }

    private float platePixels() {
        return PLATE_CELLS * this.site.cellPixels();
    }

    /** A wave's end: the ground it laid is the board's to clear. */
    void endFight() {
        this.breathed = Optional.empty();
    }
}
