package td.ui.tower;

import td.enemy.EnemyMob;
import td.enemy.MobMoments;
import td.tower.Tower;
import td.zone.Zone;

import java.util.List;

/**
 * How much those a zone works on stir it, so what stands on it moves for them and lies still for nobody. Under an enemy
 * it rises and falls with how deep the deepest of them stands, and dies down after one that falls there. A field that
 * works on towers is stirred by any it reaches.
 */
record ZoneStir(EnemyMob[] enemies, List<Tower> towers, int gameTime, double interpolationAlpha) {

    /** How far inside the edge an enemy stirs it fully, in cells. */
    private static final double EDGE_CELLS = 0.3;
    /** No longer than the shortest time a body still lies on the board, or the light would stop short. */
    private static final int DIES_DOWN_TICKS = 6;

    /** From 0, at rest, to 1; always 0 for what moves on its own or never. */
    float of(Zone zone) {
        return switch (zone.kind()) {
            case FLARE, HEALING_GROUND, HARDENING_GROUND, HASTE_GROUND -> this.byEnemies(zone);
            case BLINDING_FIELD, JAMMING_FIELD -> this.byTowers(zone);
            case BURNING_GROUND, TAR, FROST_GROUND, FALLOUT, RAIN, WARD_MINE, PARCEL -> 0f;
        };
    }

    private float byTowers(Zone zone) {
        for (int i = 0; i < this.towers.size(); i++) {
            Tower tower = this.towers.get(i);
            if (Math.hypot(tower.getX() - zone.x(), tower.getY() - zone.y()) <= zone.radius()) {
                return 1f;
            }
        }
        return 0f;
    }

    private float byEnemies(Zone zone) {
        double most = 0;
        for (EnemyMob enemy : this.enemies) {
            most = Math.max(most, this.by(enemy, zone));
        }
        return (float) most;
    }

    private double by(EnemyMob enemy, Zone zone) {
        if (enemy.isHidden()) {
            return 0;
        }
        return enemy.accept(mob -> {
            int fallenFor = mob.isDead() ? mob.moments().ticksSince(MobMoments.Moment.DEATH, this.gameTime).orElse(DIES_DOWN_TICKS) : 0;
            double left = mob.isDead() ? Math.max(0, 1 - (fallenFor + this.interpolationAlpha) / DIES_DOWN_TICKS) : 1;
            double stands = mob.isDead() ? 1 : this.interpolationAlpha;
            double x = mob.appearance().prevX() + (mob.getX() - mob.appearance().prevX()) * stands;
            double y = mob.appearance().prevY() + (mob.getY() - mob.appearance().prevY()) * stands;
            double deep = (zone.radius() - Math.hypot(x - zone.x(), y - zone.y())) / (EDGE_CELLS * mob.cellSize());
            return Math.clamp(deep, 0, 1) * left;
        });
    }
}
