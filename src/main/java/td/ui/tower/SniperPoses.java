package td.ui.tower;

import td.tower.TowerTerm;
import td.tower.sniper.SniperTower;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/** What a Sniper's rifle shows of it: its pose and the anchors its bullets leave from. */
final class SniperPoses {

    private static final int SNIPER_CUES = 10;

    private SniperPoses() {
    }

    /**
     * The pose a Sniper's rifle is in: where it draws its barrel is where its bullets leave from. Its stacks stop at
     * the count past which the lens shows nothing more; its beat is the rounds its magazine has fired toward the
     * Fourth Shot; its tally the enemies it has executed, up to the notches its hood holds.
     */
    static TowerPose poseOf(SniperTower tower) {
        OptionalInt executions = tower.tells().executions();
        boolean magazine = tower.tells().ownsFourthShot();
        List<TowerCue> held = new ArrayList<>(SNIPER_CUES);
        TowerPoses.hold(held, TowerCue.KEEN_FOCUS, tower.keenAtFullFocus());
        TowerPoses.hold(held, TowerCue.LONG_BARREL, tower.reachesPastItsBase());
        TowerPoses.hold(held, TowerCue.FOURTH_SHOT, tower.tells().nextShotIs(TowerTerm.FOURTH_SHOT));
        TowerPoses.hold(held, TowerCue.SILVER_ROUND, tower.tells().nextShotIs(TowerTerm.SILVER_ROUND));
        TowerPoses.hold(held, TowerCue.HOLLOW_POINT, tower.tells().nextShotIs(TowerTerm.HOLLOW_POINT));
        TowerPoses.hold(held, TowerCue.FRENZY, tower.tells().frenzied());
        TowerPoses.hold(held, TowerCue.HEADHUNTER, tower.tells().huntsItsTarget());
        TowerPoses.hold(held, TowerCue.MAGAZINE, magazine);
        TowerPoses.hold(held, TowerCue.EXECUTIONER, executions.isPresent());
        TowerPoses.hold(held, TowerCue.EXECUTABLE, tower.tells().targetIsExecutable());
        TowerPose pose = TowerPose.holding(held).withStacks(Math.min(tower.steadyAimStacks(), SniperWorks.MOST_STACKS))
                .withBeat(magazine ? tower.tells().fourthShotCount() : 0)
                .withTally(Math.min(executions.orElse(0), SniperWorks.MOST_NOTCHES));
        return TowerPoses.afterShot(pose, tower.getCoolDownFraction());
    }

    /** The anchors of a Sniper's rifle, which move only with its tier and the length of its barrel. */
    static TowerAnchors anchorsOf(SniperTower tower, int tier) {
        return TowerAnchors.of(TowerLook.SNIPER, tier, TowerPoses.barrel(tower.reachesPastItsBase()));
    }
}
