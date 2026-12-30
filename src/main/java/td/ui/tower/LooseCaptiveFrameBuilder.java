package td.ui.tower;

import td.path.Vec2;
import td.tower.scorcher.LooseMark;
import td.tower.scorcher.ScorcherFuel;
import td.tower.scorcher.SpentCaptive;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.CaptiveDraw;
import td.ui.render.CaptivePass;
import td.ui.render.CaptivePassDraw;
import td.ui.render.DragonFireDraw;
import td.ui.render.EffectLook;
import td.ui.render.RingDraw;
import td.util.ThreadConfined;

import java.util.List;

/** Builds the captives a Scorcher broke loose, out on the board: how each comes there, what it does there and how it goes. */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class LooseCaptiveFrameBuilder {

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
    private static final int ROAR_TICKS = MomentLength.BEAT.ticks();
    /** The Dragon and its fire fly on past the edge until the last tongue behind it is out. */
    private static final int FLY_OUT_TICKS = MomentLength.BEAT.ticks();

    private final SharedEffectFrameBuilder frame;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;

    LooseCaptiveFrameBuilder(SharedEffectFrameBuilder frame) {
        this.frame = frame;
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
    }

    /** Every captive {@code loose}, and the end of each {@code spent}, whose time was over a moment ago. */
    void add(List<LooseMark> loose, List<SpentCaptive> spent) {
        for (int i = 0; i < loose.size(); i++) {
            switch (loose.get(i)) {
                case LooseMark.Leaving leaving -> this.comingIn(leaving);
                case LooseMark.Hunt hunt -> this.hunt(hunt);
                case LooseMark.Storm storm -> this.storm(storm);
                case LooseMark.Flight flight -> this.flight(flight, 0f);
            }
        }
        for (int i = 0; i < spent.size(); i++) {
            int ticks = this.gameTime - spent.get(i).endedAtTick();
            if (ticks >= 0) {
                this.gone(spent.get(i), ticks + (float) this.interpolationAlpha);
            }
        }
    }

    /** How many ticks after its time was over {@code spent} begins to form on its stand again: once it is gone from the board. */
    static int goneAfter(SpentCaptive spent) {
        return switch (spent.last()) {
            case LooseMark.Leaving _ -> 0;
            case LooseMark.Storm _ when !spent.cutShort() -> ROAR_TICKS + CaptivePasses.BODY_TICKS;
            case LooseMark.Flight _ when !spent.cutShort() -> FLY_OUT_TICKS;
            case LooseMark.Hunt _, LooseMark.Storm _, LooseMark.Flight _ -> CaptivePasses.BODY_TICKS;
        };
    }

    /** One that flies in, still short of where it begins; any other is nowhere until it is there. */
    private void comingIn(LooseMark.Leaving leaving) {
        if (leaving.step() > 0f) {
            double before = leaving.step() * (leaving.ticksLeft() + 1 - this.interpolationAlpha);
            Vec2 at = along(leaving.at(), leaving.heading(), -before);
            this.captive(CaptiveDraw.Creature.DRAGON, at, (float) leaving.heading(), 0f, 1f, 1f);
            this.fire(at, leaving.heading(), leaving.reach(), -before, 1f);
        }
    }

    /** The point {@code far} from {@code at} along {@code heading}. */
    private static Vec2 along(Vec2 at, double heading, double far) {
        return new Vec2(at.x() + Math.cos(heading) * far, at.y() + Math.sin(heading) * far);
    }

    /**
     * A daemon over its prey, bigger with each soul: it bursts out of its fire on the first and leaps to each other in an
     * arc, and its terror rings out.
     */
    private void hunt(LooseMark.Hunt hunt) {
        LooseMark.Landing landing = hunt.landing();
        float landed = Math.max(0f, landing.ticks() - 1 + (float) this.interpolationAlpha);
        Vec2 prey = this.between(hunt.from(), hunt.at());
        boolean leaps = landing.ticks() < hunt.ticks();
        Vec2 daemon = prey;
        if (leaps && landed < LEAP_TICKS) {
            // Every leap is quick, since it pours from the moment it leaps: a prey can fall before a slower one would
            // reach it. A long one arcs higher.
            float leapt = landed / LEAP_TICKS;
            Vec2 leaptFrom = landing.leaptFrom();
            daemon = new Vec2(leaptFrom.x() + (prey.x() - leaptFrom.x()) * leapt, leaptFrom.y()
                    + (prey.y() - leaptFrom.y()) * leapt - this.leapArc(leaptFrom, prey) * 4f * leapt * (1f - leapt));
        }
        float terror = (landed - (leaps ? LEAP_TICKS : 0)) / TERROR_RING_TICKS;
        if (terror > 0f && terror < 1f) {
            this.ring(EffectLook.SOUL_FIRE, prey, landing.terrorReach() * (float) Easing.out(terror), 1f - terror);
        }
        this.appearing(this.draw(CaptiveDraw.Creature.DAEMON, daemon, 0f, 0f, sizeOf(hunt), 1f), hunt);
    }

    private static float sizeOf(LooseMark.Hunt hunt) {
        return 1f + BIGGER_PER_SOUL * hunt.souls();
    }

    /** A yeti in the storm it blows, out of which it bursts, out as far as it has grown, a ring running out with each gust. */
    private void storm(LooseMark.Storm storm) {
        float blown = Math.max(0f, storm.ticks() - 1 + (float) this.interpolationAlpha);
        float reach = (float) (storm.reachBefore()
                + (storm.reach() - storm.reachBefore()) * this.interpolationAlpha);
        float risen = Math.min(1f, blown / STORM_RISE_TICKS);
        float gust = blown % ScorcherFuel.PULSE_TICKS / ScorcherFuel.PULSE_TICKS;
        this.captive(CaptiveDraw.Creature.YETI, storm.at(), 0f, reach * (float) Easing.out(risen), 0f, risen);
        this.appearing(this.draw(CaptiveDraw.Creature.YETI, storm.at(), 0f, 0f, YETI_SIZE, 1f), storm);
        if (blown >= ScorcherFuel.PULSE_TICKS) {
            this.ring(EffectLook.COLD_BREATH, storm.at(), reach * (float) Easing.out(gust), GUST_ALPHA * (1f - gust));
        }
    }

    /**
     * A captive {@code since} ticks after its time was over, going from the board: a yeti roars its frost out first, the
     * Dragon flies on until it is out of sight, and one cut short is gone where it was.
     */
    private void gone(SpentCaptive spent, float since) {
        switch (spent.last()) {
            case LooseMark.Leaving _ -> {
            }
            case LooseMark.Hunt hunt ->
                    this.vanishing(this.draw(CaptiveDraw.Creature.DAEMON, hunt.at(), 0f, 0f, sizeOf(hunt), 1f), since);
            case LooseMark.Storm storm -> {
                float roar = spent.cutShort() ? 1f : Math.min(1f, since / ROAR_TICKS);
                CaptiveDraw yeti = this.draw(CaptiveDraw.Creature.YETI, storm.at(), 0f, 0f, YETI_SIZE, 1f);
                float left = 1f - (spent.cutShort() ? since / CaptivePasses.PASS_TICKS : roar);
                if (left > 0f) {
                    this.captive(CaptiveDraw.Creature.YETI, storm.at(), 0f, storm.reach(), 0f, left);
                }
                if (roar < 1f) {
                    this.captive(CaptiveDraw.Creature.YETI, storm.at(), 0f, 0f,
                            YETI_SIZE * (1f + ROAR_SWELL * (float) Math.sin(Math.PI * roar)), 1f);
                    this.ring(EffectLook.CRYO_BRIGHT, storm.at(), storm.reach() * (float) Easing.out(roar), 1f - roar);
                    this.ring(EffectLook.CRYO_BRIGHT, storm.at(), storm.reach() * (float) Easing.out(roar * roar), 1f - roar);
                } else {
                    this.vanishing(yeti, spent.cutShort() ? since : since - ROAR_TICKS);
                }
            }
            case LooseMark.Flight flight -> {
                if (spent.cutShort()) {
                    this.vanishing(this.draw(CaptiveDraw.Creature.DRAGON, flight.at(), (float) flight.heading(), 0f, 1f, 1f),
                            since);
                    float left = 1f - since / CaptivePasses.PASS_TICKS;
                    if (left > 0f) {
                        this.fire(flight.at(), flight.heading(), flight.reach(), stepOf(flight) * flight.ticks(), left);
                    }
                } else {
                    this.flight(flight, since);
                }
            }
        }
    }

    /** The Dragon on its flight {@code past} ticks after the last one it flew, and its fire, which burns out behind it. */
    private void flight(LooseMark.Flight flight, float past) {
        double step = stepOf(flight);
        Vec2 at = past > 0f ? along(flight.at(), flight.heading(), step * past) : this.between(flight.from(), flight.at());
        if (past < FLY_OUT_TICKS) {
            this.captive(CaptiveDraw.Creature.DRAGON, at, (float) flight.heading(), 0f, 1f, 1f);
            double ticks = flight.ticks() + (past > 0f ? past : this.interpolationAlpha - 1);
            this.fire(at, flight.heading(), flight.reach(), step * ticks, 1f);
        }
    }

    /** How far it flies in a tick. */
    private static double stepOf(LooseMark.Flight flight) {
        return Math.hypot(flight.at().x() - flight.from().x(), flight.at().y() - flight.from().y());
    }

    /** What the Dragon at {@code at} pours, {@code flown} pixels past the board's edge. */
    private void fire(Vec2 at, double heading, float reach, double flown, float left) {
        this.frame.addAt(new DragonFireDraw((float) at.x(), (float) at.y(), (float) heading, reach, this.scale,
                (float) (flown / this.scale), left), (float) at.y());
    }

    /** {@code captive}, bursting out of its element while what {@code mark} does has only begun. */
    private void appearing(CaptiveDraw captive, LooseMark mark) {
        float share = (mark.ticks() - 1 + (float) this.interpolationAlpha) / CaptivePasses.PASS_TICKS;
        this.frame.add(share < 1f ? new CaptivePassDraw(captive, new CaptivePass(CaptivePass.Way.APPEARING, Math.max(0f, share)))
                : captive);
    }

    /** {@code captive} {@code since} ticks after it began to vanish, while anything is left of it. */
    private void vanishing(CaptiveDraw captive, float since) {
        float share = since / CaptivePasses.PASS_TICKS;
        if (share < 1f) {
            this.frame.add(new CaptivePassDraw(captive, new CaptivePass(CaptivePass.Way.VANISHING, share)));
        }
    }

    /** How high a captive's leap from {@code from} to {@code to} arcs, in pixels: higher the longer it is. */
    private float leapArc(Vec2 from, Vec2 to) {
        float cells = (float) Math.hypot(to.x() - from.x(), to.y() - from.y()) / this.scale;
        return this.scale * Math.max(LEAP_ARC_CELLS, LEAP_ARC_SHARE * cells);
    }

    private void captive(CaptiveDraw.Creature creature, Vec2 at, float heading, float reach, float size, float alpha) {
        this.frame.add(this.draw(creature, at, heading, reach, size, alpha));
    }

    private CaptiveDraw draw(CaptiveDraw.Creature creature, Vec2 at, float heading, float reach, float size, float alpha) {
        return new CaptiveDraw(creature, (float) at.x(), (float) at.y(), heading, reach, size, this.scale, alpha);
    }

    private void ring(EffectLook look, Vec2 at, float radius, float alpha) {
        this.frame.add(new RingDraw(look, (float) at.x(), (float) at.y(), radius, alpha));
    }

    /** Between {@code from} a tick ago and {@code at} now, by the frame's share of the next tick. */
    private Vec2 between(Vec2 from, Vec2 at) {
        return new Vec2(this.frame.lerp(from.x(), at.x()), this.frame.lerp(from.y(), at.y()));
    }
}
