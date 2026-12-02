package td.ui.tower;

import td.enemy.AbilityCast;
import td.enemy.CastFamily;
import td.enemy.EnemyMob;
import td.tower.Tower;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.MomentLength;
import td.ui.render.EffectLook;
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
    /** Where a bolt leaves the caster and meets a tower, above their ground, in body radii and in cells. */
    private static final float CASTER_HEIGHT = 0.8f;
    private static final float TOWER_HEIGHT_CELLS = 0.35f;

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
            float alpha = 1f - frame.progressOf(since, BOLT_TICKS);
            EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(enemy, frame.interpolationAlpha());
            float fromY = body.y() - body.scale() * CASTER_HEIGHT;
            for (int i = 0; i < towers.size(); i++) {
                Tower tower = towers.get(i);
                if (tower.isBlinded() && Math.hypot(tower.getX() - body.x(), tower.getY() - body.y()) <= cast.radius()) {
                    BurstImpactEffectFrameBuilder.lightning(frame, EffectLook.HEX_BOLT, body.x(), fromY,
                            (float) tower.getX(), (float) tower.getY() - TOWER_HEIGHT_CELLS * frame.scale(),
                            cast.tick() + i, Math.max(0f, alpha));
                }
            }
        }
    }
}
