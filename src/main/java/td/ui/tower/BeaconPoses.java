package td.ui.tower;

import td.tower.Tower;
import td.tower.TowerVisitor;
import td.tower.beacon.BeaconTower;
import td.tower.beacon.SpotlightPick;
import td.ui.paint.MomentLength;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

/**
 * What a Beacon's work shows, from what the Beacon publishes: its lantern's picks and panes, a pulse of its light, where
 * its lit side turns; and, once a frame, which towers stand in a Beacon's light and how far each has answered its
 * last pulse.
 */
final class BeaconPoses {

    /** A pulse swells the lantern's glow and runs out to the edge of its light over this long. */
    private static final int PULSE_TICKS = MomentLength.LONG.ticks();
    /** A Lit tower's lamp blinks in answer over this long, once the pulse reaches it. */
    private static final int ANSWER_TICKS = MomentLength.SHORT.ticks();
    private static final int BEACON_CUES = 3;
    /** A Lit tower's answer at rest, one instance, so a frame boxes no answer for a tower no pulse has reached. */
    private static final Float AT_REST = 1f;

    private BeaconPoses() {
    }

    /**
     * A Beacon's lantern: whiter in Daylight, a crystal with Prism, its Spotlight pick, a pane for each tower type its
     * light holds while it reads them (Prism the types it carries, Kinship the looks it lights), and a pulse of its
     * light as its recoil, fading as it runs out.
     */
    static TowerPose poseOf(BeaconTower tower, int gameTime, double interpolationAlpha) {
        List<TowerCue> held = new ArrayList<>(BEACON_CUES);
        TowerSpriteFrameBuilder.hold(held, TowerCue.DAYLIGHT, tower.givesDaylight());
        TowerSpriteFrameBuilder.hold(held, TowerCue.PRISM, tower.carriesPrism());
        switch (tower.spotlightPick()) {
            case SEARCHLIGHT -> held.add(TowerCue.SEARCHLIGHT);
            case LAST_LIGHT -> held.add(TowerCue.LAST_LIGHT);
            case RINGLEADER -> held.add(TowerCue.RINGLEADER);
            case NONE -> {
            }
        }
        OptionalInt pulse = tower.ticksSincePulse(gameTime, PULSE_TICKS);
        float left = pulse.isPresent()
                ? 1f - Math.min(1f, (pulse.getAsInt() + (float) interpolationAlpha) / PULSE_TICKS) : 0f;
        return new TowerPose(Set.copyOf(held), 0, 0, List.of(), List.of(), panesOf(tower), left, false, 1f, 0);
    }

    /** The looks a Beacon's panes take, each once, in the order the towers were built. */
    private static List<TowerLook> panesOf(BeaconTower tower) {
        if (!tower.readsTowerTypes()) {
            return List.of();
        }
        boolean types = tower.carriesPrism();
        // A loop rather than a distinct stream, which builds a hash set for every Beacon in every frame.
        List<TowerLook> panes = new ArrayList<>();
        for (Tower lit : tower.litTowers()) {
            TowerLook look = types ? TowerSpriteFrameBuilder.lookFor(lit.getType())
                    : TowerSpriteFrameBuilder.bodyLookOf(lit);
            if (!panes.contains(look)) {
                panes.add(look);
            }
        }
        return panes;
    }

    /**
     * Where a Beacon on {@code at}'s cell turns its lantern's lit side: to the enemy its Spotlight holds, else round
     * slowly on its own clock; nowhere without a Spotlight pick.
     */
    static double headingOf(Tower at, BeaconTower tower, float lifeSeconds) {
        if (tower.spotlightPick() == SpotlightPick.NONE) {
            return 0.0;
        }
        return tower.heldEnemy().map(enemy -> Math.atan2(enemy.getY() - at.getY(), enemy.getX() - at.getX()))
                .orElseGet(() -> BeaconWorks.sweepOf(lifeSeconds));
    }

    /**
     * Every tower in a Beacon's light among {@code roster}, with how far its lamp has answered the last pulse that
     * reached it: 1 at rest. A pulse reaches a tower later the farther out it stands.
     */
    static Map<Tower, Float> litAmong(List<Tower> roster, int gameTime, double interpolationAlpha) {
        Map<Tower, Float> lit = new IdentityHashMap<>();
        for (int i = 0; i < roster.size(); i++) {
            Tower source = roster.get(i);
            TowerVisitor.beaconOf(source).ifPresent(beacon -> light(lit, source, beacon, gameTime, interpolationAlpha));
        }
        return lit;
    }

    private static void light(Map<Tower, Float> lit, Tower source, BeaconTower beacon, int gameTime,
                              double interpolationAlpha) {
        OptionalInt pulse = beacon.ticksSincePulse(gameTime, PULSE_TICKS + ANSWER_TICKS);
        float reach = Math.max(1f, source.getRangeReal());
        for (Tower each : beacon.litTowers()) {
            if (pulse.isEmpty()) {
                lit.putIfAbsent(each, AT_REST);
                continue;
            }
            double out = Math.hypot(each.getX() - source.getX(), each.getY() - source.getY()) / reach;
            float since = pulse.getAsInt() + (float) interpolationAlpha - (float) (PULSE_TICKS * Math.min(1.0, out));
            lit.merge(each, since < 0f ? AT_REST : Math.min(1f, since / ANSWER_TICKS), Math::min);
        }
    }
}
