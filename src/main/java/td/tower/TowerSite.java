package td.tower;

import td.enemy.EnemyPosition;
import td.path.Bearing;
import td.tower.targeting.Viewpoint;
import td.util.TickRate;
import td.wave.WaveAnnouncer;
import td.world.PathRuntime;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Where a tower stands on its board, and what is measured from there: its reach, a bearing, a shot's speed and where
 * a turret rests. Everything is fixed when the tower is built.
 */
public final class TowerSite {

    private final int boardX;
    private final int boardY;
    private final int centerX;
    private final int centerY;
    private final int cellPixels;
    private final double restHeading;
    private final WaveAnnouncer waves;

    /** @param roads every lane of the level, open or not: where it rests must not depend on the round it is built in */
    TowerSite(int cellX, int cellY, int cellPixels, List<PathRuntime> roads, WaveAnnouncer waves) {
        this.boardX = cellX * cellPixels;
        this.boardY = cellY * cellPixels;
        this.centerX = this.boardX + cellPixels / 2;
        this.centerY = this.boardY + cellPixels / 2;
        this.cellPixels = cellPixels;
        this.restHeading = restHeadingOf(roads, this.centerX, this.centerY);
        this.waves = waves;
    }

    /**
     * Toward the nearest point of any path, so a turret at rest loses little time turning to its first target. Of the path
     * as authored: a tower a saved game rebuilds may stand by a lane that has changed since it was built. It may face a
     * lane that is closed now.
     */
    private static double restHeadingOf(List<PathRuntime> paths, int x, int y) {
        return paths.stream()
                .flatMap(path -> path.lane().authored().points().stream())
                .min(Comparator.comparingDouble(point -> {
                    double dx = point.x() - x;
                    double dy = point.y() - y;
                    return dx * dx + dy * dy;
                }))
                .map(nearest -> Bearing.between(x, y, nearest.x(), nearest.y()))
                .orElse(0d);
    }

    /** Its centre in board pixels, which range is measured from. */
    public int centerX() {
        return this.centerX;
    }

    public int centerY() {
        return this.centerY;
    }

    /** Its cell's top-left corner, which it is drawn at. */
    int boardX() {
        return this.boardX;
    }

    int boardY() {
        return this.boardY;
    }

    /** One cell of the board, in pixels. */
    public int cellPixels() {
        return this.cellPixels;
    }

    /** {@code cellsPerSecond} as the pixels a shot flies a tick on this board. */
    public float pixelsPerTick(float cellsPerSecond) {
        return cellsPerSecond * this.cellPixels / TickRate.TICKS_PER_SECOND;
    }


    /** What a reach of {@code rangeReal} pixels is measured from. */
    public Viewpoint viewpoint(float rangeReal) {
        return new Viewpoint(this.centerX, this.centerY, rangeReal, this.cellPixels);
    }

    /** The bearing from its centre to {@code enemy}, in radians. */
    public double bearingTo(EnemyPosition enemy) {
        return Bearing.between(this.centerX, this.centerY, enemy.getX(), enemy.getY());
    }

    /** The heading a turret or beam rests at between waves and starts each wave at. */
    public double restHeading() {
        return this.restHeading;
    }

    /** Whether {@code turret} faces {@code enemy} now. */
    public boolean faces(TurretAim turret, EnemyPosition enemy) {
        return turret.faces(this.bearingTo(enemy));
    }

    /** A tick of {@code turret} toward {@code target}; with none it turns to its rest between waves and holds in one. */
    public void turn(TurretAim turret, Optional<? extends EnemyPosition> target) {
        target.ifPresentOrElse(enemy -> turret.tick(this.bearingTo(enemy)), () -> {
            if (this.waves.betweenWaves()) {
                turret.settle();
            } else {
                turret.hold();
            }
        });
    }
}
