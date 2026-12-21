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
import td.ui.render.EffectLook;
import td.ui.render.FlameDraw;
import td.ui.render.RingDraw;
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
     * The fuel a second, in points, every Scorcher on an enemy pours into it together, from which its rim is a rung
     * hotter: one at its peak turns it white, only several pass that.
     */
    private static final float[] RUNGS = {28, 45, 72, 105, 184, 294};
    /** Steam is let off for this long once a reload starts. */
    private static final int STEAM_TICKS = MomentLength.LONG.ticks();
    /** A daemon's head leaps to its next prey this high, and rises this far as it goes, in cells. */
    private static final float LEAP_ARC_CELLS = 0.5f;
    private static final float RISE_CELLS = 0.45f;
    private static final int LEAP_TICKS = MomentLength.BLINK.ticks();
    /** A longer leap arcs this share of its length high. */
    private static final float LEAP_ARC_SHARE = 0.2f;
    private static final int TERROR_RING_TICKS = MomentLength.BEAT.ticks();
    private static final float BIGGER_PER_SOUL = 0.15f;
    /** A yeti is this many times as big as a daemon's head before its first soul, and swells as it roars. */
    private static final float YETI_SIZE = 1.3f;
    private static final float ROAR_SWELL = 0.5f;
    private static final int STORM_RISE_TICKS = MomentLength.QUICK.ticks();
    private static final float GUST_ALPHA = 0.7f;
    private static final int CAPTIVE_GONE_TICKS = MomentLength.BEAT.ticks();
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
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    private final List<FlameDraw.Stream> streams = new ArrayList<>();
    private final Map<EnemyMob, Burning> burning = new LinkedHashMap<>();

    ScorcherEffectFrameBuilder(SharedEffectFrameBuilder frame, GameWorld world, EnemyFrameBuilder.HeatSources heat) {
        this.frame = frame;
        this.world = world;
        this.heat = heat;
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
        this.loose(scorcher);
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
        this.streams.add(new FlameDraw.Stream(tower.getX(), tower.getY(), (float) heading, inner, scorcher.shownReach(),
                half, look.middle().halfWidthIn(half), look.middleHeat(), look.core().halfWidthIn(half),
                fireOf(look.fuel()), lit, spent,
                poured / ScorcherFuel.PULSE_TICKS));
        return muzzle;
    }

    /** Every captive it broke loose, and the end of each whose time was over a moment ago. */
    private void loose(ScorcherTower scorcher) {
        List<LooseMark> marks = scorcher.looseCaptives();
        for (int i = 0; i < marks.size(); i++) {
            switch (marks.get(i)) {
                case LooseMark.Hunt hunt -> this.hunt(hunt);
                case LooseMark.Storm storm -> this.storm(storm);
                case LooseMark.Flight flight -> this.captive(CaptiveDraw.Creature.DRAGON,
                        this.between(flight.from(), flight.at()), (float) flight.heading(), flight.reach(), 1f, 1f);
            }
        }
        List<SpentCaptive> spent = scorcher.spentCaptives();
        for (int i = 0; i < spent.size(); i++) {
            float gone = this.frame.progressOf(this.gameTime - spent.get(i).endedAtTick(), CAPTIVE_GONE_TICKS);
            if (gone >= 0f && gone < 1f) {
                this.gone(spent.get(i).last(), gone);
            }
        }
    }

    /** A daemon's head over its prey, bigger with each soul: it leaps there in an arc, and its terror rings out. */
    private void hunt(LooseMark.Hunt hunt) {
        LooseMark.Landing landing = hunt.landing();
        float landed = Math.max(0f, landing.ticks() - 1 + (float) this.interpolationAlpha);
        Vec2 prey = this.between(hunt.from(), hunt.at());
        Vec2 leaptFrom = landing.leaptFrom();
        float cells = (float) Math.hypot(prey.x() - leaptFrom.x(), prey.y() - leaptFrom.y()) / this.scale;
        // Every leap is quick, a long one from its chains too, since it pours from the moment it leaps: a prey can fall
        // before a slower head would reach it. A long one arcs higher.
        float leapt = Math.min(1f, landed / LEAP_TICKS);
        float arc = this.scale * Math.max(LEAP_ARC_CELLS, LEAP_ARC_SHARE * cells);
        Vec2 head = new Vec2(leaptFrom.x() + (prey.x() - leaptFrom.x()) * leapt,
                leaptFrom.y() + (prey.y() - leaptFrom.y()) * leapt - arc * 4f * leapt * (1f - leapt));
        float terror = (landed - LEAP_TICKS) / TERROR_RING_TICKS;
        if (terror > 0f && terror < 1f) {
            this.ring(EffectLook.SOUL_FIRE, prey, landing.terrorReach() * (float) Easing.out(terror), 1f - terror);
        }
        this.captive(CaptiveDraw.Creature.DAEMON_HEAD, head, 0f, 0f, sizeOf(hunt), 1f);
    }

    private static float sizeOf(LooseMark.Hunt hunt) {
        return 1f + BIGGER_PER_SOUL * hunt.souls();
    }

    /** A yeti in the storm it blows, out as far as it has grown, a ring running out with each gust. */
    private void storm(LooseMark.Storm storm) {
        float blown = Math.max(0f, storm.ticks() - 1 + (float) this.interpolationAlpha);
        float reach = (float) (storm.reachBefore()
                + (storm.reach() - storm.reachBefore()) * this.interpolationAlpha);
        float shown = Math.min(1f, blown / STORM_RISE_TICKS);
        float gust = blown % ScorcherFuel.PULSE_TICKS / ScorcherFuel.PULSE_TICKS;
        this.captive(CaptiveDraw.Creature.YETI, storm.at(), 0f, reach, YETI_SIZE, shown);
        if (blown >= ScorcherFuel.PULSE_TICKS) {
            this.ring(EffectLook.COLD_BREATH, storm.at(), reach * (float) Easing.out(gust), GUST_ALPHA * (1f - gust));
        }
    }

    /** A captive {@code gone} of the way back to its chains: a head fades as it rises, a yeti roars its frost out. */
    private void gone(LooseMark last, float gone) {
        switch (last) {
            case LooseMark.Hunt hunt -> this.captive(CaptiveDraw.Creature.DAEMON_HEAD,
                    new Vec2(hunt.at().x(), hunt.at().y() - this.scale * RISE_CELLS * gone), 0f, 0f,
                    sizeOf(hunt), 1f - gone);
            case LooseMark.Storm storm -> {
                this.captive(CaptiveDraw.Creature.YETI, storm.at(), 0f, storm.reach(),
                        YETI_SIZE * (1f + ROAR_SWELL * (float) Easing.out(gone)), 1f - gone);
                this.ring(EffectLook.CRYO_BRIGHT, storm.at(), storm.reach() * (float) Easing.out(gone), 1f - gone);
                this.ring(EffectLook.CRYO_BRIGHT, storm.at(), storm.reach() * (float) Easing.out(gone * gone), 1f - gone);
            }
            case LooseMark.Flight _ -> {
            }
        }
    }

    private void captive(CaptiveDraw.Creature creature, Vec2 at, float heading, float reach, float size, float alpha) {
        this.frame.add(new CaptiveDraw(creature, (float) at.x(), (float) at.y(), heading, reach, size, this.scale,
                alpha));
    }

    private void ring(EffectLook look, Vec2 at, float radius, float alpha) {
        this.frame.add(new RingDraw(look, (float) at.x(), (float) at.y(), radius, alpha));
    }

    /** Between {@code from} a tick ago and {@code at} now, by the frame's share of the next tick. */
    private Vec2 between(Vec2 from, Vec2 at) {
        return new Vec2(this.frame.lerp(from.x(), at.x()), this.frame.lerp(from.y(), at.y()));
    }

    /** Shards of the ice its frost made, thrown out over every enemy the burst reaches. */
    private void shatters(ScorcherTower scorcher) {
        List<ShatterMark> marks = scorcher.shatterMarks();
        for (int i = 0; i < marks.size(); i++) {
            this.frame.shatter(marks.get(i));
        }
    }

    /**
     * Each pool its Possession passed on lately: a tongue of Soulfire that lifts off the carrier that fell, arcs over and
     * sinks into its heir.
     */
    private void possessions(ScorcherTower scorcher) {
        List<PossessionLeap> leaps = scorcher.possessionLeaps();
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
            this.captive(CaptiveDraw.Creature.SOUL_FLAME, arcAt(from, to, arc, t),
                    (float) Math.atan2(ahead.y() - behind.y(), ahead.x() - behind.x()), 0f, size, 1f);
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
     * Sets every enemy a stream fed this frame burning, as hot as all of them burn it together, from the nozzle of the
     * one that feeds it most. Called once every Scorcher is added.
     */
    void feed() {
        for (Map.Entry<EnemyMob, Burning> fed : this.burning.entrySet()) {
            Burning fire = fed.getValue();
            this.heat.add(fed.getKey(), heatOf(fire.fuel() + fire.soulfire()), (float) fire.nozzle().x(),
                    (float) fire.nozzle().y(), fire.soulfire() > fire.fuel(), true);
        }
    }

    /**
     * What every cone feeds one enemy a second, its burn and its Soulfire apart, the most one cone feeds it and the
     * nozzle of that cone.
     */
    private record Burning(float fuel, float soulfire, float most, Vec2 nozzle) {

        static Burning by(float fuelPerSecond, Vec2 nozzle, boolean soulfire) {
            return new Burning(soulfire ? 0f : fuelPerSecond, soulfire ? fuelPerSecond : 0f, fuelPerSecond, nozzle);
        }

        Burning with(Burning other) {
            return new Burning(this.fuel + other.fuel, this.soulfire + other.soulfire, Math.max(this.most, other.most),
                    other.most > this.most ? other.nozzle : this.nozzle);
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
            this.frame.addAt(new FlameDraw(this.streams, this.scale, this.frame.tickSeconds()), 0f);
        }
    }
}
