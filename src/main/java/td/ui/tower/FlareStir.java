package td.ui.tower;

import td.enemy.EnemyMob;
import td.enemy.MobMoments;
import td.zone.Zone;
import td.zone.ZoneKind;

/**
 * How much the enemies on a flare's ground stir it, so it burns up for what it reveals and lies still for nobody. It
 * rises and falls with how deep the deepest of them stands, and dies down after one that falls there.
 */
record FlareStir(EnemyMob[] enemies, int gameTime, double interpolationAlpha) {

    /** How far inside the edge an enemy stirs it fully, in cells. */
    private static final double EDGE_CELLS = 0.3;
    /** No longer than the shortest time a body still lies on the board, or the light would stop short. */
    private static final int DIES_DOWN_TICKS = 6;

    /** From 0, at rest, to 1; always 0 for what is no flare. */
    float of(Zone zone) {
        double most = 0;
        if (zone.kind() == ZoneKind.FLARE) {
            for (EnemyMob enemy : this.enemies) {
                most = Math.max(most, this.by(enemy, zone));
            }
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
