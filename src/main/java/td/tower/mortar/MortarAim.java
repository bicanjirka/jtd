package td.tower.mortar;

import td.enemy.EnemyMob;
import td.enemy.EnemyPosition;
import td.enemy.EnemyRegistry;
import td.path.Path;
import td.path.Vec2;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.tower.targeting.FurthestAlongPathSelector;
import td.tower.targeting.PickContext;
import td.tower.targeting.PreferringSelector;
import td.tower.targeting.TargetSelector;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Where a Mortar's shells are sent: the enemy it picks, where that enemy will stand as a shell lands with Predictive
 * Fire, and the points along the path a Carpet Bombing lays a volley on.
 */
final class MortarAim {

    /** Flight time depends on where the shell is going, so the aim is refined this many times. */
    private static final int PREDICTION_PASSES = 3;

    private final TowerSite site;
    private final TowerStatPublisher published;
    private final EnemyRegistry enemies;
    /** The paths of the level loaded now. */
    private final Supplier<List<Path>> paths;

    MortarAim(TowerSite site, TowerStatPublisher published, EnemyRegistry enemies, Supplier<List<Path>> paths) {
        this.site = site;
        this.published = published;
        this.enemies = enemies;
        this.paths = paths;
    }

    /** The enemy it would shell now under {@code spec}: its targeting node's pick, or the one furthest along. */
    Optional<EnemyMob> findTarget(MortarSpec spec) {
        List<EnemyMob> inReach = spec.reach().matching(this.enemies);
        TargetSelector own = this.published.upgrades().targeting().map(priority -> priority.selector(PickContext.of(this.site.cellPixels())))
                .orElseGet(FurthestAlongPathSelector::new);
        return PreferringSelector.priority(own).selectFrom(inReach);
    }

    /** Where every visible enemy on the board will stand in {@code ticks}. */
    List<Vec2> visibleAfter(int ticks) {
        return Arrays.stream(this.enemies.getEnemies()).filter(EnemyMob::canBeTargeted)
                .map(enemy -> enemy.positionAfter(ticks)).toList();
    }

    /**
     * Where a shell of {@code kind} is sent: the enemy where it stands, or with Predictive Fire where it will be when
     * that shell lands.
     */
    Vec2 aimPoint(EnemyPosition target, MortarSpec spec, ShellKind kind) {
        Vec2 aim = target.position();
        if (!spec.leadsTarget()) {
            return aim;
        }
        float speed = this.site.pixelsPerTick(this.published.stats().value(TowerStat.PROJECTILE_SPEED)) * kind.speedFactor();
        for (int i = 0; i < PREDICTION_PASSES; i++) {
            int flightTicks = (int) Math.ceil(Math.hypot(aim.x() - this.site.centerX(), aim.y() - this.site.centerY()) / speed);
            aim = target.positionAfter(flightTicks);
        }
        return aim;
    }

    /** Where each shell of a volley lands with Carpet Bombing, centred on the target along the path; empty to aim. */
    List<Optional<Vec2>> laidAlongThePath(EnemyPosition target, VolleySpec volley, int shells) {
        List<Optional<Vec2>> laid = new ArrayList<>();
        if (!volley.alongPath()) {
            for (int i = 0; i < shells; i++) {
                laid.add(Optional.empty());
            }
            return laid;
        }
        double[] offsets = new double[shells];
        for (int i = 0; i < shells; i++) {
            offsets[i] = ((shells - 1) / 2.0 - i) * volley.spacingCells() * this.site.cellPixels();
        }
        List<Path> paths = this.paths.get();
        List<Vec2> points = PathLine.along(paths, target.getX(), target.getY(), offsets);
        Vec2 standing = target.position();
        for (int i = 0; i < shells; i++) {
            laid.add(Optional.of(i < points.size() ? points.get(i) : standing));
        }
        return laid;
    }
}
