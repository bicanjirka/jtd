package td.ui.tower;

import td.effect.IceKind;
import td.path.Vec2;
import td.tower.ShatterMark;
import td.tower.Tower;
import td.tower.aerie.AerieTower;
import td.tower.aerie.EaglesMark;
import td.tower.aerie.MissileKind;
import td.tower.aerie.RingMark;
import td.tower.aerie.SpellMarks;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.AlarmBellDraw;
import td.ui.render.EffectLook;
import td.ui.render.FlockDraw;
import td.ui.render.FlockLook;
import td.ui.render.IceWakeDraw;
import td.ui.render.LoadedMissile;
import td.ui.render.NestDraw;
import td.ui.render.NestEgg;
import td.ui.render.RingDraw;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TracerDraw;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Builds what an Aerie shows round itself: the frost an Ice Wake holds, the shards of a shatter, the nest of eggs at
 * its foot, the birds over it, and its spell's eagles and rings of ice.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class AerieEffectFrameBuilder {

    /** An egg splits as its missile leaves over this long. */
    private static final int SENDING_TICKS = MomentLength.FLICKER.ticks();
    /** A place that holds a missile of each kind, and an empty one: the same every frame. */
    private static final NestEgg[] HELD = held();
    private static final NestEgg EMPTY = new NestEgg(LoadedMissile.FROST, NestEgg.State.EMPTY, 1f);
    private static final int SHATTER_TICKS = MomentLength.BEAT.ticks();
    /** A Shatter throws this many shards, each this long and this thick, in cells. */
    private static final int SHATTER_SHARDS = 10;
    private static final float SHATTER_SHARD_CELLS = 0.18f;
    private static final float SHATTER_STROKE_CELLS = 0.06f;
    /**
     * The Alarm's bell: its height, and its centre from the tower's, in cells; at the tower's right shoulder, clear of
     * the upgrade arrow over it and the nest at its foot.
     */
    private static final float BELL_CELLS = 0.52f;
    private static final float BELL_X_CELLS = 0.44f;
    private static final float BELL_Y_CELLS = -0.3f;
    /** How many eagles a Moonstone Aerie sends, and how strongly its ring of ice shows. */
    private static final int EAGLES_SENT = 2;
    private static final float RING_ALPHA = 0.85f;

    private final SharedEffectFrameBuilder frame;
    private final GameWorld world;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    private final double animationSeconds;
    /** Where each Aerie's missiles leave its nest and come home to it, in board pixels, by the Aerie's centre. */
    private final Map<Vec2, Vec2> nestLaunches = new LinkedHashMap<>();
    /** Whether any Aerie's Alarm sounds in this frame. */
    private boolean alarmSounds;

    AerieEffectFrameBuilder(SharedEffectFrameBuilder frame, GameWorld world) {
        this.frame = frame;
        this.world = world;
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
        this.animationSeconds = frame.animationSeconds();
    }

    /**
     * The frost round every enemy an Ice Wake holds, the shards of ice that just burst, the nest at its foot, the
     * birds over it, and its bell while its Alarm sounds; the missile in flight is a projectile. A frozen nest loads
     * nothing, so it carries no bell, whatever its Alarm said on its last turn.
     */
    void add(Tower tower, AerieTower aerie) {
        TowerLook look = TowerBodyLooks.kindLookOf(aerie);
        if (aerie.alarmSounds() && !tower.isFrozen()) {
            this.alarmSounds = true;
            this.frame.add(new AlarmBellDraw(look, (float) tower.getX() + BELL_X_CELLS * this.scale,
                    (float) tower.getY() + BELL_Y_CELLS * this.scale, BELL_CELLS * this.scale));
        }
        for (Vec2 held : aerie.iceWakes()) {
            this.frame.add(new IceWakeDraw((float) held.x(), (float) held.y(), aerie.iceWakeRadius(), this.scale));
        }
        for (ShatterMark mark : aerie.shatterMarks()) {
            float progress = (this.gameTime - mark.startedAtTick() + (float) this.interpolationAlpha)
                    / SHATTER_TICKS;
            if (progress >= 0f && progress < 1f) {
                this.shatter(mark, progress);
            }
        }
        this.spells(tower, aerie);
        int tier = tower.upgradeTree().highestOpenTier(tower, this.world);
        this.nest(tower, aerie, look, tier);
        Vec2 top = TowerAnchors.of(look, tier, TowerPose.idle()).nestAt(tower.getX(), tower.getY(), this.scale);
        this.flock(tower, aerie, tier, top, TowerSpriteFrameBuilder.lifeSeconds(tower, this.animationSeconds));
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
            this.frame.add(new FlockDraw(FlockLook.MOON_EAGLES, EAGLES_SENT, x, y, this.scale,
                    (float) this.animationSeconds, TowerSpriteFrameBuilder.seedOf(tower), 1f, this.frame.windOver(tower)));
        }
        for (RingMark ring : marks.rings()) {
            float radius = (this.gameTime - ring.castAt() + (float) this.interpolationAlpha) * ring.pixelsPerTick();
            this.frame.add(new RingDraw(EffectLook.RUBY, (float) ring.center().x(), (float) ring.center().y(),
                    Math.max(0f, radius), RING_ALPHA));
        }
    }

    /**
     * The nest at an Aerie's foot, a place for every missile its own nest holds when full, and where its missiles leave
     * it: the egg sending one, or the egg whose missile leaves next.
     */
    private void nest(Tower tower, AerieTower aerie, TowerLook look, int tier) {
        int places = Math.clamp(aerie.nestPlaces(), 1, NestClutch.MOST_PLACES);
        OptionalInt sent = aerie.ticksSinceLaunch(this.gameTime, SENDING_TICKS);
        Optional<MissileKind> kind = aerie.lastLaunched();
        Optional<NestEgg> sending = sent.isPresent() && kind.isPresent()
                ? Optional.of(new NestEgg(ProjectileFrameBuilder.loadedMissileOf(kind.get().look()),
                        NestEgg.State.SENDING, Math.min(1f, this.frame.progressOf(sent.getAsInt(), SENDING_TICKS))))
                : Optional.empty();
        NestEgg[] eggs = placesOf(places, aerie.nestMissiles(), sending);
        float x = tower.getX();
        float y = tower.getY();
        this.frame.add(new NestDraw(look, tier, x, y, List.of(eggs), aerie.releaseReady()));
        NestClutch clutch = NestClutch.of(look, tier, places);
        NestClutch.Egg leaving = clutch.eggs().get(leavingRank(eggs));
        this.nestLaunches.put(new Vec2(x, y), new Vec2(x + leaving.x() * this.scale,
                y + (leaving.y() - TowerAnchors.LIFT * (clutch.z() + NestClutch.CLIMB)) * this.scale));
    }

    /**
     * Each of the nest's {@code places}, the clutch's front first: the missiles it holds at the back, the next to leave
     * foremost, so the eggs behind stay where they lie as it leaves; the places spent in front of them, where the eye
     * finds them first, the one just {@code sending} its missile nearest the eggs.
     */
    static NestEgg[] placesOf(int places, List<MissileKind> held, Optional<NestEgg> sending) {
        int holding = Math.min(held.size(), places);
        int empty = places - holding;
        NestEgg[] eggs = new NestEgg[places];
        for (int rank = 0; rank < places; rank++) {
            eggs[rank] = rank < empty ? EMPTY
                    : HELD[ProjectileFrameBuilder.loadedMissileOf(held.get(rank - empty).look()).ordinal()];
        }
        if (empty > 0 && sending.isPresent()) {
            eggs[empty - 1] = sending.get();
        }
        return eggs;
    }

    /** The place the nest's missiles leave from: the egg sending one, else the one whose missile leaves next. */
    private static int leavingRank(NestEgg[] eggs) {
        for (int rank = 0; rank < eggs.length; rank++) {
            if (eggs[rank].state() != NestEgg.State.EMPTY) {
                return rank;
            }
        }
        return eggs.length - 1;
    }

    private static NestEgg[] held() {
        NestEgg[] held = new NestEgg[LoadedMissile.values().length];
        for (LoadedMissile kind : LoadedMissile.values()) {
            held[kind.ordinal()] = new NestEgg(kind, NestEgg.State.HELD, 1f);
        }
        return held;
    }

    /** The birds over an Aerie: they come in once, as it is placed, and circle on whatever it does. */
    private void flock(Tower tower, AerieTower aerie, int tier, Vec2 top, float lifeSeconds) {
        FlockPresence presence = FlockPresence.of(tower.ticksSincePlaced(this.gameTime, FlockPresence.ARRIVE_TICKS),
                this.interpolationAlpha);
        FlockLook look = switch (aerie.look()) {
            case PLAIN -> FlockLook.TERNS;
            case RUBY -> FlockLook.EMBERS;
            case SHADE, BLOODSTONE -> FlockLook.CROWS;
            case MOONSTONE -> FlockLook.EAGLES;
        };
        this.frame.add(new FlockDraw(look, birdCount(look, tier), (float) top.x(), (float) top.y(), this.scale,
                lifeSeconds, TowerSpriteFrameBuilder.seedOf(tower), (float) presence.arrived(),
                this.frame.windOver(tower)));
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

    /** Shards of the ice thrown out over every enemy the burst reaches, in the colour of the missile that froze it. */
    private void shatter(ShatterMark mark, float progress) {
        float x = (float) mark.at().x();
        float y = (float) mark.at().y();
        EffectLook ice = iceLookOf(mark.ice());
        float head = mark.radius() * (float) Easing.out(progress);
        float tail = Math.max(0f, head - this.scale * SHATTER_SHARD_CELLS);
        for (int i = 0; i < SHATTER_SHARDS; i++) {
            double angle = i * 2 * Math.PI / SHATTER_SHARDS + mark.startedAtTick();
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            this.frame.add(new TracerDraw(ice, EffectLook.FROST, x + cos * tail, y + sin * tail,
                    x + cos * head, y + sin * head, this.scale * SHATTER_STROKE_CELLS, 1f - progress));
        }
    }

    /** The tone of {@code ice}'s shards: the tone of the missile whose freeze is of that ice. */
    private static EffectLook iceLookOf(IceKind ice) {
        return switch (ice) {
            case FROST -> LoadedMissile.FROST.look();
            case RUBY -> LoadedMissile.RUBY.look();
            case SHADE -> LoadedMissile.SHADE.look();
        };
    }

    /** Whether any Aerie's Alarm sounds in this frame, known once every tower is added. */
    boolean alarmSounds() {
        return this.alarmSounds;
    }

    /** Where each Aerie's missiles leave its nest, in board pixels, keyed by the Aerie's centre. */
    Map<Vec2, Vec2> nestLaunches() {
        return Map.copyOf(this.nestLaunches);
    }
}
