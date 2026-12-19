package td.ui.tower;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.path.Vec2;
import td.tower.Tower;
import td.tower.TowerTerm;
import td.tower.sniper.Bullet;
import td.tower.sniper.Execution;
import td.tower.sniper.Hop;
import td.tower.sniper.ShotTrace;
import td.tower.sniper.SniperTower;
import td.ui.enemy.EnemyExtents;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.MomentLength;
import td.ui.render.BulletDraw;
import td.ui.render.BulletRound;
import td.ui.render.CasingDraw;
import td.ui.render.EmbersDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.ExecutionDraw;
import td.ui.render.LaserDraw;
import td.ui.render.PlacedDraw;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Builds what a Sniper shows: its bullets and their last streak, ricochets, an execution, the scope's line where it
 * hunts, pursues or aims a Long Shot, the spent casing and Frenzy's embers.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class SniperEffectFrameBuilder {

    /** How long the streak a bullet leaves stays drawn once it has arrived: far less than a reload. */
    private static final float TRACER_FADE_TICKS = MomentLength.BLINK.ticks();
    /** How far a ricochet's arc bows out, as a share of the hop's length. */
    private static final float HOP_BOW = 0.25f;
    private static final float EXECUTION_TICKS = MomentLength.BEAT.ticks();
    /** The hunting scope's lens on the head, in cells along and across its aim, and how high against the rifle's top. */
    private static final double LENS_ALONG_CELLS = 0.06;
    private static final double LENS_ACROSS_CELLS = 0.15;
    private static final double LENS_ABOVE_CELLS = -0.1;
    /** A spent cartridge leaves from a little above the rifle's top; embers from a little above the turret's. */
    private static final double CASING_ABOVE_CELLS = 0.05;
    private static final double EMBERS_ABOVE_CELLS = 0.06;
    /** A spent cartridge flies for this long. */
    private static final int CASING_TICKS = MomentLength.SHORT.ticks();

    private final SharedEffectFrameBuilder frame;
    private final GameWorld world;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    private final double animationSeconds;

    SniperEffectFrameBuilder(SharedEffectFrameBuilder frame, GameWorld world) {
        this.frame = frame;
        this.world = world;
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
        this.animationSeconds = frame.animationSeconds();
    }

    /**
     * Each bullet as a streak flying from the muzzle to its enemy, white at its head, and the streak the last one left,
     * fading fast; each ricochet as a green streak on an arc from enemy to enemy; and an execution as a ring that
     * bursts into shards.
     */
    void add(Tower tower, SniperTower sniper) {
        int tier = tower.upgradeTree().highestOpenTier(tower, this.world);
        TowerAnchors anchors = SniperPoses.anchorsOf(sniper, tier);
        for (Bullet bullet : sniper.bulletsInFlight()) {
            this.tracer(tower, anchors, (float) bullet.target().getX(), (float) bullet.target().getY(),
                    this.flown(bullet), bullet.sureCrit(), bullet.shot().rounds(), 1f);
        }
        Optional<ShotTrace> shot = sniper.lastShot();
        if (shot.isPresent()) {
            ShotTrace trace = shot.get();
            float age = (this.gameTime - trace.landedAt() + (float) this.interpolationAlpha) / TRACER_FADE_TICKS;
            if (age < 1f) {
                this.tracer(tower, anchors, trace.toX(), trace.toY(), 1f, trace.critical(), trace.shot().rounds(), 1f - age);
            }
        }
        for (Hop hop : sniper.hopsInFlight()) {
            this.hop(hop, this.flown(hop.bullet()));
        }
        if (sniper.lastExecution().isPresent()) {
            this.execution(sniper.lastExecution().get());
        }
        this.laser(tower, sniper, anchors);
        this.casing(tower, sniper, anchors);
        if (sniper.tells().frenzied()) {
            this.frame.add(new EmbersDraw(tower.getX(), (float) (tower.getY() - TowerAnchors.LIFT
                    * (anchors.top() + EMBERS_ABOVE_CELLS) * this.scale), this.scale, this.frame.tickSeconds(),
                    TowerSpriteFrameBuilder.seedOf(tower),
                    this.frame.windOver(tower)));
        }
    }

    /** The cartridge its last shot threw from the breech. */
    private void casing(Tower tower, SniperTower sniper, TowerAnchors anchors) {
        OptionalInt since = sniper.ticksSinceFired(this.gameTime, CASING_TICKS);
        if (since.isEmpty()) {
            return;
        }
        this.frame.add(new CasingDraw(tower.getX(), tower.getY(), this.scale,
                (float) sniper.getTurretAim().radiansAt(this.interpolationAlpha),
                (float) (anchors.top() + CASING_ABOVE_CELLS), this.frame.progressOf(since.getAsInt(), CASING_TICKS)));
    }

    /** How far {@code bullet} has flown, 0..1. */
    private float flown(Bullet bullet) {
        return Math.min(1f, (this.gameTime - bullet.firedAt() + (float) this.interpolationAlpha)
                / (bullet.landsAt() - bullet.firedAt()));
    }

    /**
     * What a bullet is drawn as: the spell that cast it, else its round, else a crit (one known in flight, or a trace
     * that landed), else plain.
     */
    static BulletRound roundOf(List<TowerTerm> rounds, boolean critical) {
        if (rounds.contains(TowerTerm.LONG_SHOT)) {
            return BulletRound.LONG_SHOT;
        }
        if (rounds.contains(TowerTerm.SNAP_SHOT)) {
            return BulletRound.SNAP_SHOT;
        }
        if (rounds.contains(TowerTerm.FOURTH_SHOT)) {
            return BulletRound.FOURTH_SHOT;
        }
        if (rounds.contains(TowerTerm.HOLLOW_POINT)) {
            return BulletRound.HOLLOW_POINT;
        }
        if (rounds.contains(TowerTerm.SILVER_ROUND)) {
            return BulletRound.SILVER_ROUND;
        }
        return critical ? BulletRound.CRIT : BulletRound.PLAIN;
    }

    /** A bullet {@code flown} of the way from the Sniper's muzzle to {@code toX, toY}. */
    private void tracer(Tower tower, TowerAnchors anchors, float toX, float toY, float flown, boolean critical,
                        List<TowerTerm> rounds, float alpha) {
        double heading = Math.atan2(toY - tower.getY(), toX - tower.getX());
        Vec2 muzzle = anchors.muzzleAt(tower.getX(), tower.getY(), this.scale, heading);
        this.frame.add(new BulletDraw(roundOf(rounds, critical), (float) muzzle.x(), (float) muzzle.y(), toX, toY, 0f, flown,
                alpha,
                this.scale, this.frame.tickSeconds()));
    }

    /**
     * A ricochet {@code flown} of the way along its arc, which bows out to one side of the straight line, drawn as the
     * shot it hopped from; a ricochet follows a crit, so a plain shot hops as one.
     */
    private void hop(Hop hop, float flown) {
        this.frame.add(new BulletDraw(roundOf(hop.bullet().shot().rounds(), true), (float) hop.from().x(), (float) hop.from().y(),
                (float) hop.bullet().target().getX(), (float) hop.bullet().target().getY(), HOP_BOW, flown, 1f,
                this.scale, this.frame.tickSeconds()));
    }

    /**
     * Where {@code enemy}'s body stands round its point: {@code feet} is how far below its point its ground is,
     * {@code lift} how far above its feet the middle of its art is, in pixels.
     */
    private record Body(float feet, float lift) {

        static Body of(EnemyMob enemy) {
            EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(enemy, 1.0);
            float feet = EnemyExtents.of(body.look(), body.rank()).feet() * enemy.getBodyScale();
            return new Body(feet, feet + EnemyExtents.of(body.look(), body.rank()).centre() * enemy.getBodyScale());
        }
    }

    /** The headsman's cut on the enemy an execution killed. */
    private void execution(Execution execution) {
        float progress = (this.gameTime - execution.tick() + (float) this.interpolationAlpha) / EXECUTION_TICKS;
        if (progress >= 1f) {
            return;
        }
        Body body = Body.of(execution.enemy());
        this.frame.addAt(new ExecutionDraw((float) execution.at().x(), (float) execution.at().y() + body.feet(),
                body.lift(), this.scale, progress, execution.tick()), PlacedDraw.rowOf((float) execution.enemy().getY(), execution.enemy().getBodyScale()));
    }

    /**
     * The scope's line from its lens: on the enemy a Long Shot aims at while it does, else on the enemy it pursues
     * while it does, else on the enemy it singles out while it does.
     */
    private void laser(Tower tower, SniperTower sniper, TowerAnchors anchors) {
        Optional<EnemyMob> aimed = sniper.longShotAim();
        if (aimed.isPresent()) {
            this.laser(tower, sniper, anchors, aimed.get(), LaserDraw.Sight.LONG_SHOT);
            return;
        }
        Optional<EnemyMob> pursued = sniper.pursued();
        if (pursued.isPresent()) {
            this.laser(tower, sniper, anchors, pursued.get(), LaserDraw.Sight.PURSUIT);
            return;
        }
        if (sniper.tells().huntsItsTarget()) {
            Optional<EnemyMob> target = sniper.getCurrentTarget();
            if (target.isPresent()) {
                this.laser(tower, sniper, anchors, target.get(), LaserDraw.Sight.HUNT);
            }
        }
    }

    private void laser(Tower tower, SniperTower sniper, TowerAnchors anchors, EnemyMob target, LaserDraw.Sight sight) {
        double aim = sniper.getTurretAim().radiansAt(this.interpolationAlpha);
        float lensX = (float) (tower.getX()
                + (Math.cos(aim) * LENS_ALONG_CELLS - Math.sin(aim) * LENS_ACROSS_CELLS) * this.scale);
        float lensY = (float) (tower.getY()
                + (Math.sin(aim) * LENS_ALONG_CELLS + Math.cos(aim) * LENS_ACROSS_CELLS) * this.scale
                - TowerAnchors.LIFT * (anchors.top() + LENS_ABOVE_CELLS) * this.scale);
        DefinedEnemyMob mob = target.accept(defined -> defined);
        float atX = this.frame.lerp(mob.appearance().prevX(), mob.getX());
        float atY = this.frame.lerp(mob.appearance().prevY(), mob.getY());
        Body body = Body.of(target);
        this.frame.add(new LaserDraw(lensX, lensY, atX, atY + body.feet() - body.lift(), this.scale,
                (float) this.animationSeconds, sight));
    }
}
