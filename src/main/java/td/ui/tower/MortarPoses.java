package td.ui.tower;

import td.tower.mortar.MortarTower;
import td.tower.mortar.ShellKind;
import td.ui.being.BeingPoint;
import td.ui.paint.MomentLength;
import td.ui.render.LoadedShell;
import td.ui.render.TowerCue;
import td.ui.render.TowerPose;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/** What a Mortar's barrel shows of it: its pose, the mouths its shells leave from, when its shell dropped in. */
final class MortarPoses {

    /** The smoke off a Mortar's mouth after a shot lasts this many ticks; the flash shows on the first of them. */
    static final int MUZZLE_SMOKE_TICKS = MomentLength.SHORT.ticks();
    private static final int MORTAR_CUES = 5;

    private MortarPoses() {
    }

    /**
     * The pose a Mortar is in: its squat from the shell that left last as its recoil (below 0 as it stands past its
     * height), how far it has reloaded, the shells this reload loads, its magazine's front ones, and in its store every
     * kind it can load; how it loads a volley, whether a Nuke is in it, whether it reaches past its base and loads quickly. While a volley
     * leaves it stands loaded with what is still to go.
     */
    static TowerPose poseOf(MortarTower tower, int gameTime, double interpolationAlpha) {
        float coolDown = tower.getCoolDownFraction();
        OptionalInt shot = tower.ticksSinceFired(gameTime, MortarPump.SQUAT_TICKS - 1);
        float squat = shot.isPresent() ? MortarPump.squatAfter(shot.getAsInt() + interpolationAlpha) : 0f;
        List<ShellKind> leaving = tower.stillInTheBarrels();
        boolean volleying = !leaving.isEmpty();
        List<TowerCue> held = new ArrayList<>(MORTAR_CUES);
        TowerPoses.hold(held, TowerCue.BOUND_BARRELS, tower.loadingCount() > 1 && !tower.laysAlongPath());
        TowerPoses.hold(held, TowerCue.BARREL_ROW, tower.laysAlongPath());
        TowerPoses.hold(held, TowerCue.LONG_BARREL, tower.reachesPastItsBase());
        TowerPoses.hold(held, TowerCue.NUKE_LOADED, volleying ? leaving.contains(ShellKind.NUKE) : tower.nukeLoaded());
        TowerPoses.hold(held, TowerCue.QUICK_LOAD, tower.quickLoads());
        return TowerPose.holding(held).withLoad(shellsOf(volleying ? leaving : tower.magazine().front(tower.loadingCount())))
                .withStock(shellsOf(tower.loadableKinds())).refilling(volleying || coolDown <= 0f ? 1f : 1f - coolDown)
                .withRecoil(squat);
    }

    /** A Mortar's pose on the tick itself, between none. */
    static TowerPose poseOf(MortarTower tower, int gameTime) {
        return poseOf(tower, gameTime, 0.0);
    }

    /**
     * The mouth of {@code mortar}'s {@code barrel}, counted in the order they fire, pointing {@code heading}: in cells round
     * its centre, and up.
     */
    static BeingPoint mouthOf(MortarTower mortar, int tier, int barrel, double heading) {
        MortarBattery battery = mortar.loadingCount() == 1 ? MortarBattery.SINGLE
                : mortar.laysAlongPath() ? MortarBattery.ROW : MortarBattery.BOUND;
        BeingPoint mouth = battery.firing(MortarStrider.of(tier, mortar.reachesPastItsBase()), barrel).mouth();
        double cos = Math.cos(heading);
        double sin = Math.sin(heading);
        return new BeingPoint(mouth.x() * cos - mouth.y() * sin, mouth.x() * sin + mouth.y() * cos, mouth.z());
    }

    /**
     * The ticks since the shell (a volley's last) dropped into a Mortar's barrel: negative before it, and endless
     * while it stands ready.
     */
    static double ticksSinceLoaded(MortarTower tower) {
        float coolDown = tower.getCoolDownFraction();
        if (coolDown <= 0f) {
            return Double.POSITIVE_INFINITY;
        }
        return (1f - MortarPump.LOADED_AT - coolDown) * tower.reloadTicks();
    }

    private static List<LoadedShell> shellsOf(List<ShellKind> kinds) {
        LoadedShell[] shells = new LoadedShell[kinds.size()];
        for (int i = 0; i < shells.length; i++) {
            shells[i] = ProjectileFrameBuilder.loadedShellOf(kinds.get(i).look());
        }
        return List.of(shells);
    }
}
