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
import td.ui.render.AlarmBellDraw;
import td.ui.render.EffectLook;
import td.ui.render.FlockDraw;
import td.ui.render.FlockLook;
import td.ui.render.IceWakeDraw;
import td.ui.render.RingDraw;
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
     * The Alarm's bell: its height, and its centre from the tower's, in cells; at the tower's right shoulder, clear of
     * the upgrade arrow over it.
     */
    private static final float BELL_CELLS = 0.52f;
    private static final float BELL_X_CELLS = 0.44f;
    private static final float BELL_Y_CELLS = -0.3f;
    /** How many eagles a Moonstone Aerie sends, and how strongly its ring of ice shows. */
    private static final int EAGLES_SENT = 2;
    private static final float RING_ALPHA = 0.85f;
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
     * birds over it, and its bell while its Alarm sounds; the missile in flight is a projectile.
     */
    void add(Tower tower, AerieTower aerie) {
        TowerLook look = TowerBodyLooks.kindLookOf(aerie);
        if (aerie.alarmSounds()) {
            this.alarmSounds = true;
            this.frame.add(new AlarmBellDraw(look, (float) tower.getX() + BELL_X_CELLS * this.scale,
                    (float) tower.getY() + BELL_Y_CELLS * this.scale, BELL_CELLS * this.scale));
        }
        for (IceWakeMark wake : aerie.iceWakes()) {
            this.wakes.add(new HeldWake(wake, aerie.iceWakeRadius()));
        }
        for (ShatterMark mark : aerie.shatterMarks()) {
            this.frame.shatter(mark);
        }
        this.spells(tower, aerie);
        int tier = tower.upgradeTree().highestOpenTier(tower, this.world);
        Vec2 top = TowerAnchors.of(look, tier, TowerPose.idle()).topAt(tower.getX(), tower.getY(), this.scale);
        this.launches.put(new Vec2(tower.getX(), tower.getY()), top);
        this.flock(tower, aerie, tier, top, TowerSpriteFrameBuilder.lifeSeconds(tower, this.animationSeconds));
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

    /** Its eagles where they fly or carry, and its rings of ice as far as they have grown. */
    private void spells(Tower tower, AerieTower aerie) {
        SpellMarks marks = aerie.spellMarks();
        for (EaglesMark eagles : marks.eagles()) {
            int length = eagles.arrivesAt() - eagles.leftAt();
            float progress = length <= 0 ? 1f
                    : Math.clamp((this.gameTime - eagles.leftAt() + (float) this.interpolationAlpha) / length, 0f, 1f);
            float x = (float) (eagles.from().x() + (eagles.to().x() - eagles.from().x()) * progress);
            float y = (float) (eagles.from().y() + (eagles.to().y() - eagles.from().y()) * progress);
            this.frame.add(FlockDraw.flying(FlockLook.MOON_EAGLES, EAGLES_SENT, x, y, this.scale,
                    (float) this.animationSeconds, TowerSpriteFrameBuilder.seedOf(tower), this.frame.windOver(tower)));
        }
        for (RingMark ring : marks.rings()) {
            float radius = (this.gameTime - ring.castAt() + (float) this.interpolationAlpha) * ring.pixelsPerTick();
            this.frame.add(new RingDraw(EffectLook.RUBY, (float) ring.center().x(), (float) ring.center().y(),
                    Math.max(0f, radius), RING_ALPHA));
        }
    }

    /**
     * The birds of an Aerie: they come in once, as it is placed; between waves they circle its top, in a fight they sit
     * on its footing, and they take wing while it stirs.
     */
    private void flock(Tower tower, AerieTower aerie, int tier, Vec2 top, float lifeSeconds) {
        FlockPresence presence = FlockPresence.of(tower.ticksSincePlaced(this.gameTime, FlockPresence.ARRIVE_TICKS),
                this.interpolationAlpha);
        float perched = (1f - this.calm.calmOf(tower)) * (1f - this.roused(aerie));
        FlockLook look = switch (aerie.look()) {
            case PLAIN -> FlockLook.TERNS;
            case RUBY -> FlockLook.EMBERS;
            case SHADE, BLOODSTONE -> FlockLook.CROWS;
            case MOONSTONE -> FlockLook.EAGLES;
        };
        List<FlockDraw.Perch> perches = TowerAnchors.perchesAt(TowerBodyLooks.kindLookOf(aerie), tier,
                (float) tower.getX(), (float) tower.getY(), this.scale);
        this.frame.add(new FlockDraw(look, birdCount(look, tier), (float) top.x(), (float) top.y(), this.scale,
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
            case EAGLES, MOON_EAGLES -> tier >= WorkPose.TIERS - 1 ? 2 : 1;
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
