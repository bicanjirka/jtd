package td.ui.tower;

import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.StreamLook;
import td.ui.render.TowerCue;
import td.ui.render.TowerPose;

import java.util.ArrayList;
import java.util.List;

/** What a Scorcher's nozzle shows of it: its pose and the anchors its stream leaves from. */
final class ScorcherPoses {

    private static final int SCORCHER_CUES = 6;

    private ScorcherPoses() {
    }

    /**
     * The pose a Scorcher's nozzle is in, its stream looking as {@code look} and aimed at {@code heading}: the reload
     * it cools over, with no throw and no flash; its beat how far a nozzle aimed up the screen is turned aside; its
     * nozzle, fire and Burning pick.
     */
    static TowerPose poseOf(ScorcherTower tower, StreamLook look, double heading) {
        List<TowerCue> held = new ArrayList<>(SCORCHER_CUES);
        TowerPoses.hold(held, TowerCue.STREAMING, tower.isStreaming());
        TowerPoses.hold(held, TowerCue.DRAGONS_BREATH, look.dragonsBreath());
        TowerPoses.hold(held, TowerCue.BLUE_FLAME, look.blueFlame());
        TowerPoses.hold(held, TowerCue.LONG_BARREL, tower.reachesPastItsBase());
        TowerPoses.hold(held, TowerCue.WIDE_NOZZLE, tower.wideNozzle());
        switch (tower.burningPick()) {
            case HEATSTROKE -> held.add(TowerCue.HEATSTROKE);
            case MELTDOWN -> held.add(TowerCue.MELTDOWN);
            case THERMAL_SHOCK -> held.add(TowerCue.THERMAL_SHOCK);
            case NONE -> {
            }
        }
        TowerPose pose = TowerPose.holding(held).withBeat(ScorcherWorks.northStep(heading, look.dragonsBreath()));
        float left = tower.reloadLeft();
        return left <= 0f ? pose : pose.refilling(1f - left);
    }

    /** The anchors of a Scorcher's nozzle aimed at {@code heading}, which move with its tier, reach and head. */
    static TowerAnchors anchorsOf(ScorcherTower tower, StreamLook look, int tier, double heading) {
        TowerPose nozzle = TowerPose.idle().withBeat(ScorcherWorks.northStep(heading, look.dragonsBreath()))
                .with(TowerCue.DRAGONS_BREATH, look.dragonsBreath())
                .with(TowerCue.LONG_BARREL, tower.reachesPastItsBase());
        return TowerAnchors.of(TowerBodyLooks.kindLookOf(look), tier, nozzle);
    }
}
