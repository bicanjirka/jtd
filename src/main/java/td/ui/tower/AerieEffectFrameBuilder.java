package td.ui.tower;

import td.effect.IceKind;
import td.path.Vec2;
import td.tower.ShatterMark;
import td.tower.Tower;
import td.tower.aerie.AerieTower;
import td.tower.aerie.EaglesMark;
import td.tower.aerie.IceWakeMark;
import td.tower.aerie.RingMark;
import td.tower.aerie.SpellMarks;
import td.ui.paint.MomentLength;
import td.ui.render.EagleFlightDraw;
import td.ui.render.FlockDraw;
import td.ui.render.FlockLook;
import td.ui.render.IceFrontDraw;
import td.ui.render.IceWakeDraw;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

/**
 * Builds what an Aerie shows round itself: the frost an Ice Wake holds, the shards of a shatter, the birds over
 * it, and its spell's eagles and rings of ice.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class AerieEffectFrameBuilder {

    /**
     * How many eagles a Moonstone Aerie sends; up the board, the way they face as they carry; over what share of their
     * flight home they turn from it toward home.
     */
    private static final int EAGLES_SENT = 2;
    private static final double UP = -Math.PI / 2;
    private static final float TURN_HOME = 0.3f;
    /**
     * Over its last cells a front draws in all that it drags behind it: it is gone at its reach, just past the farthest
     * corner, and nothing of it may still lie on the board then.
     */
    private static final float TAIL_GATHERS_CELLS = 4f;
    /** Birds rise this fast as their tower stirs, stay up this long after its last stir, and come down over this long. */
    private static final int STIR_RISE_TICKS = MomentLength.BEAT.ticks();
    private static final int STIR_HOLD_TICKS = MomentLength.SLOW.ticks();
    private static final int STIR_LAND_TICKS = MomentLength.LONG.ticks();

    private final SharedEffectFrameBuilder frame;
    private final GameWorld world;
    private final TowerCalm calm;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    private final double animationSeconds;
    /** Where each Aerie's missiles leave its spire and come home to it, in board pixels, by the Aerie's centre. */
    private final Map<Vec2, Vec2> launches = new LinkedHashMap<>();
    /** Every Aerie's wakes, drawn together once every tower is added, since wakes of several towers lie as one frost. */
    private final List<HeldWake> wakes = new ArrayList<>();
    /** Whether any Aerie's Alarm sounds in this frame. */
    private boolean alarmSounds;

    /**
     * Where a spell's eagles leave from and come home to: the ground under the middle of their two perches, how far each
     * perch stands to the side of it and how high over it, in board pixels.
     */
    private record Nest(Vec2 middle, float apart, float rise) {
    }

    /** A wake an Aerie's ice lays, and how far it reaches, in board pixels. */
    private record HeldWake(IceWakeMark mark, float radius) {
    }

    AerieEffectFrameBuilder(SharedEffectFrameBuilder frame, GameWorld world) {
        this.frame = frame;
        this.world = world;
        this.calm = new TowerCalm(world, frame.gameTime(), frame.interpolationAlpha());
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
        this.animationSeconds = frame.animationSeconds();
    }

    /**
     * The frost round every enemy an Ice Wake holds, the shards of ice that just burst, the
     * birds over it, and whether its Alarm sounds; the missile in flight is a projectile.
     */
    void add(Tower tower, AerieTower aerie) {
        TowerLook look = TowerBodyLooks.kindLookOf(aerie);
        if (aerie.alarmSounds()) {
            this.alarmSounds = true;
        }
        for (IceWakeMark wake : aerie.iceWakes()) {
            this.wakes.add(new HeldWake(wake, aerie.iceWakeRadius()));
        }
        for (ShatterMark mark : aerie.shatterMarks()) {
            this.frame.shatter(mark);
        }
        int tier = tower.upgradeTree().highestOpenTier(tower, this.world);
        Vec2 top = TowerAnchors.of(look, tier, TowerPose.idle()).topAt(tower.getX(), tower.getY(), this.scale);
        List<FlockDraw.Perch> perches = TowerAnchors.perchesAt(look, tier, (float) tower.getX(), (float) tower.getY(),
                this.scale);
        int out = this.spells(tower, aerie, perches.size() < 2 ? new Nest(top, 0f, 0f) : nestOf(perches));
        this.launches.put(new Vec2(tower.getX(), tower.getY()), top);
        this.flock(tower, aerie, tier, top, perches, out, TowerSpriteFrameBuilder.lifeSeconds(tower, this.animationSeconds));
    }

    /** The first two perches, where a spell's eagles leave from and come home to. */
    private static Nest nestOf(List<FlockDraw.Perch> perches) {
        FlockDraw.Perch left = perches.get(0);
        FlockDraw.Perch right = perches.get(1);
        Vec2 middle = new Vec2((left.x() + right.x()) / 2.0, (left.floor() + right.floor()) / 2.0);
        float rise = ((left.floor() - left.y()) + (right.floor() - right.y())) / 2f;
        return new Nest(middle, Math.abs(right.x() - left.x()) / 2f, rise);
    }

    /** Every wake added, as one draw, the weakest ice first so that a stronger lies over it, as it would take it over. */
    void finish() {
        if (this.wakes.isEmpty()) {
            return;
        }
        List<HeldWake> weakestFirst = new ArrayList<>();
        for (HeldWake wake : this.wakes) {
            int at = weakestFirst.size();
            for (int i = 0; i < weakestFirst.size(); i++) {
                IceKind other = weakestFirst.get(i).mark().ice();
                if (other != wake.mark().ice() && other.strongerOf(wake.mark().ice()) == other) {
                    at = i;
                    break;
                }
            }
            weakestFirst.add(at, wake);
        }
        List<IceWakeDraw.Wake> wakes = new ArrayList<>(weakestFirst.size());
        for (HeldWake wake : weakestFirst) {
            wakes.add(this.wakeOf(wake));
        }
        this.frame.add(new IceWakeDraw(wakes, this.scale));
    }

    private IceWakeDraw.Wake wakeOf(HeldWake held) {
        Vec2 at = held.mark().at();
        // By the cell it stands in: a frozen enemy stands still, so its rime keeps its lie, and neighbours differ.
        int variant = Math.floorDiv((int) at.x(), this.scale) * 7 + Math.floorDiv((int) at.y(), this.scale) * 3;
        return new IceWakeDraw.Wake((float) at.x(), (float) at.y(), held.radius(),
                SharedEffectFrameBuilder.iceLookOf(held.mark().ice()), variant);
    }

    /**
     * Its eagles where they fly or carry, leaving from and coming home to their perches in {@code nest},
     * and its fronts of ice as far as they have gone; how many of its eagles are out.
     */
    private int spells(Tower tower, AerieTower aerie, Nest nest) {
        Vec2 home = nest.middle();
        SpellMarks marks = aerie.spellMarks();
        Vec2 middle = new Vec2(tower.getX(), tower.getY());
        for (EaglesMark eagles : marks.eagles()) {
            boolean carrying = eagles.leftAt() == eagles.arrivesAt() && eagles.from().equals(eagles.to());
            boolean leaving = eagles.from().equals(middle);
            boolean returning = eagles.to().equals(middle);
            Vec2 from = leaving ? home : eagles.from();
            Vec2 to = returning ? home : eagles.to();
            int length = eagles.arrivesAt() - eagles.leftAt();
            float progress = length <= 0 ? 1f
                    : Math.clamp((this.gameTime - eagles.leftAt() + (float) this.interpolationAlpha) / length, 0f, 1f);
            float x = (float) (from.x() + (to.x() - from.x()) * progress);
            float y = (float) (from.y() + (to.y() - from.y()) * progress);
            // Carrying, they hang over their enemy facing up the board; going home, they turn from that toward it.
            double heading = Math.atan2(to.y() - from.y(), to.x() - from.x());
            if (carrying) {
                heading = UP;
            } else if (returning) {
                double turn = Math.atan2(Math.sin(heading - UP), Math.cos(heading - UP));
                heading = UP + turn * Math.min(1f, progress / TURN_HOME);
            }
            float grown = leaving ? progress : returning ? 1f - progress : 1f;
            this.frame.add(new EagleFlightDraw(x, y, (float) heading, grown, carrying, nest.apart(), nest.rise(), this.scale,
                    (float) this.animationSeconds));
        }
        for (RingMark ring : marks.rings()) {
            float radius = (this.gameTime - ring.castAt() + (float) this.interpolationAlpha) * ring.pixelsPerTick();
            float tail = Math.clamp((ring.reach() - radius) / (TAIL_GATHERS_CELLS * this.scale), 0f, 1f);
            for (IceFrontDraw.Layer layer : IceFrontDraw.Layer.values()) {
                this.frame.add(new IceFrontDraw(layer, (float) ring.center().x(), (float) ring.center().y(),
                        Math.max(0f, radius), this.scale, tail));
            }
        }
        return marks.eagles().size() * EAGLES_SENT;
    }

    /**
     * The birds of an Aerie: they come in once, as it is placed; between waves they circle its top, in a fight they sit
     * on its footing, and they take wing while it stirs. The {@code out} its spell sent are not among them.
     */
    private void flock(Tower tower, AerieTower aerie, int tier, Vec2 top, List<FlockDraw.Perch> perches, int out,
            float lifeSeconds) {
        FlockPresence presence = FlockPresence.of(tower.ticksSincePlaced(this.gameTime, FlockPresence.ARRIVE_TICKS),
                this.interpolationAlpha);
        float perched = (1f - this.calm.calmOf(tower)) * (1f - this.roused(aerie));
        FlockLook look = switch (aerie.look()) {
            case PLAIN -> FlockLook.TERNS;
            case RUBY -> FlockLook.EMBERS;
            case SHADE, BLOODSTONE -> FlockLook.CROWS;
            case MOONSTONE -> FlockLook.EAGLES;
        };
        int count = Math.max(0, birdCount(look, tier) - out);
        if (count == 0) {
            return;
        }
        this.frame.add(new FlockDraw(look, count, (float) top.x(), (float) top.y(), this.scale,
                lifeSeconds, TowerSpriteFrameBuilder.seedOf(tower), (float) presence.arrived(),
                this.frame.windOver(tower), perched, perches));
    }

    /**
     * How far {@code aerie}'s birds are up for its stir, 0..1: they rise as it begins, stay up while it goes on and a
     * while after, then come down.
     */
    private float roused(AerieTower aerie) {
        OptionalInt last = aerie.ticksSinceStirred(this.gameTime, STIR_HOLD_TICKS + STIR_LAND_TICKS);
        if (last.isEmpty()) {
            return 0f;
        }
        OptionalInt began = aerie.ticksSinceStirBegan(this.gameTime, STIR_RISE_TICKS);
        float rise = began.isEmpty() ? 1f : this.frame.progressOf(began.getAsInt(), STIR_RISE_TICKS);
        float down = this.frame.progressOf(last.getAsInt() - STIR_HOLD_TICKS, STIR_LAND_TICKS);
        return Math.clamp(rise, 0f, 1f) * (1f - Math.clamp(down, 0f, 1f));
    }

    /**
     * How many birds of {@code look} circle a tower of {@code tier}: few, since each is large, one more as it grows;
     * eagles one, two on a tower of the last tier.
     */
    static int birdCount(FlockLook look, int tier) {
        return switch (look) {
            case EAGLES -> tier >= WorkPose.TIERS - 1 ? 2 : 1;
            case CROWS -> 2 + (tier >= 2 ? 1 : 0) + (tier >= 3 ? 1 : 0);
            case TERNS, EMBERS -> 1 + (tier >= 2 ? 1 : 0) + (tier >= 3 ? 1 : 0);
        };
    }

    /** Whether any Aerie's Alarm sounds in this frame, known once every tower is added. */
    boolean alarmSounds() {
        return this.alarmSounds;
    }

    /** Where each Aerie's missiles leave its spire, in board pixels, keyed by the Aerie's centre. */
    Map<Vec2, Vec2> launches() {
        return Map.copyOf(this.launches);
    }
}
