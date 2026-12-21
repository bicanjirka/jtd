package td.ui.tower;

import td.path.Vec2;
import td.tower.ShotFlight;
import td.tower.Tower;
import td.tower.burst.Bolt;
import td.tower.burst.BoltKind;
import td.tower.burst.BurstTower;
import td.tower.burst.Curse;
import td.tower.burst.HexHold;
import td.tower.burst.Passive;
import td.tower.burst.Stone;
import td.tower.burst.StormCloud;
import td.tower.burst.Wisp;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.CurseDraw;
import td.ui.render.EffectLook;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.FlightTrail;
import td.ui.render.HexGlyph;
import td.ui.render.RingDraw;
import td.ui.render.SpellOrbDraw;
import td.ui.render.SpellOrbLook;
import td.ui.render.StoneDraw;
import td.ui.render.StormCloudDraw;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.DoubleFunction;

/**
 * Builds what a Burst shows: its stones and a fork's spells in flight, its curses, sparks and souls, then what landed
 * through its impacts. A fork's spell is no lob: it leaves its tower's crown ({@link TowerAnchors}) on a near-flat line,
 * and a curse floats over the heads it passes; both trail a {@code FlightTrail} and are painted by {@link SpellShotArt}.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class BurstEffectFrameBuilder {

    /** A fork's spell: its head's radius, and how high its flight bows, in cells. */
    private static final float ORB_CELLS = 0.14f;
    private static final float ORB_BOW_CELLS = 0.18f;
    /** A curse: its head's radius, and how high it floats over the enemies it passes, in cells. */
    private static final float CURSE_CELLS = 0.135f;
    private static final float CURSE_HOVER_CELLS = 0.6f;
    /** A spell's or a curse's tail: how long it is in cells, and how many points it bends at. */
    private static final float SPELL_TRAIL_CELLS = 1.2f;
    private static final int SPELL_TRAIL_POINTS = 8;
    /** How much of its tail a shot has lost as it lands, and from what share of its way on. */
    private static final double TAIL_BURNS_OFF = 0.55;
    private static final double TAIL_BURNS_OFF_FROM = 0.65;
    /** A spark or soul flying home: its head's radius, its tail's length, and how high it leaves its enemy, in cells. */
    private static final float WISP_CELLS = 0.045f;
    private static final float WISP_TRAIL_CELLS = 0.55f;
    private static final float WISP_RISE_CELLS = 0.35f;
    /** How many turns a thrown stone tumbles over its flight. */
    private static final float STONE_TUMBLES = 1.5f;
    /** The Burst's thrown stone is drawn at this share of a lobbed shot's size, its shadow with it. */
    private static final float STONE_SIZE = 0.8f;
    /** A Storm Cloud fades in and out over this many ticks; the ring of the ground it strikes shows this strong. */
    private static final float CLOUD_FADE_TICKS = MomentLength.BEAT.ticks();
    private static final float CLOUD_RING_ALPHA = 0.6f;
    /** A Shockwave's ring runs out to its reach in this many ticks, this strong at first. */
    private static final float SHOCK_RING_TICKS = MomentLength.SHORT.ticks();
    private static final float SHOCK_RING_ALPHA = 0.7f;
    /** A bolt lights its cloud beneath for this many ticks. */
    private static final float CLOUD_LIT_TICKS = MomentLength.QUICK.ticks();
    private final SharedEffectFrameBuilder frame;
    private final GameWorld world;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    private final double animationSeconds;
    private final BurstImpactEffectFrameBuilder impacts;
    private final HexEffectFrameBuilder hexes;

    BurstEffectFrameBuilder(SharedEffectFrameBuilder frame, GameWorld world, EnemyFrameBuilder.HexMarks hexMarks) {
        this.frame = frame;
        this.world = world;
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
        this.animationSeconds = frame.animationSeconds();
        this.impacts = new BurstImpactEffectFrameBuilder(frame);
        this.hexes = new HexEffectFrameBuilder(frame, hexMarks);
    }

    /**
     * Each stone on its lob with its shadow under it, or a fork's spell flying almost straight off its crown; each
     * blast as a detonation that spreads as a ring to its edge and darkens as it grows, or a fork's impact; each bolt
     * that struck as jagged lightning, a Thunderstrike as one great bolt from the sky, and the enemy it hit shocked;
     * each curse as its rune flying to its enemy, and each spark and soul flying home onto its crown.
     */
    void add(Tower tower, BurstTower burst) {
        int tier = tower.upgradeTree().highestOpenTier(tower, this.world);
        Optional<SpellOrbLook> orb = orbOf(burst.fork());
        for (Stone stone : burst.scene().stonesInFlight()) {
            if (orb.isPresent()) {
                // An orb carrying an Arc shows it: where it lands, lightning leaps on.
                SpellOrbLook look = stone.charged() && orb.get() == SpellOrbLook.BALL_LIGHTNING
                        ? SpellOrbLook.ARCING_BALL_LIGHTNING : orb.get();
                this.spellOrb(tower, burst, tier, stone, look);
            } else {
                this.stone(tower, burst, tier, stone);
            }
        }
        for (Curse curse : burst.scene().cursesInFlight()) {
            this.curse(tower, burst, tier, curse);
        }
        for (Wisp wisp : burst.scene().wispsInFlight()) {
            this.wisp(tower, burst, tier, wisp);
        }
        this.impacts.add(burst);
        if (burst.fork() == BurstTower.Fork.HEXER) {
            this.hexes.add(burst);
        }
        List<Bolt> bolts = burst.scene().recentBolts();
        List<StormCloud> clouds = burst.scene().cloudsOverhead();
        for (int i = 0; i < clouds.size(); i++) {
            this.cloud(clouds.get(i), i, bolts);
        }
        for (int i = 0; i < bolts.size(); i++) {
            this.impacts.bolt(bolts.get(i), i, this.crownHeight(tower, burst, tier));
        }
        this.shockwave(tower, bolts);
    }

    /**
     * A Storm Cloud over the enemy it follows, between the last two ticks, or where it stays, fading in as it forms and
     * out as it goes, lit beneath by a bolt it just let go, and the ground its bolts reach as a ring under it.
     */
    private void cloud(StormCloud cloud, int order, List<Bolt> bolts) {
        float x = (float) cloud.at().x();
        float y = (float) cloud.at().y();
        if (cloud.over().isPresent() && !cloud.over().get().isDead()) {
            EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(cloud.over().get(), this.interpolationAlpha);
            x = body.x();
            y = body.y();
        }
        double now = this.gameTime + this.interpolationAlpha;
        float formed = (float) Math.clamp((now - cloud.formedAt()) / CLOUD_FADE_TICKS, 0, 1);
        float left = (float) Math.clamp((cloud.endsAt() - now) / CLOUD_FADE_TICKS, 0, 1);
        float lit = 0f;
        for (Bolt bolt : bolts) {
            if (bolt.kind() == BoltKind.CLOUD && Math.hypot(bolt.from().x() - cloud.at().x(), bolt.from().y() - cloud.at().y()) < this.scale) {
                lit = Math.max(lit, 1f - (float) ((now - bolt.tick()) / CLOUD_LIT_TICKS));
            }
        }
        this.frame.addAt(new StormCloudDraw(x, y, formed, left, Math.clamp(lit, 0f, 1f), this.scale,
                cloud.formedAt() * 13 + order), y);
        this.frame.add(new RingDraw(EffectLook.STORM_BLAST, x, y, cloud.radius(), CLOUD_RING_ALPHA * Math.min(formed, left)));
    }

    /** A Shockwave's ring running out over the ground from the coil to its reach as its bolts strike. */
    private void shockwave(Tower tower, List<Bolt> bolts) {
        int latest = Integer.MIN_VALUE;
        for (Bolt bolt : bolts) {
            if (bolt.kind() == BoltKind.SHOCKWAVE) {
                latest = Math.max(latest, bolt.tick());
            }
        }
        double now = this.gameTime + this.interpolationAlpha;
        float progress = (float) ((now - latest) / SHOCK_RING_TICKS);
        if (latest > Integer.MIN_VALUE && progress < 1f) {
            float out = (float) Easing.out(progress);
            this.frame.add(new RingDraw(EffectLook.STORM_BLAST, tower.getX(), tower.getY(), tower.getRangeReal() * out,
                    SHOCK_RING_ALPHA * (1 - progress)));
        }
    }

    /** The hexes laid with no Hexer behind them, shown as a Hexer's are. */
    void addTowerless(List<HexHold> holds) {
        this.hexes.addTowerless(holds);
    }

    /** Each hexed enemy's aura, one for all the Hexers holding hexes on it. */
    void finish() {
        this.hexes.finish();
    }

    /** What a fork throws in place of a stone; the bare Burst throws stones. */
    private static Optional<SpellOrbLook> orbOf(BurstTower.Fork fork) {
        return switch (fork) {
            case NONE -> Optional.empty();
            case STORMCALLER -> Optional.of(SpellOrbLook.BALL_LIGHTNING);
            case HEXER -> Optional.of(SpellOrbLook.ARCANE_ORB);
        };
    }

    /** The point {@code share} of the way from {@code from} to {@code to}. */
    private static Vec2 along(Vec2 from, Vec2 to, double share) {
        return new Vec2(from.x() + (to.x() - from.x()) * share, from.y() + (to.y() - from.y()) * share);
    }

    /** How high a spell is over the ground {@code share} of its way: from its launch onto its landing, bowing a little. */
    private float orbLift(float launch, double share) {
        return (float) (launch * (1 - share) + ORB_BOW_CELLS * this.scale * 4 * share * (1 - share));
    }

    /**
     * A fork's spell over its point on the ground, leaving the crown of its tower and flying almost straight to where
     * its stone would land, its tail bending with it.
     */
    private void spellOrb(Tower tower, BurstTower burst, int tier, Stone stone, SpellOrbLook look) {
        double flown = this.flown(stone.flight());
        Vec2 from = new Vec2(tower.getX(), tower.getY());
        float launch = this.crownHeight(tower, burst, tier);
        Vec2 at = along(from, stone.to(), flown);
        double length = Math.hypot(stone.to().x() - from.x(), stone.to().y() - from.y());
        FlightTrail trail = this.tail(stone.flight(), SPELL_TRAIL_CELLS, length, flown, share -> {
            Vec2 point = along(from, stone.to(), share);
            return new Vec2(point.x(), point.y() - this.orbLift(launch, share));
        });
        this.frame.addAt(new SpellOrbDraw(look, (float) at.x(), (float) at.y(), this.orbLift(launch, flown),
                ORB_CELLS * this.scale, trail), (float) at.y());
    }

    /** How high over its centre on the ground a tower's crowning ball is, in pixels. */
    private float crownHeight(Tower tower, BurstTower burst, int tier) {
        return tower.getY() - (float) BurstPoses.anchorsOf(burst, tier)
                .crownAt(tower.getX(), tower.getY(), this.scale).y();
    }

    /**
     * The tail {@code cells} long behind a shot {@code flown} of a way {@code length} pixels long, each point where {@code at} puts that share
     * of the way; never longer than the way flown.
     */
    private FlightTrail tail(ShotFlight flight, float cells, double length, double flown, DoubleFunction<Vec2> at) {
        double whole = length > 0 ? cells * this.scale / length : 1;
        double reach = Math.min(flown / whole, 1 - TAIL_BURNS_OFF * Easing.inOut(TAIL_BURNS_OFF_FROM, 1, flown));
        List<FlightTrail.Point> points = new ArrayList<>(SPELL_TRAIL_POINTS);
        for (int i = 0; i < SPELL_TRAIL_POINTS; i++) {
            double back = reach * i / (SPELL_TRAIL_POINTS - 1);
            Vec2 point = at.apply(flown - back * whole);
            points.add(new FlightTrail.Point(point.x(), point.y(), back));
        }
        return new FlightTrail(List.copyOf(points), flown / whole, reach, flight.firedAt());
    }

    /**
     * A curse as its rune flying to the enemy it curses, floating over the heads it passes: a cast leaves the crown of
     * its tower, one that forked or jumped leaves from where it was.
     */
    private void curse(Tower tower, BurstTower burst, int tier, Curse curse) {
        Optional<HexGlyph> rune = HexRunes.runeFor(curse.kind());
        if (rune.isEmpty()) {
            return;
        }
        HexGlyph glyph = rune.get();
        double flown = this.flown(curse.flight());
        Vec2 from = curse.from();
        Vec2 to = curse.target().position();
        float hover = CURSE_HOVER_CELLS * this.scale;
        boolean cast = Math.hypot(from.x() - tower.getX(), from.y() - tower.getY()) < 1;
        float launch = cast ? this.crownHeight(tower, burst, tier) : hover;
        DoubleFunction<Vec2> at = share -> {
            Vec2 point = along(from, to, share);
            return new Vec2(point.x(), point.y() - (launch * (1 - share) + hover * share));
        };
        Vec2 head = at.apply(flown);
        FlightTrail trail = this.tail(curse.flight(), SPELL_TRAIL_CELLS, Math.hypot(to.x() - from.x(), to.y() - from.y()), flown, at);
        this.frame.addAt(new CurseDraw(glyph, (float) head.x(), (float) head.y(), CURSE_CELLS * this.scale,
                trail, (float) this.animationSeconds), (float) head.y());
    }

    /** How far along its way something flying is now, between the last two ticks. */
    private double flown(ShotFlight flight) {
        double now = this.gameTime + this.interpolationAlpha;
        return Math.clamp((now - flight.firedAt()) / Math.max(1, flight.landsAt() - flight.firedAt()), 0, 1);
    }

    /**
     * A stone over its point on the ground, lifted on the one lob every thrown shot shares, from the height of the arm
     * that threw it.
     */
    private void stone(Tower tower, BurstTower burst, int tier, Stone stone) {
        double flown = this.flown(stone.flight());
        double heading = Math.atan2(stone.to().y() - tower.getY(), stone.to().x() - tower.getX());
        Vec2 muzzle = BurstPoses.anchorsOf(burst, tier).muzzleAt(tower.getX(), tower.getY(), this.scale,
                heading);
        float x = (float) (muzzle.x() + (stone.to().x() - muzzle.x()) * flown);
        float y = (float) (tower.getY() + (stone.to().y() - tower.getY()) * flown);
        float launch = tower.getY() - (float) muzzle.y();
        float peak = ProjectileFrameBuilder.lobPeak(Math.hypot(stone.to().x() - tower.getX(),
                stone.to().y() - tower.getY()) / this.scale, this.scale);
        float lift = ProjectileFrameBuilder.lobLift(launch, peak, flown);
        this.frame.addAt(new StoneDraw(x, y, lift, ProjectileFrameBuilder.lobShadowScale(flown), STONE_SIZE,
                (float) flown * STONE_TUMBLES), y);
    }

    /**
     * A spark or soul flying home: from over the enemy that set it free, rising onto the crown of its tower, its short tail
     * behind it.
     */
    private void wisp(Tower tower, BurstTower burst, int tier, Wisp wisp) {
        double flown = this.flown(wisp.flight());
        Vec2 home = new Vec2(tower.getX(), tower.getY());
        float rise = WISP_RISE_CELLS * this.scale;
        float crown = this.crownHeight(tower, burst, tier);
        DoubleFunction<Vec2> at = share -> {
            Vec2 point = along(wisp.from(), home, share);
            return new Vec2(point.x(), point.y() - (rise * (1 - share) + crown * share));
        };
        Vec2 ground = along(wisp.from(), home, flown);
        FlightTrail trail = this.tail(wisp.flight(), WISP_TRAIL_CELLS,
                Math.hypot(home.x() - wisp.from().x(), home.y() - wisp.from().y()), flown, at);
        SpellOrbLook look = wisp.passive() == Passive.STATIC ? SpellOrbLook.SPARK : SpellOrbLook.SOUL;
        this.frame.addAt(new SpellOrbDraw(look, (float) ground.x(), (float) ground.y(),
                (float) (rise * (1 - flown) + crown * flown), WISP_CELLS * this.scale, trail), (float) ground.y());
    }
}
