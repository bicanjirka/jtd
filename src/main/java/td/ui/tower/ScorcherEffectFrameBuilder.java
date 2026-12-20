package td.ui.tower;

import td.enemy.EnemyMob;
import td.path.Vec2;
import td.tower.ShatterMark;
import td.tower.Tower;
import td.tower.scorcher.Caught;
import td.tower.scorcher.LooseMark;
import td.tower.scorcher.ScorcherFuel;
import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.StreamLook;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.CaptiveDraw;
import td.ui.render.EffectLook;
import td.ui.render.FlameDraw;
import td.ui.render.SteamDraw;
import td.ui.render.TracerDraw;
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
    private static final int SHATTER_TICKS = MomentLength.BEAT.ticks();
    /** A Shatter throws this many shards, each this long and this thick, in cells. */
    private static final int SHATTER_SHARDS = 10;
    private static final float SHATTER_SHARD_CELLS = 0.18f;
    private static final float SHATTER_STROKE_CELLS = 0.06f;
    /** A hovering captive fades in over this share of its stay, and out over this share at its end. */
    private static final float LOOSE_FADE_IN = 0.1f;
    private static final float LOOSE_FADE_OUT = 0.15f;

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

    /** Every captive it broke loose, where it is between the last two ticks, fading in and out as it hovers. */
    private void loose(ScorcherTower scorcher) {
        List<LooseMark> marks = scorcher.looseCaptives();
        for (int i = 0; i < marks.size(); i++) {
            LooseMark mark = marks.get(i);
            float x = (float) (mark.from().x() + (mark.at().x() - mark.from().x()) * this.interpolationAlpha);
            float y = (float) (mark.from().y() + (mark.at().y() - mark.from().y()) * this.interpolationAlpha);
            float alpha = 1f;
            if (mark.staysTicks() > 0) {
                float progress = (this.gameTime - mark.startedAtTick() + (float) this.interpolationAlpha)
                        / mark.staysTicks();
                alpha = Math.clamp(Math.min(progress / LOOSE_FADE_IN, (1f - progress) / LOOSE_FADE_OUT), 0f, 1f);
            }
            this.frame.add(new CaptiveDraw(creatureOf(mark), !mark.breakout().hovers(), x, y, (float) mark.heading(),
                    mark.reach(), this.scale, alpha));
        }
    }

    private static CaptiveDraw.Creature creatureOf(LooseMark mark) {
        return switch (mark.breakout()) {
            case HEAD -> CaptiveDraw.Creature.DAEMON_HEAD;
            case DRAGON -> CaptiveDraw.Creature.DRAGON;
            case YETI -> CaptiveDraw.Creature.YETI;
        };
    }

    /** Shards of the ice its frost made, thrown out over every enemy the burst reaches. */
    private void shatters(ScorcherTower scorcher) {
        List<ShatterMark> marks = scorcher.shatterMarks();
        for (int i = 0; i < marks.size(); i++) {
            ShatterMark mark = marks.get(i);
            float progress = (this.gameTime - mark.startedAtTick() + (float) this.interpolationAlpha) / SHATTER_TICKS;
            if (progress < 0f || progress >= 1f) {
                continue;
            }
            float x = (float) mark.at().x();
            float y = (float) mark.at().y();
            float head = mark.radius() * (float) Easing.out(progress);
            float tail = Math.max(0f, head - this.scale * SHATTER_SHARD_CELLS);
            for (int shard = 0; shard < SHATTER_SHARDS; shard++) {
                double angle = shard * 2 * Math.PI / SHATTER_SHARDS + mark.startedAtTick();
                float cos = (float) Math.cos(angle);
                float sin = (float) Math.sin(angle);
                this.frame.add(new TracerDraw(EffectLook.FROST, EffectLook.FROST, x + cos * tail, y + sin * tail,
                        x + cos * head, y + sin * head, this.scale * SHATTER_STROKE_CELLS, 1f - progress));
            }
        }
    }

    /** The fire a stream of {@code fuel} is drawn in. */
    private static FlameDraw.Fire fireOf(ScorcherFuel fuel) {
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
