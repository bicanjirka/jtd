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
    /** Steam is let off for this long once a reload starts. */
    private static final int STEAM_TICKS = MomentLength.LONG.ticks();
    /** A captive's leap arcs at least this high, in cells. */
    private static final float LEAP_ARC_CELLS = 0.5f;
    private static final int LEAP_TICKS = MomentLength.BLINK.ticks();
    /** A longer leap arcs this share of its length high. */
    private static final float LEAP_ARC_SHARE = 0.2f;
    private static final int TERROR_RING_TICKS = MomentLength.BEAT.ticks();
    private static final float BIGGER_PER_SOUL = CaptiveDraw.SIZE_STEP;
    /** How big a yeti is, and how much bigger it swells as it roars. */
    private static final float YETI_SIZE = 1f + 2 * CaptiveDraw.SIZE_STEP;
    private static final float ROAR_SWELL = 0.5f;
    private static final int STORM_RISE_TICKS = MomentLength.QUICK.ticks();
    private static final float GUST_ALPHA = 0.7f;
    private static final int CAPTIVE_GONE_TICKS = MomentLength.BEAT.ticks();
    /** A captive breaking loose bursts off its stand in a ring of its fire, from its footing's edge out this far, over this long. */
    private static final int SNAP_TICKS = MomentLength.BEAT.ticks();
    private static final float SNAP_FROM_CELLS = 0.4f;
    private static final float SNAP_CELLS = 0.95f;
    /** The burst is a band of rings this far apart, in cells, each fainter inward. */
    private static final float SNAP_BAND_CELLS = 0.05f;
    private static final float[] SNAP_BAND = {1f, 0.75f, 0.5f};
    /** The Dragon takes off from its stand and catches up with its flight over this long. */
    private static final int TAKE_OFF_TICKS = MomentLength.QUICK.ticks();
    /** From this share of its take-off on it turns into the heading of its flight. */
    private static final float BANKS_FROM = 0.3f;
    /**
     * A captive whose time is over goes back to its chains, its stand bare until it lands: a daemon or a yeti leaps there
     * this quickly, the Dragon flies back from the edge it left by over this long; the Dragon, stretched out, lands this share of its
     * size, as long as it is coiled, and a daemon at the size it has on its chains, however big it grew.
     */
    private static final int HOME_TICKS = MomentLength.SHORT.ticks();
    private static final int FLIGHT_HOME_TICKS = MomentLength.LONG.ticks();
    private static final float DRAGON_LANDING_SIZE = 0.45f;
    private static final float DAEMON_LANDING_SIZE = 1f;
    /** How far down the screen from the middle of its stand a chained captive's feet are, in cells. */
    private static final float SEAT_CELLS = 0.3f;
    /** A yeti flies at no less than this share of its size, so it never shrinks to a badge. */
    private static final float YETI_FLYING_SIZE = 0.75f;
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
        this.loose(new Vec2(tower.getX(), tower.getY()), scorcher);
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

    /**
     * Every captive it broke loose from its {@code chains}, the links it snapped as it went, and the end and the way back
     * of each whose time was over a moment ago.
     */
    private void loose(Vec2 chains, ScorcherTower scorcher) {
        List<LooseMark> marks = scorcher.lingering().looseCaptives();
        for (int i = 0; i < marks.size(); i++) {
            LooseMark mark = marks.get(i);
            this.snap(chains, mark);
            switch (mark) {
                case LooseMark.Hunt hunt -> this.hunt(chains, hunt);
                case LooseMark.Storm storm -> this.storm(chains, storm);
                case LooseMark.Flight flight -> this.flight(chains, flight);
            }
        }
        List<SpentCaptive> spent = scorcher.lingering().spentCaptives();
        for (int i = 0; i < spent.size(); i++) {
            // Counted as the bare stand's pose counts it, so the captive lands on the frame before the stand holds it again.
            int ticks = this.gameTime - spent.get(i).endedAtTick();
            int away = awayFor(spent.get(i).last());
            if (ticks >= 0 && ticks < away) {
                this.gone(chains, spent.get(i).last(), Math.min(away, ticks + (float) this.interpolationAlpha));
            }
        }
    }

    /** How many ticks a captive whose time is over, showing {@code last}, takes to be back on its chains. */
    static int awayFor(LooseMark last) {
        return switch (last) {
            case LooseMark.Hunt _ -> HOME_TICKS;
            case LooseMark.Storm _ -> CAPTIVE_GONE_TICKS + HOME_TICKS;
            case LooseMark.Flight _ -> FLIGHT_HOME_TICKS;
        };
    }

    /** {@code mark}'s captive bursting off its stand at its {@code chains} as it breaks loose, in a ring of its fire. */
    private void snap(Vec2 chains, LooseMark mark) {
        float snapped = (mark.ticks() + (float) this.interpolationAlpha) / SNAP_TICKS;
        if (snapped < 0f || snapped >= 1f) {
            return;
        }
        EffectLook[] fire = switch (mark) {
            case LooseMark.Hunt _ -> new EffectLook[] {EffectLook.SOUL_HEAT, EffectLook.SOUL_FIRE};
            case LooseMark.Storm _ -> new EffectLook[] {EffectLook.COLD_BREATH_CORE, EffectLook.COLD_BREATH};
            case LooseMark.Flight _ -> new EffectLook[] {EffectLook.FIRE, EffectLook.DRAGON_FIRE};
        };
        float out = SNAP_FROM_CELLS + (SNAP_CELLS - SNAP_FROM_CELLS) * (float) Easing.out(snapped);
        for (int i = 0; i < SNAP_BAND.length; i++) {
            this.ring(fire[Math.min(i, 1)], chains, this.scale * Math.max(SNAP_FROM_CELLS, out - i * SNAP_BAND_CELLS),
                    SNAP_BAND[i] * (1f - snapped));
        }
    }

    /** A daemon over its prey, bigger with each soul: it leaps there in an arc, and its terror rings out. */
    private void hunt(Vec2 chains, LooseMark.Hunt hunt) {
        LooseMark.Landing landing = hunt.landing();
        float landed = Math.max(0f, landing.ticks() - 1 + (float) this.interpolationAlpha);
        Vec2 prey = this.between(hunt.from(), hunt.at());
        Vec2 leaptFrom = landing.leaptFrom().equals(chains) ? this.seat(chains) : landing.leaptFrom();
        // Every leap is quick, a long one from its chains too, since it pours from the moment it leaps: a prey can fall
        // before a slower one would reach it. A long one arcs higher.
        float leapt = Math.min(1f, landed / LEAP_TICKS);
        float arc = this.leapArc(leaptFrom, prey);
        Vec2 daemon = new Vec2(leaptFrom.x() + (prey.x() - leaptFrom.x()) * leapt,
                leaptFrom.y() + (prey.y() - leaptFrom.y()) * leapt - arc * 4f * leapt * (1f - leapt));
        float terror = (landed - LEAP_TICKS) / TERROR_RING_TICKS;
        if (terror > 0f && terror < 1f) {
            this.ring(EffectLook.SOUL_FIRE, prey, landing.terrorReach() * (float) Easing.out(terror), 1f - terror);
        }
        this.captive(CaptiveDraw.Creature.DAEMON, daemon, 0f, 0f, sizeOf(hunt), 1f);
    }

    private static float sizeOf(LooseMark.Hunt hunt) {
        return 1f + BIGGER_PER_SOUL * hunt.souls();
    }

    /**
     * A yeti in the storm it blows, out as far as it has grown, a ring running out with each gust; first it leaps there
     * from its {@code chains} as the storm rises.
     */
    private void storm(Vec2 chains, LooseMark.Storm storm) {
        float blown = Math.max(0f, storm.ticks() - 1 + (float) this.interpolationAlpha);
        float reach = (float) (storm.reachBefore()
                + (storm.reach() - storm.reachBefore()) * this.interpolationAlpha);
        float shown = Math.min(1f, blown / STORM_RISE_TICKS);
        float gust = blown % ScorcherFuel.PULSE_TICKS / ScorcherFuel.PULSE_TICKS;
        if (shown < 1f) {
            // The storm is blown by the yeti, so its ground spreads only as the yeti comes down into it.
            this.captive(CaptiveDraw.Creature.YETI, storm.at(), 0f, reach * shown * shown, 0f, shown);
            this.captive(CaptiveDraw.Creature.YETI, this.leapAt(this.seat(chains), storm.at(), shown), 0f, 0f,
                    YETI_SIZE * (YETI_FLYING_SIZE + (1 - YETI_FLYING_SIZE) * shown), 1f);
        } else {
            this.captive(CaptiveDraw.Creature.YETI, storm.at(), 0f, reach, YETI_SIZE, 1f);
        }
        if (blown >= ScorcherFuel.PULSE_TICKS) {
            this.ring(EffectLook.COLD_BREATH, storm.at(), reach * (float) Easing.out(gust), GUST_ALPHA * (1f - gust));
        }
    }

    /**
     * A captive {@code since} ticks after its time was over, on its way back to its {@code chains}: a daemon leaps home
     * from its last prey, a yeti roars its frost out first, the Dragon flies back in from the edge it left by.
     */
    private void gone(Vec2 chains, LooseMark last, float since) {
        switch (last) {
            case LooseMark.Hunt hunt -> {
                float t = since / HOME_TICKS;
                float size = sizeOf(hunt);
                this.captive(CaptiveDraw.Creature.DAEMON, this.leapAt(hunt.at(), this.seat(chains), t), 0f, 0f,
                        size + (DAEMON_LANDING_SIZE - size) * t * t, 1f);
            }
            case LooseMark.Storm storm -> {
                float roar = since / CAPTIVE_GONE_TICKS;
                if (roar < 1f) {
                    this.captive(CaptiveDraw.Creature.YETI, storm.at(), 0f, storm.reach(), 0f, 1f - roar);
                    this.captive(CaptiveDraw.Creature.YETI, storm.at(), 0f, 0f,
                            YETI_SIZE * (1f + ROAR_SWELL * (float) Math.sin(Math.PI * roar)), 1f);
                    this.ring(EffectLook.CRYO_BRIGHT, storm.at(), storm.reach() * (float) Easing.out(roar), 1f - roar);
                    this.ring(EffectLook.CRYO_BRIGHT, storm.at(), storm.reach() * (float) Easing.out(roar * roar), 1f - roar);
                } else {
                    float t = (since - CAPTIVE_GONE_TICKS) / HOME_TICKS;
                    this.captive(CaptiveDraw.Creature.YETI, this.leapAt(storm.at(), this.seat(chains), t), 0f, 0f,
                            YETI_SIZE * (1f - (1f - YETI_FLYING_SIZE) * t), 1f);
                }
            }
            case LooseMark.Flight flight -> {
                float t = (float) Easing.out(since / FLIGHT_HOME_TICKS);
                Vec2 at = new Vec2(flight.at().x() + (chains.x() - flight.at().x()) * t,
                        flight.at().y() + (chains.y() - flight.at().y()) * t);
                this.captive(CaptiveDraw.Creature.DRAGON, at,
                        (float) Math.atan2(chains.y() - flight.at().y(), chains.x() - flight.at().x()), 0f,
                        1f - (1f - DRAGON_LANDING_SIZE) * t * t, 1f);
            }
        }
    }

    /**
     * The Dragon on its flight, its swath behind it; just loose, it takes off from its {@code chains} and catches up with
     * the flight, growing to its size.
     */
    private void flight(Vec2 chains, LooseMark.Flight flight) {
        Vec2 at = this.between(flight.from(), flight.at());
        float share = (flight.ticks() + (float) this.interpolationAlpha) / TAKE_OFF_TICKS;
        if (share >= 1f) {
            this.captive(CaptiveDraw.Creature.DRAGON, at, (float) flight.heading(), flight.reach(), 1f, 1f);
            return;
        }
        float t = (float) Easing.inOut(share);
        // What it burns shows as the Dragon comes to it, not before.
        this.captive(CaptiveDraw.Creature.DRAGON, at, (float) flight.heading(), flight.reach(), 0f, t);
        Vec2 up = arcAt(chains, at, this.leapArc(chains, at), t);
        double off = Math.atan2(at.y() - chains.y(), at.x() - chains.x());
        // It banks into its flight as it comes up with it: its line may run the other way.
        double turn = Math.IEEEremainder(flight.heading() - off, 2 * Math.PI)
                * Easing.inOut(Math.max(0, (share - BANKS_FROM) / (1 - BANKS_FROM)));
        this.captive(CaptiveDraw.Creature.DRAGON, up, (float) (off + turn), 0f,
                DRAGON_LANDING_SIZE + (1f - DRAGON_LANDING_SIZE) * t, 1f);
    }

    /** The spot whose leap starts or ends as deep in the stand as the captive sat there: what it leaps on it stands clear above. */
    private Vec2 seat(Vec2 chains) {
        return new Vec2(chains.x(), chains.y() + SEAT_CELLS * this.scale);
    }

    /** Where a leap from {@code from} to {@code to} is, {@code t} of the way. */
    private Vec2 leapAt(Vec2 from, Vec2 to, float t) {
        return arcAt(from, to, this.leapArc(from, to), t);
    }

    /** How high a captive's leap from {@code from} to {@code to} arcs, in pixels: higher the longer it is. */
    private float leapArc(Vec2 from, Vec2 to) {
        float cells = (float) Math.hypot(to.x() - from.x(), to.y() - from.y()) / this.scale;
        return this.scale * Math.max(LEAP_ARC_CELLS, LEAP_ARC_SHARE * cells);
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
            this.frame.addAt(FlameDraw.of(this.streams, this.scale, this.frame.tickSeconds()), 0f);
        }
    }
}
