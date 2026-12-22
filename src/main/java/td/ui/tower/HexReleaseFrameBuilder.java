package td.ui.tower;

import td.enemy.AbilityCast;
import td.enemy.CastFamily;
import td.enemy.EnemyMob;
import td.tower.Tower;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.MomentLength;
import td.ui.render.CasterBoltDraw;
import td.ui.render.EnemyBodyDraw;
import td.world.GameWorld;

import java.util.List;
import java.util.Optional;

/**
 * Builds a caster's strike at the towers as it lands: for as long as its release lasts, a bolt from the caster to each
 * tower in its reach that is blinded. The strike names no tower of its own: it blinds every tower in its reach, so a
 * blinded tower there is one it reached.
 */
final class HexReleaseFrameBuilder {

    private static final int BOLT_TICKS = MomentLength.BEAT.ticks();
    /** The middle of the caster and of a tower above their ground, in body radii and in cells. */
    private static final float CASTER_HEIGHT = 0.8f;
    private static final float TOWER_HEIGHT_CELLS = 0.3f;
    /** How far from those middles a bolt begins and ends, at their outlines, but at most this share of its way each. */
    private static final float CASTER_CLEAR = 0.9f;
    private static final float TOWER_CLEAR_CELLS = 0.26f;
    private static final float MOST_CLEAR = 0.35f;

    private HexReleaseFrameBuilder() {
    }

    /** Each strike at the towers that {@code world}'s enemies released within a bolt's time. */
    static void add(SharedEffectFrameBuilder frame, GameWorld world) {
        List<Tower> towers = world.towers().all();
        for (EnemyMob enemy : world.enemies().getEnemies()) {
            Optional<AbilityCast> last = enemy.accept(mob -> mob.moments().lastAbilityCast());
            if (last.isEmpty() || last.get().family() != CastFamily.HEX) {
                continue;
            }
            AbilityCast cast = last.get();
            int since = frame.gameTime() - cast.tick();
            if (since < 0 || since >= BOLT_TICKS) {
                continue;
            }
            float progress = frame.progressOf(since, BOLT_TICKS);
            EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(enemy, frame.interpolationAlpha());
            for (int i = 0; i < towers.size(); i++) {
                Tower tower = towers.get(i);
                if (tower.isBlinded() && Math.hypot(tower.getX() - body.x(), tower.getY() - body.y()) <= cast.radius()) {
                    frame.add(bolt(body, tower, progress, frame.scale(), cast.tick() * 17 + i));
                }
            }
        }
    }

    private static CasterBoltDraw bolt(EnemyBodyDraw caster, Tower tower, float progress, int scale, int seed) {
        float fromX = caster.x();
        float fromY = caster.y() - caster.scale() * CASTER_HEIGHT;
        float dx = (float) tower.getX() - fromX;
        float dy = (float) tower.getY() - TOWER_HEIGHT_CELLS * scale - fromY;
        float length = Math.max(1f, (float) Math.hypot(dx, dy));
        float begins = Math.min(MOST_CLEAR, caster.scale() * CASTER_CLEAR / length);
        float ends = 1f - Math.min(MOST_CLEAR, TOWER_CLEAR_CELLS * scale / length);
        return new CasterBoltDraw(fromX + dx * begins, fromY + dy * begins, fromX + dx * ends, fromY + dy * ends, progress,
                scale, seed);
    }
}
