package td.ui.tower;

import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.path.Vec2;
import td.tower.ShotFlight;
import td.tower.Tower;
import td.tower.burst.BacklashStrike;
import td.tower.burst.Bolt;
import td.tower.burst.BurstTower;
import td.tower.burst.Curse;
import td.tower.burst.DoomBite;
import td.tower.burst.HexHold;
import td.tower.burst.Passive;
import td.tower.burst.Stone;
import td.tower.burst.Wisp;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.render.CannonballDraw;
import td.ui.render.CurseDraw;
import td.ui.render.DoomHeadDraw;
import td.ui.render.EffectLook;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.HexAuraDraw;
import td.ui.render.HexGlyph;
import td.ui.render.ShellTrail;
import td.ui.render.SpellOrbDraw;
import td.ui.render.SpellOrbLook;
import td.ui.render.TracerDraw;
import td.ui.render.TrailLook;
import td.util.ThreadConfined;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.DoubleFunction;

/**
 * Builds what a Burst shows: its stones and a fork's spells in flight, its curses, sparks and souls, then what landed
 * through its impacts. A fork's spell is no lob: it leaves its tower's crown ({@link TowerAnchors}) on a near-flat line,
 * and a curse floats over the heads it passes; both trail a {@code ShellTrail} and are painted by {@link SpellArt}.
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
    private static final float SPELL_TRAIL_WIDTH = 0.55f;
    /** How much of its way a spark or soul in flight trails behind it. */
    private static final float STREAK_SHARE = 0.25f;
    /** The Burst's thrown stone is drawn at this share of a lobbed shot's size, its shadow with it. */
    private static final float STONE_SIZE = 0.8f;
    /** A Doom's head dives this long before its bite; a quick bite, of a Doom ended early, lasts this long. */
    private static final float DIVE_SECONDS = 0.75f;
    private static final float QUICK_BITE_SECONDS = 0.3f;
    /** A Backlash strike's flare dies away over this; strikes adding up to this share of its health flare it full. */
    private static final float FLARE_SECONDS = 0.35f;
    private static final float FLARE_FULL_SHARE = 0.1f;
    /** However small, a strike flares this much of the way. */
    private static final float FLARE_LEAST = 0.25f;
    /** Lifts an aura, then a head, over a shock at the same spot. */
    private static final float OVER_SHOCK = 0.01f;

    private final SharedEffectFrameBuilder frame;
    private final GameWorld world;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    private final double animationSeconds;
    private final BurstImpactEffectFrameBuilder impacts;
    /** Each hexed enemy's glows, from every Hexer, until the frame is finished. */
    private final Map<EnemyMob, List<HexAuraDraw.Glow>> auras = new LinkedHashMap<>();

    BurstEffectFrameBuilder(SharedEffectFrameBuilder frame, GameWorld world) {
        this.frame = frame;
        this.world = world;
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
        this.animationSeconds = frame.animationSeconds();
        this.impacts = new BurstImpactEffectFrameBuilder(frame);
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
            orb.ifPresentOrElse(look -> this.spellOrb(tower, burst, tier, stone, look), () -> this.stone(tower, burst, tier, stone));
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
            this.hexes(burst);
        }
        List<Bolt> bolts = burst.recentBolts();
        for (int i = 0; i < bolts.size(); i++) {
            this.impacts.bolt(bolts.get(i), i, this.crownHeight(tower, burst, tier));
        }
    }

    /** Each hexed enemy's aura, one for all the Hexers holding hexes on it. */
    void finish() {
        this.auras.forEach((enemy, glows) -> {
            EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(enemy, this.interpolationAlpha);
            this.frame.addAt(new HexAuraDraw(body, glows.stream()
                    .sorted(Comparator.comparing(HexAuraDraw.Glow::glyph)).toList()), body.y() + OVER_SHOCK);
        });
    }

    /** The glow of each hex {@code burst} holds, and a Doom's head as it dives, bites and fades. */
    private void hexes(BurstTower burst) {
        double now = this.gameTime + this.interpolationAlpha;
        List<BacklashStrike> strikes = burst.recentBacklashStrikes();
        for (HexHold hold : burst.heldHexes()) {
            EnemyFrameBuilder.runeFor(hold.kind()).ifPresent(glyph -> this.glow(hold.enemy(), new HexAuraDraw.Glow(glyph,
                    hold.strength(), glyph == HexGlyph.BACKLASH ? flare(strikes, hold.enemy(), now) : 0f)));
            double toBite = (hold.ticksLeft() - this.interpolationAlpha) / TickRate.TICKS_PER_SECOND;
            if (hold.kind() == EffectKind.DOOM && hold.strength() > 0 && toBite < DIVE_SECONDS) {
                this.head(hold.enemy(), hold.strength(), (DIVE_SECONDS - Math.max(0, toBite)) / headLife(), false);
            }
        }
        for (DoomBite bite : burst.recentDoomBites()) {
            double since = (now - bite.tick()) / TickRate.TICKS_PER_SECOND;
            if (!bite.ranItsTime()) {
                if (since < QUICK_BITE_SECONDS) {
                    this.head(bite.enemy(), bite.strength(), since / QUICK_BITE_SECONDS, true);
                }
            } else if (DIVE_SECONDS + since < headLife()) {
                this.head(bite.enemy(), bite.strength(), (DIVE_SECONDS + since) / headLife(), false);
            }
        }
    }

    /** A Doom's head lives from the start of its dive to the end of its fade, the bite where its draw says. */
    private static double headLife() {
        return DIVE_SECONDS / DoomHeadDraw.BITE;
    }

    /** {@code glow} on {@code enemy}; where two Hexers hold the same hex on it, the stronger shows. */
    private void glow(EnemyMob enemy, HexAuraDraw.Glow glow) {
        List<HexAuraDraw.Glow> glows = this.auras.computeIfAbsent(enemy, _ -> new ArrayList<>());
        for (int i = 0; i < glows.size(); i++) {
            HexAuraDraw.Glow held = glows.get(i);
            if (held.glyph() == glow.glyph()) {
                glows.set(i, new HexAuraDraw.Glow(glow.glyph(), Math.max(held.strength(), glow.strength()),
                        Math.max(held.flare(), glow.flare())));
                return;
            }
        }
        glows.add(glow);
    }

    /**
     * How far the Backlash on {@code enemy} flares {@code now}: each strike flares it by its share of the enemy's health
     * and dies away, so a run of small strikes holds a steady flare and one big strike a bright blink.
     */
    private static float flare(List<BacklashStrike> strikes, EnemyMob enemy, double now) {
        float sum = 0f;
        float latest = 0f;
        for (BacklashStrike strike : strikes) {
            double age = (now - strike.tick()) / TickRate.TICKS_PER_SECOND;
            if (strike.enemy() == enemy && age < FLARE_SECONDS) {
                float fall = (float) (1 - age / FLARE_SECONDS);
                sum += strike.share() * fall;
                latest = Math.max(latest, fall);
            }
        }
        return Math.max(latest * FLARE_LEAST, Math.min(1f, sum / FLARE_FULL_SHARE));
    }

    private void head(EnemyMob enemy, float strength, double progress, boolean quick) {
        EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(enemy, this.interpolationAlpha);
        this.frame.addAt(new DoomHeadDraw(body, strength, (float) Math.clamp(progress, 0, 1), quick),
                body.y() + OVER_SHOCK * 2);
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
        List<ShellTrail.Point> points = this.tail(length, flown, share -> {
            Vec2 point = along(from, stone.to(), share);
            return new ShellTrail.Point((float) point.x(), (float) (point.y() - this.orbLift(launch, share)));
        });
        TrailLook trail = look == SpellOrbLook.BALL_LIGHTNING ? TrailLook.STORM : TrailLook.ARCANE;
        this.frame.addAt(new SpellOrbDraw(look, (float) at.x(), (float) at.y(), this.orbLift(launch, flown),
                ORB_CELLS * this.scale, new ShellTrail(trail, SPELL_TRAIL_WIDTH, points, this.gameTime),
                (float) this.animationSeconds), (float) at.y());
    }

    /** How high over its centre on the ground a tower's crowning ball is, in pixels. */
    private float crownHeight(Tower tower, BurstTower burst, int tier) {
        return tower.getY() - (float) TowerAnchors.of(TowerSpriteFrameBuilder.kindLookOf(burst), tier,
                TowerSpriteFrameBuilder.poseOf(burst)).crownAt(tower.getX(), tower.getY(), this.scale).y();
    }

    /**
     * The points of a tail behind a shot {@code flown} of a way {@code length} pixels long, from its head back, each
     * where {@code at} puts that share of the way; never longer than the way flown.
     */
    private List<ShellTrail.Point> tail(double length, double flown, DoubleFunction<ShellTrail.Point> at) {
        double reach = length > 0 ? Math.min(flown, SPELL_TRAIL_CELLS * this.scale / length) : 0;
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
    private void curse(Tower tower, BurstTower burst, int tier, Curse curse) {
        EnemyFrameBuilder.runeFor(curse.kind()).ifPresent(glyph -> {
            double flown = this.flown(curse.flight());
            Vec2 from = curse.from();
            Vec2 to = curse.target().position();
            float hover = CURSE_HOVER_CELLS * this.scale;
            boolean cast = Math.hypot(from.x() - tower.getX(), from.y() - tower.getY()) < 1;
            float launch = cast ? this.crownHeight(tower, burst, tier) : hover;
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
            this.frame.addAt(new CurseDraw(glyph, head.x(), head.y(), CURSE_CELLS * this.scale,
                    new ShellTrail(trail, SPELL_TRAIL_WIDTH, points, this.gameTime), (float) this.animationSeconds),
                    head.y());
        });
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
        Vec2 muzzle = TowerAnchors.of(TowerSpriteFrameBuilder.kindLookOf(burst), tier,
                TowerSpriteFrameBuilder.poseOf(burst)).muzzleAt(tower.getX(), tower.getY(), this.scale, heading);
        float x = (float) (muzzle.x() + (stone.to().x() - muzzle.x()) * flown);
        float y = (float) (tower.getY() + (stone.to().y() - tower.getY()) * flown);
        float launch = tower.getY() - (float) muzzle.y();
        float peak = ProjectileFrameBuilder.lobPeak(Math.hypot(stone.to().x() - tower.getX(),
                stone.to().y() - tower.getY()) / this.scale, this.scale);
        float lift = ProjectileFrameBuilder.lobLift(launch, peak, flown);
        EffectLook tone = stone.charged() ? EffectLook.ARC : EffectLook.STONE;
        this.frame.addAt(new CannonballDraw(tone, x, y, lift, ProjectileFrameBuilder.lobShadowScale(flown), STONE_SIZE, x,
                y - lift, Optional.empty(), Optional.empty()), y);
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
