package td.ui;

import td.path.Vec2;
import td.tower.ShotFlight;
import td.tower.Tower;
import td.tower.TowerVisitor;
import td.tower.aura.AuraTower;
import td.tower.cinder.CinderTower;
import td.tower.mortar.MortarTower;
import td.tower.pulse.PulseTower;
import td.tower.seeker.SeekerTower;
import td.tower.sniper.SniperTower;
import td.tower.splash.Blast;
import td.tower.splash.Bolt;
import td.tower.splash.BoltKind;
import td.tower.splash.Curse;
import td.tower.splash.Passive;
import td.tower.splash.SplashTower;
import td.tower.splash.Stone;
import td.tower.splash.Wisp;
import td.ui.render.BeamDraw;
import td.ui.render.BoardFlashDraw;
import td.ui.render.CannonballDraw;
import td.ui.render.CurseDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.Palette;
import td.ui.render.RefundMarkDraw;
import td.ui.render.RingDraw;
import td.ui.render.ShellTrail;
import td.ui.render.ShockDraw;
import td.ui.render.SpellBlastDraw;
import td.ui.render.SpellBlastLook;
import td.ui.render.SpellOrbDraw;
import td.ui.render.SpellOrbLook;
import td.ui.render.SplashDraw;
import td.ui.render.ThunderboltDraw;
import td.ui.render.TowerStatusDraw;
import td.ui.render.TracerDraw;
import td.ui.render.TrailLook;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.DoubleFunction;

