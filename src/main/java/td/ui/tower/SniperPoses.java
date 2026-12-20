package td.ui.tower;

import td.tower.ShotCount;
import td.tower.sniper.BarrelKind;
import td.tower.sniper.SniperTower;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/** What a Sniper's rifle shows of it: its pose and the anchors its bullets leave from. */
final class SniperPoses {

    private static final int SNIPER_CUES = 8;

    private SniperPoses() {
    }

    /**
     * The pose a Sniper's rifle is in: where it draws its barrel is where its bullets leave from. Its beat is the
     * rounds its magazine has fired toward the Fourth Shot; its tally the enemies it has executed, up to the notches its
     * stock holds, or the bands its Grudge fills on the barrel.
     */
    static TowerPose poseOf(SniperTower tower) {
        OptionalInt executions = tower.tells().executions();
        Optional<ShotCount> fourth = tower.tells().fourthShot();
        List<TowerCue> held = new ArrayList<>(SNIPER_CUES);
        TowerPoses.hold(held, TowerCue.LONG_BARREL, tower.reachesPastItsBase());
        TowerPoses.hold(held, TowerCue.HEAVY_BARREL, tower.tells().barrel() == BarrelKind.HEAVY);
        TowerPoses.hold(held, TowerCue.RIBBON, tower.tells().barrel() == BarrelKind.RIBBONED);
        TowerPoses.hold(held, TowerCue.FRENZY, tower.tells().frenzied());
        TowerPoses.hold(held, TowerCue.HEADHUNTER, tower.tells().huntsItsTarget());
        TowerPoses.hold(held, TowerCue.MAGAZINE, fourth.isPresent());
        TowerPoses.hold(held, TowerCue.EXECUTIONER, executions.isPresent());
        TowerPoses.hold(held, TowerCue.EXECUTABLE, tower.tells().targetIsExecutable());
        TowerPose pose = TowerPose.holding(held)
                .withBeat(fourth.map(ShotCount::begun).orElse(0))
                .withTally(executions.isPresent() ? Math.min(executions.getAsInt(), SniperWorks.MOST_NOTCHES)
                        : Math.round(tower.tells().grudgeShare() * SniperWorks.MOST_BANDS));
        return TowerPoses.afterShot(pose, tower.getCoolDownFraction());
    }

    /** The anchors of a Sniper's rifle, which move only with its tier and the length of its barrel. */
    static TowerAnchors anchorsOf(SniperTower tower, int tier) {
        return TowerAnchors.of(TowerLook.SNIPER, tier, TowerPoses.barrel(tower.reachesPastItsBase()));
    }
}
