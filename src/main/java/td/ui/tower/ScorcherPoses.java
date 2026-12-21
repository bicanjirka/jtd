package td.ui.tower;

import td.tower.scorcher.ScorcherFuel;
import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.SpentCaptive;
import td.tower.scorcher.StreamLook;
import td.tower.scorcher.TankLevel;
import td.ui.render.TowerCue;
import td.ui.render.TowerPose;

import java.util.ArrayList;
import java.util.List;

/** What a Scorcher's nozzle shows of it: its pose and the anchors its stream leaves from. */
final class ScorcherPoses {

    /** How far a nozzle aimed up the screen is turned aside and shortened, in this many steps. */
    static final int NORTH_STEPS = 4;
    /** A nozzle aimed near straight up the screen is drawn turned up to this far aside, in radians. */
    private static final double NORTH_ASIDE = 0.65;
    /** Nearer straight up than this, as a cosine, the turn aside eases over to the other side. */
    private static final double NORTH_CROSSING = 0.5;
    private static final int SCORCHER_CUES = 7;
    /** Past this share of its Strain a captive's eyes light: it breaks loose the moment the rest is in. */
    private static final float STIRS = 0.75f;

    private ScorcherPoses() {
    }

    /**
     * The pose a Scorcher's nozzle is in, its stream looking as {@code look} and aimed at {@code heading}: the refill
     * it cools over, with no throw and no flash; its beat how far a nozzle aimed up the screen is turned aside; its
     * nozzle, fire and captive, whether that captive is about to break loose and whether it is away from its chains,
     * loose or not yet back on them at {@code gameTime}.
     */
    static TowerPose poseOf(ScorcherTower tower, StreamLook look, double heading, int gameTime) {
        List<TowerCue> held = new ArrayList<>(SCORCHER_CUES);
        TowerPoses.hold(held, TowerCue.STREAMING, tower.isStreaming());
        TowerPoses.hold(held, TowerCue.CHARGED, tower.strainShare() >= STIRS);
        TowerPoses.hold(held, TowerCue.DRAGONS_BREATH, look.fuel() == ScorcherFuel.DRAGONS_BREATH);
        TowerPoses.hold(held, TowerCue.YETIS_BREATH, look.fuel() == ScorcherFuel.YETIS_BREATH);
        TowerPoses.hold(held, TowerCue.CAPTIVE_LOOSE, !tower.lingering().looseCaptives().isEmpty() || homing(tower, gameTime));
        TowerPoses.hold(held, TowerCue.LONG_BARREL, tower.reachesPastItsBase());
        TowerPoses.hold(held, TowerCue.WIDE_NOZZLE, tower.wideNozzle());
        TowerPose pose = TowerPose.holding(held).withBeat(northStep(heading));
        TankLevel tank = tower.tank();
        return tower.isStreaming() || tank.isFull() ? pose : pose.refilling(tank.share());
    }

    /** Whether a captive whose time is over is still on its way back to its chains at {@code gameTime}. */
    private static boolean homing(ScorcherTower tower, int gameTime) {
        List<SpentCaptive> spent = tower.lingering().spentCaptives();
        for (int i = 0; i < spent.size(); i++) {
            if (gameTime - spent.get(i).endedAtTick() < ScorcherEffectFrameBuilder.awayFor(spent.get(i).last())) {
                return true;
            }
        }
        return false;
    }

    /** The anchors of a Scorcher's nozzle aimed at {@code heading}, which move with its tier and reach. */
    static TowerAnchors anchorsOf(ScorcherTower tower, StreamLook look, int tier, double heading) {
        TowerPose nozzle = TowerPose.idle().withBeat(northStep(heading))
                .with(TowerCue.LONG_BARREL, tower.reachesPastItsBase());
        return TowerAnchors.of(TowerBodyLooks.kindLookOf(look), tier, nozzle);
    }

    /** How far up the screen {@code heading} aims, 0 level or down to 1 straight up. */
    private static double northOf(double heading) {
        return Math.max(0, -Math.sin(heading));
    }

    /** The step of turning aside and shortening a nozzle aimed at {@code heading} is drawn in: 0 aimed level or down. */
    static int northStep(double heading) {
        return (int) Math.round(northOf(heading) * (NORTH_STEPS - 1));
    }

    /** Where a nozzle aimed at {@code heading} is drawn turned: aside from straight up the screen, toward its side, never jumping. */
    static double drawnHeading(double heading) {
        double north = northOf(heading);
        return heading + NORTH_ASIDE * north * north * Math.clamp(Math.cos(heading) / NORTH_CROSSING, -1.0, 1.0);
    }
}
