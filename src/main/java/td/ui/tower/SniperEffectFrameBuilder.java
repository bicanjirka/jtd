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
import td.tower.sniper.StruckLine;
import td.ui.enemy.EnemyExtents;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.MomentLength;
import td.ui.render.BulletDraw;
import td.ui.render.BulletHitDraw;
import td.ui.render.BulletRound;
import td.ui.render.CasingDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.ExecutionDraw;
import td.ui.render.LaserDraw;
import td.ui.render.MuzzleFlameDraw;
import td.ui.render.ShotLaneDraw;
import td.ui.render.TowerPose;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.List;
import java.util.Optional;

/**
 * Builds what a Sniper shows: its bullets and their last streak, ricochets, an execution, the scope's line where it
 * hunts, may execute, pursues or aims a Long Shot, and the spent casing.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class SniperEffectFrameBuilder {

    /** How far a ricochet's arc bows out, as a share of the hop's length. */
    private static final float HOP_BOW = 0.25f;
    private static final float EXECUTION_TICKS = MomentLength.SHORT.ticks();
    private static final float HIT_TICKS = MomentLength.QUICK.ticks();
    private static final float LANE_TICKS = MomentLength.BEAT.ticks();
    /** How far out the widest footing reaches, with a little air. */
    private static final double FOOTING_CELLS = 0.66;
    private static final float MUZZLE_TICKS = MomentLength.FLICKER.ticks();
    /** The front of its scope, in cells along its aim, and how high against the rifle's top. */
    private static final double LENS_ALONG_CELLS = 0.2;
    private static final double LENS_ABOVE_CELLS = -0.05;
    /** A spent cartridge leaves from a little above the rifle's top. */
    private static final double CASING_ABOVE_CELLS = 0.05;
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

    /** Its bullets and ricochets in flight and where they landed, the fire and the case of each shot, an execution, its sight. */
    void add(Tower tower, SniperTower sniper) {
        int tier = tower.upgradeTree().highestOpenTier(tower, this.world);
        TowerAnchors anchors = SniperPoses.anchorsOf(sniper, tier);
        TowerPose pose = SniperPoses.poseOf(sniper, this.gameTime);
        Rifle rifle = new Rifle(anchors, SniperPoses.braked(tier), pose.recoil() * SniperPoses.kickOf(pose) * anchors.recoil(),
                SniperPoses.headingOf(tower, sniper, this.gameTime, this.interpolationAlpha));
        for (StruckLine line : sniper.recentLines()) {
            float progress = this.since(line.tick()) / LANE_TICKS;
            if (progress < 1f) {
                Vec2 from = this.clearOfFooting(line);
                this.frame.add(new ShotLaneDraw((float) from.x(), (float) from.y(), (float) line.to().x(),
                        (float) line.to().y(), (float) line.width(), progress, this.scale));
            }
        }
        for (Bullet bullet : sniper.bulletsInFlight()) {
            this.shot(tower, rifle, bullet, this.middleOf(bullet.target()), false);
        }
        for (Hop hop : sniper.hopsInFlight()) {
            this.hop(hop, this.middleOf(hop.bullet().target()), false);
        }
        for (ShotTrace trace : sniper.recentShots()) {
            this.landed(tower, rifle, trace);
        }
        for (Execution execution : sniper.recentExecutions()) {
            this.execution(execution);
        }
        this.laser(tower, sniper, anchors);
    }

    /**
     * The rifle as it stands now: where its shots leave it, whether its muzzle is braked, how far back it is thrown, in
     * cells, and where it points.
     */
    private record Rifle(TowerAnchors anchors, boolean braked, double back, double heading) {
    }

    /** Where {@code line}'s ground comes out from under the tower it starts in. */
    private Vec2 clearOfFooting(StruckLine line) {
        double dx = line.to().x() - line.from().x();
        double dy = line.to().y() - line.from().y();
        double share = Math.min(1, FOOTING_CELLS * this.scale / Math.max(1, Math.hypot(dx, dy)));
        return new Vec2(line.from().x() + dx * share, line.from().y() + dy * share);
    }

    /** How many ticks ago {@code tick} was, between the last two ticks. */
    private float since(int tick) {
        return this.gameTime - tick + (float) this.interpolationAlpha;
    }

    /** The middle of {@code enemy}'s body where it is drawn now. */
    private Vec2 middleOf(EnemyMob enemy) {
        DefinedEnemyMob mob = enemy.accept(defined -> defined);
        return middleOf(enemy, this.frame.lerp(mob.appearance().prevX(), mob.getX()),
                this.frame.lerp(mob.appearance().prevY(), mob.getY()));
    }

    private static Vec2 middleOf(EnemyMob enemy, double x, double y) {
        Body body = Body.of(enemy);
        return new Vec2(x, y + body.feet() - body.lift());
    }

    /** A shot that has arrived: what is left of its streak, and what it threw out of the body it struck. */
    private void landed(Tower tower, Rifle rifle, ShotTrace trace) {
        Vec2 at = middleOf(trace.bullet().target(), trace.to().x(), trace.to().y());
        Vec2 from = trace.hop().isPresent()
                ? this.hop(trace.hop().get(), at, trace.critical())
                : this.shot(tower, rifle, trace.bullet(), at, trace.critical());
        float progress = this.since(trace.landedAt()) / HIT_TICKS;
        if (trace.struck() && progress < 1f) {
            this.frame.add(new BulletHitDraw(roundOf(trace.bullet().shot().rounds()), (float) at.x(), (float) at.y(),
                    (float) Math.atan2(at.y() - from.y(), at.x() - from.x()), progress,
                    trace.landedAt() * 31 + (int) at.x(), this.scale));
        }
    }

    /** What a bullet is drawn as: the spell that cast it, else what it is loaded with, else the Fourth Shot, else plain. */
    static BulletRound roundOf(List<TowerTerm> rounds) {
        if (rounds.contains(TowerTerm.LONG_SHOT)) {
            return BulletRound.LONG_SHOT;
        }
        if (rounds.contains(TowerTerm.SNAP_SHOT)) {
            return BulletRound.SNAP_SHOT;
        }
        if (rounds.contains(TowerTerm.HOLLOW_POINT)) {
            return BulletRound.HOLLOW_POINT;
        }
        if (rounds.contains(TowerTerm.SILVER_ROUND)) {
            return BulletRound.SILVER_ROUND;
        }
        return rounds.contains(TowerTerm.FOURTH_SHOT) ? BulletRound.FOURTH_SHOT : BulletRound.PLAIN;
    }

    /** A bullet on its way from the rifle to {@code to} or just landed there, with its shot's fire and case; tells where it left. */
    private Vec2 shot(Tower tower, Rifle rifle, Bullet bullet, Vec2 to, boolean critical) {
        BulletRound round = roundOf(bullet.shot().rounds());
        double heading = Math.atan2(to.y() - tower.getY(), to.x() - tower.getX());
        Vec2 muzzle = rifle.anchors().muzzleAt(tower.getX(), tower.getY(), this.scale, heading);
        float turning = SniperPoses.ticksTurning(round);
        float age = this.since(bullet.firedAt()) - turning;
        if (age < 0f) {
            return muzzle;
        }
        this.streak(round, muzzle, to, 0f, age, bullet.landsAt() - bullet.firedAt() - turning, critical);
        if (age < CASING_TICKS) {
            this.frame.add(new CasingDraw(tower.getX(), tower.getY(), this.scale, (float) heading,
                    (float) (rifle.anchors().top() + CASING_ABOVE_CELLS), age / CASING_TICKS));
        }
        if (age < MUZZLE_TICKS) {
            // The fire stays on the muzzle, which may already be turning to the next enemy.
            double back = rifle.back() * this.scale;
            Vec2 mouth = rifle.anchors().muzzleAt(tower.getX(), tower.getY(), this.scale, rifle.heading());
            this.frame.add(new MuzzleFlameDraw((float) (mouth.x() - Math.cos(rifle.heading()) * back),
                    (float) (mouth.y() - Math.sin(rifle.heading()) * back), (float) rifle.heading(), flameOf(round),
                    rifle.braked(), age / MUZZLE_TICKS, this.scale));
        }
        return muzzle;
    }

    /** How large the fire of {@code round} is against a plain one's. */
    private static float flameOf(BulletRound round) {
        return switch (round) {
            case PLAIN -> 0.65f;
            case SNAP_SHOT -> 1f;
            case FOURTH_SHOT, HOLLOW_POINT, SILVER_ROUND -> 1.15f;
            case LONG_SHOT -> 1.9f;
        };
    }

    /** A ricochet on its arc to {@code to}, or just landed there, drawn as the shot it hopped from; tells where it left. */
    private Vec2 hop(Hop hop, Vec2 to, boolean critical) {
        Vec2 from = middleOf(hop.struck(), hop.from().x(), hop.from().y());
        Bullet bullet = hop.bullet();
        this.streak(roundOf(bullet.shot().rounds()), from, to, HOP_BOW, this.since(bullet.firedAt()),
                bullet.landsAt() - bullet.firedAt(), critical);
        return from;
    }

    private void streak(BulletRound round, Vec2 from, Vec2 to, float bow, float age, float flight, boolean critical) {
        if (age < flight + round.streakTicks()) {
            this.frame.add(new BulletDraw(round, (float) from.x(), (float) from.y(), (float) to.x(), (float) to.y(), bow, age,
                    flight, critical, this.scale));
        }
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
        this.frame.add(new ExecutionDraw((float) execution.at().x(), (float) execution.at().y() + body.feet(),
                body.lift(), this.scale, progress, execution.tick() * 31 + (int) execution.at().x()));
    }

    /**
     * The scope's line from its lens: on the enemy a Long Shot aims at while it does, else on the enemy it pursues
     * while it does, else on the enemy it hunts or a crit would execute, while there is one.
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
        if (SniperPoses.singlesOut(sniper)) {
            Optional<EnemyMob> target = sniper.getCurrentTarget();
            if (target.isPresent()) {
                this.laser(tower, sniper, anchors, target.get(), LaserDraw.Sight.HUNT);
            }
        }
    }

    private void laser(Tower tower, SniperTower sniper, TowerAnchors anchors, EnemyMob target, LaserDraw.Sight sight) {
        double aim = sniper.getTurretAim().radiansAt(this.interpolationAlpha);
        float lensX = (float) (tower.getX() + Math.cos(aim) * LENS_ALONG_CELLS * this.scale);
        float lensY = (float) (tower.getY() + Math.sin(aim) * LENS_ALONG_CELLS * this.scale
                - TowerAnchors.LIFT * (anchors.top() + LENS_ABOVE_CELLS) * this.scale);
        DefinedEnemyMob mob = target.accept(defined -> defined);
        float atX = this.frame.lerp(mob.appearance().prevX(), mob.getX());
        float atY = this.frame.lerp(mob.appearance().prevY(), mob.getY());
        Body body = Body.of(target);
        this.frame.add(new LaserDraw(lensX, lensY, atX, atY + body.feet() - body.lift(), this.scale,
                (float) this.animationSeconds, sight));
    }
}
