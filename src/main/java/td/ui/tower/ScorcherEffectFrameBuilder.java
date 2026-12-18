package td.ui.tower;

import td.enemy.EnemyMob;
import td.path.Vec2;
import td.tower.Tower;
import td.tower.scorcher.Caught;
import td.tower.scorcher.ScorcherFuel;
import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.StreamLook;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.MomentLength;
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
 * it feeds, and the steam as it stops.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class ScorcherEffectFrameBuilder {

    /** A stream's tongues take new tips this often, which is all the flicker it needs. */
    private static final int STREAM_FLICKER_TICKS = 3;
    /** Fuel a second at which a stream is as hot as it is drawn: every damage node it can take. */
    private static final double FULL_FUEL = 105;
    /** Heat each cone past the hottest adds to an enemy caught in several. */
    private static final double CROSSFIRE_HEAT = 0.1;
    /** Steam is let off for this long once a reload starts. */
    private static final int STEAM_TICKS = MomentLength.LONG.ticks();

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

    /** How hot fuel of {@code fuelPerSecond} points looks: 0 the bare flame's, 1 as hot as the flame is drawn. */
    static float heatOf(float fuelPerSecond) {
        return (float) Math.max(0, (fuelPerSecond - ScorcherTower.FLAME_POINTS)
                / (FULL_FUEL - ScorcherTower.FLAME_POINTS));
    }

    /**
     * While it streams, its cone from the nozzle to its reach, stretched while it holds its prey, which the frame's flame paints with every other, and each
     * enemy it fed.
     */
    void add(Tower tower, ScorcherTower scorcher) {
        if (!scorcher.isStreaming()) {
            this.steam(tower, scorcher);
            return;
        }
        StreamLook look = scorcher.streamLook();
        int flicker = this.gameTime / STREAM_FLICKER_TICKS;
        double heading = scorcher.getTurretAim().radiansAt(this.interpolationAlpha);
        int tier = tower.upgradeTree().highestOpenTier(tower, this.world);
        Vec2 muzzle = ScorcherPoses.anchorsOf(scorcher, look, tier, heading)
                .muzzleAt(tower.getX(), tower.getY(), this.scale, heading);
        // The cone's apex is the tower's centre, where it pours from; it shows from the nozzle out.
        float inner = (float) Math.max(0, ((float) muzzle.x() - tower.getX()) * Math.cos(heading)
                + ((float) muzzle.y() - tower.getY()) * Math.sin(heading));
        float half = (float) scorcher.halfWidthRadians();
        this.streams.add(new FlameDraw.Stream(tower.getX(), tower.getY(), (float) heading, inner, scorcher.streamReach(),
                half, heatOf(scorcher.fuelPerSecond()), look.middle().halfWidthIn(half), look.core().halfWidthIn(half),
                heatOf(scorcher.fuelPerSecond() * look.coreFactor()), fireOf(look.fuel()), flicker));
        boolean soulfire = look.fuel() == ScorcherFuel.DAEMONS_BLOOD;
        for (Caught fed : scorcher.caught()) {
            this.burning.merge(fed.enemy(), new Burning(new Cone(fed.fuelPerSecond(), muzzle, soulfire),
                    fed.inCore(), 1), Burning::with);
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
     * Sets every enemy a stream fed this frame burning, as hot as its cones burn it, from its hottest cone's nozzle.
     * Called once every Scorcher is added.
     */
    void feed() {
        for (Map.Entry<EnemyMob, Burning> fed : this.burning.entrySet()) {
            Cone hottest = fed.getValue().hottest();
            this.heat.add(fed.getKey(), fed.getValue().share(), (float) hottest.nozzle().x(), (float) hottest.nozzle().y(),
                    hottest.soulfire(), true);
        }
    }

    /** One cone's fuel into an enemy, a second, and the nozzle and fire it came from. */
    private record Cone(float fuelPerSecond, Vec2 nozzle, boolean soulfire) {
    }

    /**
     * Every cone that fed one enemy this tick: the hottest, whether any held it in its Core, and how many. The hottest
     * sets the heat, so crossfire warms a rim without stealing the white and ice-blue that only upgrades reach.
     */
    private record Burning(Cone hottest, boolean inCore, int cones) {

        Burning with(Burning other) {
            Cone hotter = other.hottest().fuelPerSecond() > this.hottest().fuelPerSecond() ? other.hottest()
                    : this.hottest();
            return new Burning(hotter, this.inCore() || other.inCore(), this.cones() + other.cones());
        }

        float heat() {
            return heatOf(this.hottest().fuelPerSecond()) + (float) (CROSSFIRE_HEAT * (this.cones() - 1))
                    + (this.inCore() ? (float) FlameDraw.CORE_HEAT : 0f);
        }

        /** How far its heat is toward the hottest a body burns: a full stream in the Core. */
        float share() {
            return (float) Math.clamp(this.heat() / (1 + FlameDraw.CORE_HEAT), 0, 1);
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
