package td.ui.tower;

import td.damage.AttackOrigin;
import td.enemy.CastFamily;
import td.enemy.CastWindUp;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.MobGrudge;
import td.stat.TowerFreeze;
import td.tower.Tower;
import td.ui.paint.MomentLength;
import td.ui.render.BlizzardDraw;
import td.ui.render.FrostTrailDraw;
import td.ui.render.TowerIceDraw;
import td.world.GameWorld;

import java.util.List;
import java.util.Optional;

/**
 * Builds the cold enemies lay on towers: frost creeping over the ground to each tower a breath will freeze, the ice round
 * each frozen tower until it falls off, and the blizzard that freezes all of them round its caster.
 */
final class FrostFrameBuilder {

    private static final int THAW_TICKS = MomentLength.SHORT.ticks();
    private static final int TRAIL_FADE_TICKS = MomentLength.LONG.ticks();
    private static final int BLIZZARD_FADE_TICKS = MomentLength.LONG.ticks();

    private final SharedEffectFrameBuilder frame;
    private final GameWorld world;

    private FrostFrameBuilder(SharedEffectFrameBuilder frame, GameWorld world) {
        this.frame = frame;
        this.world = world;
    }

    static void add(SharedEffectFrameBuilder frame, GameWorld world) {
        FrostFrameBuilder frost = new FrostFrameBuilder(frame, world);
        for (EnemyMob enemy : world.enemies().getEnemies()) {
            Optional<CastWindUp> cast = enemy.accept(mob -> mob.moments().casting().windUp());
            if (cast.isPresent() && cast.get().family() == CastFamily.FROST) {
                frost.creep(enemy.accept(mob -> mob), cast.get().fill());
            }
        }
        for (TowerFreeze freeze : world.towerFreezes().around()) {
            frost.blizzard(freeze);
        }
        List<Tower> towers = world.towers().all();
        for (int i = 0; i < towers.size(); i++) {
            frost.ice(towers.get(i));
        }
    }

    /** The frost {@code mob}'s breath sends to each tower it will freeze, {@code fill} of the way there. */
    private void creep(DefinedEnemyMob mob, float fill) {
        Optional<MobGrudge> grudge = mob.appearance().mechanic(MobGrudge.class);
        if (grudge.isEmpty()) {
            return;
        }
        for (AttackOrigin picked : grudge.get().next(mob)) {
            for (Tower tower : this.world.towers().all()) {
                if (tower.origin() == picked) {
                    this.frame.addAt(FrostTrailDraw.creeping((float) mob.getX(), (float) mob.getY(), (float) tower.getX(),
                            (float) tower.getY(), fill), (float) mob.getY());
                }
            }
        }
    }

    private void blizzard(TowerFreeze freeze) {
        float over = this.since(freeze.until()) / BLIZZARD_FADE_TICKS;
        if (over >= 1f) {
            return;
        }
        float x = (float) freeze.x();
        float y = (float) freeze.y();
        float front = TowerFrost.front(this.world, freeze, this.frame.gameTime());
        if (front <= 0f) {
            this.frame.addAt(BlizzardDraw.threatening(x, y, freeze.reach(),
                    TowerFrost.gathered(this.world, freeze, this.frame.gameTime())), y);
            return;
        }
        BlizzardDraw snow = new BlizzardDraw(x, y, freeze.reach(), front, Math.min(1f, 1f - over),
                (float) (this.frame.animationSeconds() % 3600.0), BlizzardDraw.Layer.SNOW);
        this.frame.addAt(snow, y);
        this.frame.addAt(snow.as(BlizzardDraw.Layer.WIND), y);
    }

    /** The ice round {@code tower}, or falling off it, and the frost of the breath that laid it fading. */
    private void ice(Tower tower) {
        Optional<TowerFreeze> last = this.world.towerFreezes().lastOn(tower.origin(), tower.getX(), tower.getY());
        if (last.isEmpty() || last.get().make() != TowerFreeze.Make.ICE) {
            return;
        }
        TowerFreeze freeze = last.get();
        float x = (float) tower.getX();
        float y = (float) tower.getY();
        int seed = TowerSpriteFrameBuilder.seedOf(tower);
        float grown = TowerFrost.grown(this.world, tower, this.frame.gameTime(), this.frame.interpolationAlpha());
        float over = this.since(freeze.until()) / THAW_TICKS;
        if (grown > 0f && over < 0f) {
            float left = grown < 1f ? 0f : Math.clamp(-this.since(freeze.until()) / (freeze.until() - freeze.from()), 0f, 1f);
            this.frame.addAt(TowerIceDraw.holding(x, y, seed, grown, left), y);
        } else if (over >= 0f && over < 1f) {
            this.frame.addAt(TowerIceDraw.falling(x, y, seed, over), y);
        }
        float laid = this.since(freeze.from()) / TRAIL_FADE_TICKS;
        if (freeze.reach() <= 0f && laid >= 0f && laid < 1f) {
            this.frame.addAt(FrostTrailDraw.creeping((float) freeze.x(), (float) freeze.y(), x, y, 1f).fadedTo(1f - laid), y);
        }
    }

    /** How many ticks ago {@code tick} was, the frame's share of the next one with them. */
    private float since(int tick) {
        return this.frame.progressOf(this.frame.gameTime() - tick, 1);
    }
}
