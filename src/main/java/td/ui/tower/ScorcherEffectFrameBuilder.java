package td.ui.tower;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.path.Vec2;
import td.tower.ShatterMark;
import td.tower.Tower;
import td.tower.scorcher.Caught;
import td.tower.scorcher.LooseMark;
import td.tower.scorcher.PossessionLeap;
import td.tower.scorcher.ScorcherFuel;
import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.SpentCaptive;
import td.tower.scorcher.StreamLook;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.CaptiveDraw;
import td.ui.render.FlameDraw;
import td.ui.render.SteamDraw;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

/**
 * Builds what a Scorcher shows: the cone of its stream, which one flame paints with every other, the fire on the enemies
 * it feeds, the steam as it stops, the captives it broke loose and the ice its frost made bursting.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class ScorcherEffectFrameBuilder {

    /** A stream shoots out of its nozzle over this many ticks, and its tail follows it out over as many as it ends. */
    private static final float LIGHTING_TICKS = 4f;
    private static final int SPENT_TICKS = 5;
    /**
     * Aimed this far down the board, as a sine, its flame is painted over its own tower too, inside a round this many cells
     * wide round its footing, a pixel nearer the eye than the tower.
     */
    private static final double NECK_FROM = 0.15;
    private static final float NECK_CELLS = 0.6f;
    private static final float NECK_AFTER = 1f;
    /**
     * The fuel a second, in points, every Scorcher on an enemy pours into it together, from which its rim is a rung
     * hotter: one at its peak turns it white, only several pass that.
     */
    private static final float[] RUNGS = {28, 45, 72, 105, 184, 294};
    /** What the Dragon poured into an enemy as it passed glows down for this long: past its fire, which hides it at first. */
    private static final int DRAGON_BURN_TICKS = MomentLength.SLOW.ticks();
    /** Steam is let off for this long once a reload starts. */
    private static final int STEAM_TICKS = MomentLength.LONG.ticks();
    /**
     * Possession's leap: how long it takes; an arc no higher than this share of its length; it swells out over its first
     * share and sinks in over its last; its heading is read this far either side.
     */
    private static final int POSSESSION_LEAP_TICKS = MomentLength.SHORT.ticks();
    private static final float POSSESSION_ARC_SHARE = 0.4f;
    private static final float POSSESSION_ARC_CELLS = 0.4f;
    private static final float LIFT_OFF = 0.18f;
    private static final float SINK_IN = 0.22f;
    private static final float HEADING_STEP = 0.03f;

    private final SharedEffectFrameBuilder frame;
    private final GameWorld world;
    private final EnemyFrameBuilder.HeatSources heat;
    private final LooseCaptiveFrameBuilder captives;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    private final List<FlameDraw.Stream> streams = new ArrayList<>();
    private final Map<EnemyMob, Burning> burning = new LinkedHashMap<>();

    ScorcherEffectFrameBuilder(SharedEffectFrameBuilder frame, GameWorld world, EnemyFrameBuilder.HeatSources heat) {
        this.frame = frame;
        this.world = world;
        this.heat = heat;
        this.captives = new LooseCaptiveFrameBuilder(frame);
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
    }

    /** How hot fuel of {@code fuelPerSecond} points burns a body: 0 to 1, by the rung of the rim's ladder it reaches. */
    static float heatOf(float fuelPerSecond) {
        int rung = 0;
        while (rung < RUNGS.length && fuelPerSecond >= RUNGS[rung]) {
            rung++;
        }
        return rung / (float) RUNGS.length;
    }

    /**
     * While it streams, its cone, stretched while it holds its prey, which the frame's flame paints with every other, and
     * each enemy it fed; the cone's tail and the steam once it stops.
     */
    void add(Tower tower, ScorcherTower scorcher) {
        List<LooseMark> loose = scorcher.lingering().looseCaptives();
        List<SpentCaptive> spentLately = scorcher.lingering().spentCaptives();
        this.captives.add(loose, spentLately);
        this.flownOver(loose, spentLately);
        this.shatters(scorcher);
        this.possessions(scorcher);
        if (!scorcher.isStreaming()) {
            this.steam(tower, scorcher);
            OptionalInt since = scorcher.ticksSinceStreamEnded(this.gameTime, SPENT_TICKS);
            if (since.isPresent()) {
                float gone = since.getAsInt() + (float) this.interpolationAlpha;
                float spent = gone / SPENT_TICKS;
                if (spent > 0f && spent < 1f) {
                    this.cone(tower, scorcher, scorcher.streamTicks() - 1 + gone, 1f, spent);
                }
            }
            return;
        }
        float poured = scorcher.streamTicks() - 1 + (float) this.interpolationAlpha;
        Vec2 muzzle = this.cone(tower, scorcher, poured, Math.clamp(poured / LIGHTING_TICKS, 0f, 1f), 0f);
        // Nobody shows burning before the fire shooting out has come to them.
        double front = poured < LIGHTING_TICKS ? scorcher.shownReach() * Easing.out(poured / LIGHTING_TICKS) : Double.MAX_VALUE;
        StreamLook look = scorcher.streamLook();
        boolean soulfire = look.fuel() == ScorcherFuel.DAEMONS_BLOOD;
        for (Caught fed : scorcher.caught()) {
            if (Math.hypot(fed.enemy().getX() - tower.getX(), fed.enemy().getY() - tower.getY()) > front) {
                continue;
            }
            this.burning.merge(fed.enemy(), Burning.by(fed.fuelPerSecond(), muzzle, soulfire), Burning::with);
        }
    }

    /** Whom a captive burned as it passed, one whose time is over too: as hot as the stream would burn them, and cooling. */
    private void flownOver(List<LooseMark> loose, List<SpentCaptive> spent) {
        for (int i = 0; i < loose.size(); i++) {
            this.cooling(loose.get(i), 0);
        }
        for (int i = 0; i < spent.size(); i++) {
            this.cooling(spent.get(i).last(), this.gameTime - spent.get(i).endedAtTick());
        }
    }

    /** Whom {@code captive} burned as it passed, {@code ticksPast} its last tick. */
    private void cooling(LooseMark captive, int ticksPast) {
        List<LooseMark.Burned> all = captive.burned();
        for (int i = 0; i < all.size(); i++) {
            LooseMark.Burned burned = all.get(i);
            float left = 1f - (captive.ticks() + ticksPast - burned.atTick() + (float) this.interpolationAlpha) / DRAGON_BURN_TICKS;
            if (left > 0f) {
                this.burning.merge(burned.enemy(), Burning.by(burned.fuelPerSecond() * left, captive.at(), false), Burning::with);
            }
        }
    }

    /** Its cone from the nozzle to its reach, {@code lit} of it shot out and {@code spent} of it gone
     * after {@code poured} ticks; the nozzle's place. */
    private Vec2 cone(Tower tower, ScorcherTower scorcher, float poured, float lit, float spent) {
        StreamLook look = scorcher.streamLook();
        double heading = scorcher.getTurretAim().radiansAt(this.interpolationAlpha);
        int tier = tower.upgradeTree().highestOpenTier(tower, this.world);
        Vec2 muzzle = ScorcherPoses.anchorsOf(scorcher, look, tier, heading)
                .muzzleAt(tower.getX(), tower.getY(), this.scale, heading);
        // The cone's apex is the tower's centre, where it pours from; it shows from the nozzle out.
        float inner = (float) Math.max(0, ((float) muzzle.x() - tower.getX()) * Math.cos(heading)
                + ((float) muzzle.y() - tower.getY()) * Math.sin(heading));
        float half = (float) scorcher.shownHalfWidthRadians();
        // The cone lies on the ground; the nozzle stands up on the tower, so the flame leaves it there and comes down.
        float liftX = (float) (muzzle.x() - tower.getX() - inner * Math.cos(heading));
        float liftY = (float) (muzzle.y() - tower.getY() - inner * Math.sin(heading));
        FlameDraw.Stream stream = new FlameDraw.Stream(tower.getX(), tower.getY(), (float) heading, inner,
                scorcher.shownReach(), half, look.middle().halfWidthIn(half), look.middleHeat(), look.core().halfWidthIn(half),
                fireOf(look.fuel()), lit, spent, poured / ScorcherFuel.PULSE_TICKS, liftX, liftY);
        this.streams.add(stream);
        // Aimed down the board its nozzle stands before its body, and so must the flame where it leaves it.
        if (Math.sin(heading) > NECK_FROM) {
            this.frame.addAt(FlameDraw.neck(stream, this.scale, this.frame.tickSeconds(),
                    new FlameDraw.Neck(tower.getX(), tower.getY(), NECK_CELLS * this.scale)), tower.getY() + NECK_AFTER);
        }
        return muzzle;
    }

    /** Shards of the ice its frost made, thrown out over every enemy the burst reaches. */
    private void shatters(ScorcherTower scorcher) {
        List<ShatterMark> marks = scorcher.lingering().shatterMarks();
        for (int i = 0; i < marks.size(); i++) {
            this.frame.shatter(marks.get(i));
        }
    }

    /**
     * Each pool its Possession passed on lately: a tongue of Soulfire that lifts off the carrier that fell, arcs over and
     * sinks into its heir.
     */
    private void possessions(ScorcherTower scorcher) {
        List<PossessionLeap> leaps = scorcher.lingering().possessionLeaps();
        for (int i = 0; i < leaps.size(); i++) {
            PossessionLeap leap = leaps.get(i);
            float t = (this.gameTime - leap.startedAtTick() + (float) this.interpolationAlpha) / POSSESSION_LEAP_TICKS;
            float size = Math.min(1f, Math.min(t / LIFT_OFF, (1 - t) / SINK_IN));
            if (size <= 0f) {
                continue;
            }
            EnemyMob heir = leap.heir();
            DefinedEnemyMob mob = heir.accept(defined -> defined);
            float below = EnemyMiddle.of(heir).below();
            Vec2 from = new Vec2(leap.from().x(), leap.from().y() + below);
            Vec2 to = new Vec2(this.frame.lerp(mob.appearance().prevX(), mob.getX()),
                    this.frame.lerp(mob.appearance().prevY(), mob.getY()) + below);
            // However near its heir, it arcs over clear of both, so that it is seen to pass on.
            float arc = Math.max(this.scale * POSSESSION_ARC_CELLS,
                    POSSESSION_ARC_SHARE * (float) Math.hypot(to.x() - from.x(), to.y() - from.y()));
            Vec2 ahead = arcAt(from, to, arc, Math.min(1f, t + HEADING_STEP));
            Vec2 behind = arcAt(from, to, arc, Math.max(0f, t - HEADING_STEP));
            Vec2 at = arcAt(from, to, arc, t);
            this.frame.add(new CaptiveDraw(CaptiveDraw.Creature.SOUL_FLAME, (float) at.x(), (float) at.y(),
                    (float) Math.atan2(ahead.y() - behind.y(), ahead.x() - behind.x()), 0f, size, this.scale, 1f));
        }
    }

    /** Where on an arc {@code arc} high from {@code from} to {@code to} a leap {@code t} of the way is: slow at its ends. */
    private static Vec2 arcAt(Vec2 from, Vec2 to, float arc, float t) {
        double eased = t * t * (3 - 2 * t);
        return new Vec2(from.x() + (to.x() - from.x()) * eased,
                from.y() + (to.y() - from.y()) * eased - arc * 4 * eased * (1 - eased));
    }

    /** The fire a stream of {@code fuel} is drawn in. */
    static FlameDraw.Fire fireOf(ScorcherFuel fuel) {
        return switch (fuel) {
            case OIL -> FlameDraw.Fire.FLAME;
            case DAEMONS_BLOOD -> FlameDraw.Fire.SOUL;
            case DRAGONS_BREATH -> FlameDraw.Fire.DRAGON;
            case YETIS_BREATH -> FlameDraw.Fire.COLD;
        };
    }

    /**
     * Sets every enemy a stream fed this frame, or a Dragon lately, burning, as hot as all of them burn it together, from
     * where the one that feeds it most pours. Called once every Scorcher is added.
     */
    void feed() {
        for (Map.Entry<EnemyMob, Burning> fed : this.burning.entrySet()) {
            Burning fire = fed.getValue();
            this.heat.add(fed.getKey(), heatOf(fire.fuel() + fire.soulfire()), (float) fire.from().x(),
                    (float) fire.from().y(), fire.soulfire() > fire.fuel(), true);
        }
    }

    /**
     * What every cone, and a Dragon that passed, feeds one enemy a second, its burn and its Soulfire apart, the most one
     * of them feeds it and where that one pours from.
     */
    private record Burning(float fuel, float soulfire, float most, Vec2 from) {

        static Burning by(float fuelPerSecond, Vec2 from, boolean soulfire) {
            return new Burning(soulfire ? 0f : fuelPerSecond, soulfire ? fuelPerSecond : 0f, fuelPerSecond, from);
        }

        Burning with(Burning other) {
            return new Burning(this.fuel + other.fuel, this.soulfire + other.soulfire, Math.max(this.most, other.most),
                    other.most > this.most ? other.from : this.from);
        }
    }

    /** The steam its nozzle lets off as its reload starts. */
    private void steam(Tower tower, ScorcherTower scorcher) {
        OptionalInt since = scorcher.ticksSinceStreamEnded(this.gameTime, STEAM_TICKS);
        if (since.isEmpty()) {
            return;
        }
        int tier = tower.upgradeTree().highestOpenTier(tower, this.world);
        double heading = scorcher.getTurretAim().radiansAt(this.interpolationAlpha);
        Vec2 muzzle = ScorcherPoses.anchorsOf(scorcher, scorcher.streamLook(), tier, heading)
                .muzzleAt(tower.getX(), tower.getY(), this.scale, heading);
        this.frame.add(new SteamDraw((float) muzzle.x(), (float) muzzle.y(), this.scale, this.frame.progressOf(since.getAsInt(), STEAM_TICKS),
                TowerSpriteFrameBuilder.seedOf(tower), this.frame.windOver(tower)));
    }

    /** Every stream of the frame as one flame; the enemies in it burn as enemies. */
    void finish() {
        if (!this.streams.isEmpty()) {
            this.frame.addAt(FlameDraw.of(this.streams, this.scale, this.frame.tickSeconds()), 0f);
        }
    }
}
