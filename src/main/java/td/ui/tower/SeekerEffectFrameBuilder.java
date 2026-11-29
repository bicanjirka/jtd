package td.ui.tower;

import td.path.Vec2;
import td.tower.Tower;
import td.tower.seeker.SeekerTower;
import td.tower.seeker.ShatterMark;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.EffectLook;
import td.ui.render.FlockDraw;
import td.ui.render.FlockLook;
import td.ui.render.IceWakeDraw;
import td.ui.render.LoadedMissile;
import td.ui.render.NestDraw;
import td.ui.render.TracerDraw;
import td.util.ThreadConfined;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

/**
 * Builds what an Aerie shows round itself: the frost an Ice Wake holds, the shards of a shatter, the nest and its
 * missiles, and the birds over it.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class SeekerEffectFrameBuilder {

    /**
     * The nest's ring round an Aerie's top: its radius in cells, so its far half passes above the tip, and how fast it
     * turns on the wall clock, in radians a second, also while the tower idles.
     */
    private static final float NEST_RADIUS_CELLS = 0.30f;
    private static final double NEST_TURN = 0.6;
    private static final int SHATTER_TICKS = MomentLength.BEAT.ticks();
    /** A Shatter throws this many shards, each this long and this thick, in cells. */
    private static final int SHATTER_SHARDS = 10;
    private static final float SHATTER_SHARD_CELLS = 0.18f;
    private static final float SHATTER_STROKE_CELLS = 0.06f;

    private final SharedEffectFrameBuilder frame;
    private final GameWorld world;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    private final double animationSeconds;
    /** How high each Aerie's nest circles over its centre, by that centre, for the missiles that leave and come home. */
    private final Map<Vec2, Float> nestLifts = new LinkedHashMap<>();

    SeekerEffectFrameBuilder(SharedEffectFrameBuilder frame, GameWorld world) {
        this.frame = frame;
        this.world = world;
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
        this.animationSeconds = frame.animationSeconds();
    }

    /**
     * The frost round every enemy an Ice Wake holds, the shards of ice that just burst, the missiles held in the nest,
     * circling the tower's top, and the birds over it while it is quiet; the missile in flight is a projectile.
     */
    void add(Tower tower, SeekerTower seeker) {
        for (Vec2 held : seeker.iceWakes()) {
            this.frame.add(new IceWakeDraw((float) held.x(), (float) held.y(), seeker.iceWakeRadius(), this.scale));
        }
        for (ShatterMark mark : seeker.shatterMarks()) {
            float progress = (this.gameTime - mark.startedAtTick() + (float) this.interpolationAlpha)
                    / SHATTER_TICKS;
            if (progress >= 0f && progress < 1f) {
                this.shatter(mark, progress);
            }
        }
        List<LoadedMissile> missiles = seeker.nestMissiles().stream()
                .map(kind -> ProjectileFrameBuilder.loadedMissileOf(kind.look())).toList();
        int tier = tower.upgradeTree().highestOpenTier(tower, this.world);
        Vec2 top = TowerAnchors.of(TowerSpriteFrameBuilder.kindLookOf(seeker), tier,
                TowerSpriteFrameBuilder.poseOf(seeker)).nestAt(tower.getX(), tower.getY(), this.scale);
        this.nestLifts.put(new Vec2(tower.getX(), tower.getY()), tower.getY() - (float) top.y());
        float lifeSeconds = TowerSpriteFrameBuilder.lifeSeconds(tower, this.animationSeconds);
        if (!missiles.isEmpty()) {
            this.frame.add(new NestDraw((float) top.x(), (float) top.y(), NEST_RADIUS_CELLS * this.scale, missiles,
                    seeker.ringRadians() + lifeSeconds * NEST_TURN,
                    ProjectileFrameBuilder.MISSILE_LENGTH_CELLS * this.scale, seeker.releaseReady()));
        }
        this.flock(tower, seeker, tier, top, lifeSeconds);
    }

    /** The birds over an Aerie: they come once it has been quiet a while and scatter when it fights. */
    private void flock(Tower tower, SeekerTower seeker, int tier, Vec2 top, float lifeSeconds) {
        OptionalInt quiet = seeker.ticksQuiet(this.gameTime);
        if (quiet.isEmpty()) {
            return;
        }
        OptionalInt fighting = seeker.ticksFighting(this.gameTime);
        float alpha = (float) this.interpolationAlpha;
        FlockPresence presence = FlockPresence.of(
                (quiet.getAsInt() + (fighting.isPresent() ? 0f : alpha)) / TickRate.TICKS_PER_SECOND,
                fighting.isPresent(), (fighting.orElse(0) + alpha) / TickRate.TICKS_PER_SECOND);
        if (presence.empty()) {
            return;
        }
        FlockLook look = seeker.secondMissile().map(kind -> switch (kind) {
            case FROST -> FlockLook.TERNS;
            case RUBY -> FlockLook.EMBERS;
            case SHADE -> FlockLook.CROWS;
        }).orElse(FlockLook.TERNS);
        this.frame.add(new FlockDraw(look, TowerLifeArt.birdCount(look, tier), (float) top.x(), (float) top.y(), this.scale, lifeSeconds,
                TowerSpriteFrameBuilder.seedOf(tower), (float) presence.arrived(), (float) presence.leaving()));
    }

    /** Shards of the ice thrown out over every enemy the burst reaches, in the colour of the missile that froze it. */
    private void shatter(ShatterMark mark, float progress) {
        float x = (float) mark.at().x();
        float y = (float) mark.at().y();
        EffectLook ice = MissileArt.lookOf(ProjectileFrameBuilder.loadedMissileOf(mark.kind().look()));
        float head = mark.radius() * (float) Easing.out(progress);
        float tail = Math.max(0f, head - this.scale * SHATTER_SHARD_CELLS);
        for (int i = 0; i < SHATTER_SHARDS; i++) {
            double angle = i * 2 * Math.PI / SHATTER_SHARDS + mark.startedAtTick();
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            this.frame.add(new TracerDraw(ice, EffectLook.FROST, x + cos * tail, y + sin * tail,
                    x + cos * head, y + sin * head, this.scale * SHATTER_STROKE_CELLS, 1f - progress));
        }
    }

    /** How high each Aerie's nest circles over its centre, in pixels, keyed by that centre. */
    Map<Vec2, Float> nestLifts() {
        return Map.copyOf(this.nestLifts);
    }
}