/**
 * Describes each tower's transient effect - beam, splash, pulse, cone, or an aura's ring - as draw
 * commands.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class TowerEffectFrameBuilder implements TowerVisitor<Void> {

    static final float STATUS_MARKER_SCALE_FRACTION = 0.12f;
    private static final float REFUND_MARK_SCALE_FRACTION = 0.3f;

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
    private static final float SPELL_TRAIL_WIDTH = 0.55f;
    /** How long a fork's impact, a Thunderstrike's bolt and the shock of a spell's hit are drawn. */
    /** A spell's blast is as brief as a heavy shell's. */
    private static final int SPELL_BLAST_TICKS = MomentLength.SHORT.ticks();
    private static final int THUNDERBOLT_TICKS = MomentLength.LONG.ticks();
    private static final int SHOCK_TICKS = MomentLength.BEAT.ticks();
    /** How much of its way a spark or soul in flight trails behind it. */
    private static final float STREAK_SHARE = 0.25f;
    /** The Burst's thrown stone is drawn at this share of a lobbed shot's size, its shadow with it. */
    private static final float STONE_SIZE = 0.8f;
    /** How long a blast's detonation and its arcs stay drawn. */
    private static final float DETONATION_TICKS = MomentLength.SHORT.ticks();
    /** The detonation's first flash lasts this share of it. */
    private static final float FLASH_SHARE = 0.25f;
    private static final float DARK_RING_ALPHA = 0.8f;
    /** An arc is drawn as this many zigzag segments, swinging out this share of its length. */
    private static final int ARC_SEGMENTS = 4;
    private static final float ARC_SWING = 0.12f;
    private static final float ARC_MAX_SWING_PIXELS = 6f;

    private final SharedEffectFrameBuilder frame;
    private final GameWorld world;
    private final PulseEffectFrameBuilder pulse;
    private final AuraEffectFrameBuilder aura;
    private final CinderEffectFrameBuilder cinder;
    private final SeekerEffectFrameBuilder seeker;
    private final MortarEffectFrameBuilder mortar;
    private final SniperEffectFrameBuilder sniper;

    public TowerEffectFrameBuilder(GameWorld world, TowerSelection selection, int gameTime, double interpolationAlpha,
            double animationSeconds) {
        this.frame = new SharedEffectFrameBuilder(world.level().board().scale(), gameTime, interpolationAlpha,
                animationSeconds);
        this.world = world;
        this.pulse = new PulseEffectFrameBuilder(this.frame);
        this.aura = new AuraEffectFrameBuilder(this.frame, selection);
        this.cinder = new CinderEffectFrameBuilder(this.frame, world);
        this.seeker = new SeekerEffectFrameBuilder(this.frame, world);
        this.mortar = new MortarEffectFrameBuilder(this.frame, world);
        this.sniper = new SniperEffectFrameBuilder(this.frame, world);
    }

    /** A marker in the tower's top-right corner while an enemy disrupts it. */
    public void addStatus(Tower tower) {
        float x = tower.getBoardX() + this.frame.scale() * 0.85f;
        float y = tower.getBoardY() + this.frame.scale() * 0.15f;
        if (tower.isDisrupted()) {
            this.frame.add(new TowerStatusDraw(Palette.DISRUPTION, x, y,
                    this.frame.scale() * STATUS_MARKER_SCALE_FRACTION));
        } else if (tower.use().anyUnused()) {
            this.frame.add(new RefundMarkDraw(x, y, this.frame.scale() * REFUND_MARK_SCALE_FRACTION));
        }
    }

    /** What {@code tower} shows round itself and its marks. */
    public void add(Tower tower) {
        this.frame.footAt((float) tower.getY());
        tower.accept(this);
        this.addStatus(tower);
    }

    public List<PlacedDraw> build() {
        this.pulse.finish();
        this.cinder.finish();
        return this.frame.draws();
    }

    public Void visitSniperTower(Tower tower, SniperTower sniper) {
        this.sniper.add(tower, sniper);
        return null;
    }

    /**
     * Each stone on its lob with its shadow under it, or a fork's spell flying almost straight off its crown; each
     * blast as a detonation that spreads as a ring to its edge and darkens as it grows, or a fork's impact; each bolt
     * that struck as jagged lightning, a Thunderstrike as one great bolt from the sky, and the enemy it hit shocked;
     * each curse as its rune flying to its enemy, and each spark and soul as a streak flying home.
     */
    public Void visitSplashTower(Tower tower, SplashTower splash) {
        int tier = tower.upgradeTree().highestOpenTier(tower, this.world);
        Optional<SpellOrbLook> orb = orbOf(splash.fork());
        for (Stone stone : splash.stonesInFlight()) {
            orb.ifPresentOrElse(look -> this.spellOrb(tower, splash, tier, stone, look), () -> this.stone(tower, splash, tier, stone));
        }
        for (Curse curse : splash.cursesInFlight()) {
            this.curse(tower, splash, tier, curse);
        }
        for (Wisp wisp : splash.wispsInFlight()) {
            Palette tone = wisp.passive() == Passive.STATIC ? Palette.TOWER_SPLASH_ARC : Palette.TOWER_SPLASH_CAST;
            this.streak(tone, wisp.from(), new Vec2(tower.getX(), tower.getY()), wisp.flight());
        }
        Optional<SpellBlastLook> spellBlast = spellBlastOf(splash.fork());
        SplashBlastLook look = SplashBlastLook.of(splash.fork());
        for (Blast blast : splash.recentBlasts()) {
            float x = (float) blast.at().x();
            float y = (float) blast.at().y();
            spellBlast.ifPresentOrElse(spell -> {
                float progress = this.momentProgress(blast.tick(), SPELL_BLAST_TICKS);
                if (progress < 1f) {
                    this.frame.add(new SpellBlastDraw(spell, x, y, blast.core(), blast.edge(), progress, this.frame.scale(),
                            blast.tick()));
                }
            }, () -> {
                float progress = (this.frame.gameTime() - blast.tick()) / DETONATION_TICKS;
                if (progress < 1f) {
                    this.detonation(x, y, blast.edge(), progress, look);
                }
            });
        }
        List<Bolt> bolts = splash.recentBolts();
        for (int i = 0; i < bolts.size(); i++) {
            this.bolt(bolts.get(i), i, this.crownHeight(tower, splash, tier));
        }
        return null;
    }

    /** What a fork throws in place of a stone; the bare Burst throws stones. */
    private static Optional<SpellOrbLook> orbOf(SplashTower.Fork fork) {
        return switch (fork) {
            case NONE -> Optional.empty();
            case STORMCALLER -> Optional.of(SpellOrbLook.BALL_LIGHTNING);
            case HEXER -> Optional.of(SpellOrbLook.ARCANE_ORB);
        };
    }

    private static Optional<SpellBlastLook> spellBlastOf(SplashTower.Fork fork) {
        return switch (fork) {
            case NONE -> Optional.empty();
            case STORMCALLER -> Optional.of(SpellBlastLook.STORM);
            case HEXER -> Optional.of(SpellBlastLook.HEX);
        };
    }

    /** How far a moment of {@code ticks} that began at {@code tick} has run, between the last two ticks. */
    private float momentProgress(int tick, int ticks) {
        return (float) ((this.frame.gameTime() - tick + this.frame.interpolationAlpha()) / ticks);
    }

    /**
     * A bolt as jagged lightning, a Thunderstrike's from the sky, and the enemy it hit shocked; a Shockwave's leaves
     * the tower's crown, {@code crownHeight} over its centre.
     */
    private void bolt(Bolt bolt, int order, float crownHeight) {
        if (bolt.kind() == BoltKind.THUNDERSTRIKE) {
            float progress = this.momentProgress(bolt.tick(), THUNDERBOLT_TICKS);
            if (progress < 1f) {
                this.frame.addAt(new ThunderboltDraw((float) bolt.to().x(), (float) bolt.to().y(), progress, this.frame.scale(),
                        bolt.tick() * 31 + order), (float) bolt.to().y());
            }
        } else {
            float progress = (this.frame.gameTime() - bolt.tick()) / DETONATION_TICKS;
            if (progress < 1f) {
                float lift = bolt.kind() == BoltKind.SHOCKWAVE ? crownHeight : 0f;
                this.lightning((float) bolt.from().x(), (float) bolt.from().y() - lift, (float) bolt.to().x(),
                        (float) bolt.to().y(), order, 1f - progress);
            }
        }
        float shocked = this.momentProgress(bolt.tick(), SHOCK_TICKS);
        if (shocked < 1f) {
            bolt.shocked().ifPresent(enemy -> {
                EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(enemy, this.frame.interpolationAlpha());
                this.frame.addAt(new ShockDraw(body, bolt.critical() || bolt.kind() == BoltKind.THUNDERSTRIKE, shocked,
                        bolt.tick() * 7 + order), body.y());
            });
        }
    }

    /** The point {@code share} of the way from {@code from} to {@code to}. */
    private static Vec2 along(Vec2 from, Vec2 to, double share) {
        return new Vec2(from.x() + (to.x() - from.x()) * share, from.y() + (to.y() - from.y()) * share);
    }

    /** How high a spell is over the ground {@code share} of its way: from its launch onto its landing, bowing a little. */
    private float orbLift(float launch, double share) {
        return (float) (launch * (1 - share) + ORB_BOW_CELLS * this.frame.scale() * 4 * share * (1 - share));
    }

    /**
     * A fork's spell over its point on the ground, leaving the crown of its tower and flying almost straight to where
     * its stone would land, its tail bending with it.
     */
    private void spellOrb(Tower tower, SplashTower splash, int tier, Stone stone, SpellOrbLook look) {
        double flown = this.flown(stone.flight());
        Vec2 from = new Vec2(tower.getX(), tower.getY());
        float launch = this.crownHeight(tower, splash, tier);
        Vec2 at = along(from, stone.to(), flown);
        double length = Math.hypot(stone.to().x() - from.x(), stone.to().y() - from.y());
        List<ShellTrail.Point> points = this.tail(length, flown, share -> {
            Vec2 point = along(from, stone.to(), share);
            return new ShellTrail.Point((float) point.x(), (float) (point.y() - this.orbLift(launch, share)));
        });
        TrailLook trail = look == SpellOrbLook.BALL_LIGHTNING ? TrailLook.STORM : TrailLook.ARCANE;
        this.frame.addAt(new SpellOrbDraw(look, (float) at.x(), (float) at.y(), this.orbLift(launch, flown),
                ORB_CELLS * this.frame.scale(), new ShellTrail(trail, SPELL_TRAIL_WIDTH, points, this.frame.gameTime()),
                (float) this.frame.animationSeconds()), (float) at.y());
    }

    /** How high over its centre on the ground a tower's crowning ball is, in pixels. */
    private float crownHeight(Tower tower, SplashTower splash, int tier) {
        return tower.getY() - (float) TowerAnchors.of(TowerSpriteFrameBuilder.kindLookOf(splash), tier,
                TowerSpriteFrameBuilder.poseOf(splash)).crownAt(tower.getX(), tower.getY(), this.frame.scale()).y();
    }

    /**
     * The points of a tail behind a shot {@code flown} of a way {@code length} pixels long, from its head back, each
     * where {@code at} puts that share of the way; never longer than the way flown.
     */
    private List<ShellTrail.Point> tail(double length, double flown, DoubleFunction<ShellTrail.Point> at) {
        double reach = length > 0 ? Math.min(flown, SPELL_TRAIL_CELLS * this.frame.scale() / length) : 0;
        List<ShellTrail.Point> points = new ArrayList<>(SPELL_TRAIL_POINTS);
        for (int i = 0; i < SPELL_TRAIL_POINTS; i++) {
            points.add(at.apply(flown - reach * i / (SPELL_TRAIL_POINTS - 1)));
        }
        return List.copyOf(points);
    }

    /**
     * A curse as its rune flying to the enemy it curses, floating over the heads it passes: a cast leaves the crown of
     * its tower, one that forked or jumped leaves from where it was.
     */
    private void curse(Tower tower, SplashTower splash, int tier, Curse curse) {
        EnemyFrameBuilder.runeFor(curse.kind()).ifPresent(glyph -> {
            double flown = this.flown(curse.flight());
            Vec2 from = curse.from();
            Vec2 to = curse.target().position();
            float hover = CURSE_HOVER_CELLS * this.frame.scale();
            boolean cast = Math.hypot(from.x() - tower.getX(), from.y() - tower.getY()) < 1;
            float launch = cast ? this.crownHeight(tower, splash, tier) : hover;
            DoubleFunction<ShellTrail.Point> at = share -> {
                Vec2 point = along(from, to, share);
                return new ShellTrail.Point((float) point.x(),
                        (float) (point.y() - (launch * (1 - share) + hover * share)));
            };
            ShellTrail.Point head = at.apply(flown);
            List<ShellTrail.Point> points = this.tail(Math.hypot(to.x() - from.x(), to.y() - from.y()), flown, at);
            TrailLook trail = switch (glyph) {
                case DOOM -> TrailLook.DOOM;
                case BLIGHT -> TrailLook.BLIGHT;
                case BACKLASH -> TrailLook.BACKLASH;
            };
            this.frame.addAt(new CurseDraw(glyph, head.x(), head.y(), CURSE_CELLS * this.frame.scale(),
                    new ShellTrail(trail, SPELL_TRAIL_WIDTH, points, this.frame.gameTime()), (float) this.frame.animationSeconds()),
                    head.y());
        });
    }

    /** How far along its way something flying is now, between the last two ticks. */
    private double flown(ShotFlight flight) {
        double now = this.frame.gameTime() + this.frame.interpolationAlpha();
        return Math.clamp((now - flight.firedAt()) / Math.max(1, flight.landsAt() - flight.firedAt()), 0, 1);
    }

    /**
     * A stone over its point on the ground, lifted on the one lob every thrown shot shares, from the height of the arm
     * that threw it.
     */
    private void stone(Tower tower, SplashTower splash, int tier, Stone stone) {
        double flown = this.flown(stone.flight());
        double heading = Math.atan2(stone.to().y() - tower.getY(), stone.to().x() - tower.getX());
        Vec2 muzzle = TowerAnchors.of(TowerSpriteFrameBuilder.kindLookOf(splash), tier,
                TowerSpriteFrameBuilder.poseOf(splash)).muzzleAt(tower.getX(), tower.getY(), this.frame.scale(), heading);
        float x = (float) (muzzle.x() + (stone.to().x() - muzzle.x()) * flown);
        float y = (float) (tower.getY() + (stone.to().y() - tower.getY()) * flown);
        float launch = tower.getY() - (float) muzzle.y();
        float peak = ProjectileFrameBuilder.lobPeak(Math.hypot(stone.to().x() - tower.getX(),
                stone.to().y() - tower.getY()) / this.frame.scale(), this.frame.scale());
        float lift = ProjectileFrameBuilder.lobLift(launch, peak, flown);
        Palette tone = stone.charged() ? Palette.TOWER_SPLASH_ARC : Palette.TOWER_SPLASH_STONE;
        this.frame.addAt(new CannonballDraw(tone, x, y, lift, ProjectileFrameBuilder.lobShadowScale(flown), STONE_SIZE, x,
                y - lift, Optional.empty(), Optional.empty()), y);
    }

    /** Something flying straight to where it lands, its streak trailing behind its head. */
    private void streak(Palette tone, Vec2 from, Vec2 to, ShotFlight flight) {
        double flown = this.flown(flight);
        double tail = Math.max(0, flown - STREAK_SHARE);
        this.frame.add(new TracerDraw(tone, tone, (float) (from.x() + (to.x() - from.x()) * tail),
                (float) (from.y() + (to.y() - from.y()) * tail), (float) (from.x() + (to.x() - from.x()) * flown),
                (float) (from.y() + (to.y() - from.y()) * flown), TRACER_WIDTH_CELLS * this.frame.scale(), 1f));
    }

    private void detonation(float centerX, float centerY, float edge, float progress, SplashBlastLook look) {
        float radius = edge * progress;
        if (progress < FLASH_SHARE) {
            this.frame.add(new SplashDraw(look.flash(), centerX, centerY, edge * (FLASH_SHARE + progress)));
        }
        this.frame.add(new RingDraw(look.detonation(), centerX, centerY, radius, 1f - progress));
        this.frame.add(new RingDraw(look.detonationDark(), centerX, centerY, radius,
                DARK_RING_ALPHA * progress * (1f - progress) * 4f));
    }

    /** The colours of a Burst's blast: the fork it took tints it like its body. */
    private record SplashBlastLook(Palette flash, Palette detonation, Palette detonationDark) {

        static SplashBlastLook of(SplashTower.Fork fork) {
            return switch (fork) {
                case NONE -> new SplashBlastLook(Palette.TOWER_SPLASH_FLASH,
                        Palette.TOWER_SPLASH_DETONATION, Palette.TOWER_SPLASH_DETONATION_DARK);
                case STORMCALLER -> new SplashBlastLook(Palette.TOWER_STORMCALLER_FLASH,
                        Palette.TOWER_STORMCALLER_DETONATION, Palette.TOWER_STORMCALLER_DETONATION_DARK);
                case HEXER -> new SplashBlastLook(Palette.TOWER_HEXER_FLASH,
                        Palette.TOWER_HEXER_DETONATION, Palette.TOWER_HEXER_DETONATION_DARK);
            };
        }
    }

    /** One bolt as a zigzag; which way each segment swings alternates, starting by the bolt's order. */
    private void lightning(float fromX, float fromY, float toX, float toY, int order, float alpha) {
        float dx = toX - fromX;
        float dy = toY - fromY;
        float length = (float) Math.hypot(dx, dy);
        if (length == 0f) {
            return;
        }
        float swing = Math.min(ARC_MAX_SWING_PIXELS, length * ARC_SWING);
        float normalX = -dy / length * swing;
        float normalY = dx / length * swing;
        float x = fromX;
        float y = fromY;
        for (int i = 1; i <= ARC_SEGMENTS; i++) {
            float t = (float) i / ARC_SEGMENTS;
            float side = i == ARC_SEGMENTS ? 0f : ((i + order) % 2 == 0 ? 1f : -1f);
            float nextX = fromX + dx * t + normalX * side;
            float nextY = fromY + dy * t + normalY * side;
            this.frame.add(new BeamDraw(Palette.TOWER_SPLASH_ARC, x, y, nextX, nextY, 2f, alpha));
            x = nextX;
            y = nextY;
        }
    }

    public Void visitPulseTower(Tower tower, PulseTower pulse) {
        this.pulse.add(tower, pulse);
        return null;
    }

    public Void visitAuraTower(Tower tower, AuraTower aura) {
        this.aura.add(tower, aura);
        return null;
    }

    public Void visitMortarTower(Tower tower, MortarTower mortar) {
        this.mortar.add(tower, mortar);
        return null;
    }

    /** A nuke's flash whitening the board, while one is going off; of two at once, the stronger shows. */
    public Optional<BoardFlashDraw> boardFlash() {
        return this.mortar.boardFlash();
    }

    /** How high each Aerie's nest circles over its centre, in pixels, keyed by that centre. */
    public Map<Vec2, Float> nestLifts() {
        return this.seeker.nestLifts();
    }

    public Void visitSeekerTower(Tower tower, SeekerTower seeker) {
        this.seeker.add(tower, seeker);
        return null;
    }

    public Void visitCinderTower(Tower tower, CinderTower cinder) {
        this.cinder.add(tower, cinder);
        return null;
    }

}
