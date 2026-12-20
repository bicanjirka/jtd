package td.tower.beacon;

import td.effect.Effect;
import td.enemy.EnemyMob;
import td.tower.TowerHits;
import td.tower.TowerSite;
import td.tower.TurretAim;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.List;
import java.util.Optional;

/**
 * The Spotlight's hold on one enemy in a Beacon's light, and where it turns the lantern's lit side: toward the enemy it
 * holds, else it stays as it last faced.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class BeaconSpotlight {

    /** The lit side starts facing the viewer, down the board, so that its pick's lamp shows before it holds anything. */
    private static final double TOWARD_VIEWER = Math.PI / 2;
    /** The lit side turns to what it holds quickly, but never in a jump. */
    private static final double TURN_RADIANS_PER_TICK = 2 * Math.PI / TickRate.TICKS_PER_SECOND;

    private final TowerSite site;
    private final TowerHits hits;
    private final int lingerTicks;
    private final TurretAim lantern;

    /** For the light on {@code site}, whose Priority lasts {@code lingerTicks} once an enemy leaves it. */
    BeaconSpotlight(TowerSite site, TowerHits hits, int lingerTicks) {
        this.site = site;
        this.hits = hits;
        this.lingerTicks = lingerTicks;
        this.lantern = new TurretAim(TURN_RADIANS_PER_TICK, TOWARD_VIEWER);
    }

    /**
     * Whom {@code spotlight} holds this tick among {@code inside}: {@code held} while it lives and stays in the light,
     * else the one it picks, with Priority; and the lit side turns toward it.
     */
    Optional<EnemyMob> hold(Spotlight spotlight, Optional<EnemyMob> held, List<EnemyMob> inside) {
        if (!spotlight.isActive()) {
            this.lantern.hold();
            return Optional.empty();
        }
        Optional<EnemyMob> keep = held.filter(enemy -> !enemy.isDead() && inside.contains(enemy));
        Optional<EnemyMob> next = keep.or(() -> spotlight.selector(this.site.cellPixels()).selectFrom(inside));
        next.ifPresentOrElse(enemy -> {
            this.hits.apply(enemy, sink -> Effect.priority(this.lingerTicks, sink));
            this.lantern.tick(Math.atan2(enemy.getY() - this.site.centerY(), enemy.getX() - this.site.centerX()));
        }, this.lantern::hold);
        return next;
    }

    /** A tick with nothing held: the lit side stays as it faces. */
    void rest() {
        this.lantern.hold();
    }

    /** Where the lit side faces between the last two ticks. */
    double radiansAt(double interpolationAlpha) {
        return this.lantern.radiansAt(interpolationAlpha);
    }
}
