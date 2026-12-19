package td.ui.tower;

import td.path.Vec2;
import td.tower.ShotFlight;
import td.tower.Tower;
import td.tower.burst.Bolt;
import td.tower.burst.BurstTower;
import td.tower.burst.Curse;
import td.tower.burst.HexHold;
import td.tower.burst.Passive;
import td.tower.burst.Stone;
import td.tower.burst.StormCloud;
import td.tower.burst.Wisp;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.MomentLength;
import td.ui.render.CurseDraw;
import td.ui.render.EffectLook;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.HexGlyph;
import td.ui.render.RingDraw;
import td.ui.render.SpellOrbDraw;
import td.ui.render.SpellOrbLook;
import td.ui.render.SpellTrail;
import td.ui.render.StoneDraw;
import td.ui.render.StormCloudDraw;
import td.ui.render.TracerDraw;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.DoubleFunction;

/**
 * Builds what a Burst shows: its stones and a fork's spells in flight, its curses, sparks and souls, then what landed
 * through its impacts. A fork's spell is no lob: it leaves its tower's crown ({@link TowerAnchors}) on a near-flat line,
 * and a curse floats over the heads it passes; both trail a {@code SpellTrail} and are painted by {@link SpellArt}.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class BurstEffectFrameBuilder {

    private static final float TRACER_WIDTH_CELLS = 0.028f;
    /** A fork's spell: its head's radius, and how high its flight bows, in cells. */
    private static final float ORB_CELLS = 0.12f;
    private static final float ORB_BOW_CELLS = 0.18f;
    /** A curse: its head's radius, and how high it floats over the enemies it passes, in cells. */
    private static final float CURSE_CELLS = 0.135f;
    private static final float CURSE_HOVER_CELLS = 0.6f;
    /** A spell's or a curse's tail: how long it is in cells, how many points it bends at, and its width at the head. */
    private static final float SPELL_TRAIL_CELLS = 1.1f;
    private static final int SPELL_TRAIL_POINTS = 8;
    /** How much of its way a spark or soul in flight trails behind it. */
    private static final float STREAK_SHARE = 0.25f;
    /** The Burst's thrown stone is drawn at this share of a lobbed shot's size, its shadow with it. */
    private static final float STONE_SIZE = 0.8f;
    /** A Storm Cloud fades in and out over this many ticks; the ring of the ground it strikes shows this strong. */
    private static final float CLOUD_FADE_TICKS = MomentLength.BEAT.ticks();
    private static final float CLOUD_RING_ALPHA = 0.45f;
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
     * each curse as its rune flying to its enemy, and each spark and soul as a streak flying home.
     */
    void add(Tower tower, BurstTower burst) {
        int tier = tower.upgradeTree().highestOpenTier(tower, this.world);
        Optional<SpellOrbLook> orb = orbOf(burst.fork());
        for (Stone stone : burst.stonesInFlight()) {
            if (orb.isPresent()) {
                this.spellOrb(tower, burst, tier, stone, orb.get());
            } else {
                this.stone(tower, burst, tier, stone);
            }
        }
        for (Curse curse : burst.cursesInFlight()) {
            this.curse(tower, burst, tier, curse);
        }
        for (Wisp wisp : burst.wispsInFlight()) {
            EffectLook tone = wisp.passive() == Passive.STATIC ? EffectLook.ARC : EffectLook.CAST;
            this.streak(tone, wisp.from(), new Vec2(tower.getX(), tower.getY()), wisp.flight());
        }
        this.impacts.add(burst);
        if (burst.fork() == BurstTower.Fork.HEXER) {
            this.hexes.add(burst);
        }
        List<StormCloud> clouds = burst.cloudsOverhead();
        for (int i = 0; i < clouds.size(); i++) {
            this.cloud(clouds.get(i), i);
        }
        List<Bolt> bolts = burst.recentBolts();
        for (int i = 0; i < bolts.size(); i++) {
            this.impacts.bolt(bolts.get(i), i, this.crownHeight(tower, burst, tier));
        }
    }

    /**
     * A Storm Cloud over the enemy it follows, between the last two ticks, or where it stays, fading in as it forms and
     * out as it goes, and the ground its bolts reach as a ring under it.
     */
    private void cloud(StormCloud cloud, int order) {
        float x = (float) cloud.at().x();
        float y = (float) cloud.at().y();
        if (cloud.over().isPresent() && !cloud.over().get().isDead()) {
            EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(cloud.over().get(), this.interpolationAlpha);
            x = body.x();
            y = body.y();
        }
        double now = this.gameTime + this.interpolationAlpha;
        float alpha = (float) Math.clamp(Math.min((now - cloud.formedAt()) / CLOUD_FADE_TICKS,
                (cloud.endsAt() - now) / CLOUD_FADE_TICKS), 0, 1);
        this.frame.addAt(new StormCloudDraw(x, y, alpha, this.scale, cloud.formedAt() * 13 + order), y);
        this.frame.add(new RingDraw(EffectLook.ARC, x, y, cloud.radius(), CLOUD_RING_ALPHA * alpha));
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
        List<SpellTrail.Point> points = this.tail(length, flown, share -> {
            Vec2 point = along(from, stone.to(), share);
            return new SpellTrail.Point((float) point.x(), (float) (point.y() - this.orbLift(launch, share)));
        });
        EffectLook trail = look == SpellOrbLook.BALL_LIGHTNING ? EffectLook.ARC : EffectLook.CAST;
        this.frame.addAt(new SpellOrbDraw(look, (float) at.x(), (float) at.y(), this.orbLift(launch, flown),
                ORB_CELLS * this.scale, new SpellTrail(trail, points),
                (float) this.animationSeconds), (float) at.y());
    }

    /** How high over its centre on the ground a tower's crowning ball is, in pixels. */
    private float crownHeight(Tower tower, BurstTower burst, int tier) {
        return tower.getY() - (float) BurstPoses.anchorsOf(burst, tier)
                .crownAt(tower.getX(), tower.getY(), this.scale).y();
    }

    /**
     * The points of a tail behind a shot {@code flown} of a way {@code length} pixels long, from its head back, each
     * where {@code at} puts that share of the way; never longer than the way flown.
     */
    private List<SpellTrail.Point> tail(double length, double flown, DoubleFunction<SpellTrail.Point> at) {
        double reach = length > 0 ? Math.min(flown, SPELL_TRAIL_CELLS * this.scale / length) : 0;
        List<SpellTrail.Point> points = new ArrayList<>(SPELL_TRAIL_POINTS);
        for (int i = 0; i < SPELL_TRAIL_POINTS; i++) {
            points.add(at.apply(flown - reach * i / (SPELL_TRAIL_POINTS - 1)));
        }
        return List.copyOf(points);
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
        DoubleFunction<SpellTrail.Point> at = share -> {
            Vec2 point = along(from, to, share);
            return new SpellTrail.Point((float) point.x(),
                    (float) (point.y() - (launch * (1 - share) + hover * share)));
        };
        SpellTrail.Point head = at.apply(flown);
        List<SpellTrail.Point> points = this.tail(Math.hypot(to.x() - from.x(), to.y() - from.y()), flown, at);
        EffectLook trail = switch (glyph) {
            case DOOM -> EffectLook.CURSE_DOOM;
            case BLIGHT -> EffectLook.CURSE_BLIGHT;
            case BACKLASH -> EffectLook.CURSE_BACKLASH;
            case EFFIGY -> EffectLook.CAST;
        };
        this.frame.addAt(new CurseDraw(glyph, head.x(), head.y(), CURSE_CELLS * this.scale,
                new SpellTrail(trail, points), (float) this.animationSeconds),
                head.y());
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
        // A charged stone shows its charge over its kind: the Arc it carries is what the player must see.
        EffectLook tone = stone.charged() ? EffectLook.ARC : BurstPoses.stoneLookOf(burst);
        this.frame.addAt(new StoneDraw(tone, x, y, lift, ProjectileFrameBuilder.lobShadowScale(flown), STONE_SIZE), y);
    }

    /** Something flying straight to where it lands, its streak trailing behind its head. */
    private void streak(EffectLook tone, Vec2 from, Vec2 to, ShotFlight flight) {
        double flown = this.flown(flight);
        double tail = Math.max(0, flown - STREAK_SHARE);
        this.frame.add(new TracerDraw(tone, tone, (float) (from.x() + (to.x() - from.x()) * tail),
                (float) (from.y() + (to.y() - from.y()) * tail), (float) (from.x() + (to.x() - from.x()) * flown),
                (float) (from.y() + (to.y() - from.y()) * flown), TRACER_WIDTH_CELLS * this.scale, 1f));
    }
}
