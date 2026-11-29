package td.tower.splash;

import td.path.Vec2;
import td.tower.ShotFlight;
import td.tower.TowerSite;
import td.tower.TurnClock;

/** How long what a Burst sends over the board (a stone, a curse, a soul or spark) flies from one point to another. */
final class SplashFlight {

    private static final int MIN_FLIGHT_TICKS = 2;

    private SplashFlight() {
    }

    /** A flight from {@code from} to {@code to} at {@code cellsPerTick} on {@code site}'s board, starting now. */
    static ShotFlight over(TurnClock clock, TowerSite site, Vec2 from, Vec2 to, float cellsPerTick) {
        return ShotFlight.across(clock.now(), Math.hypot(to.x() - from.x(), to.y() - from.y()),
                cellsPerTick * site.cellPixels(), MIN_FLIGHT_TICKS);
    }

    /** Where {@code site}'s tower stands. */
    static Vec2 centerOf(TowerSite site) {
        return new Vec2(site.centerX(), site.centerY());
    }
}
