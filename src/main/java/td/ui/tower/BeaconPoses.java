package td.ui.tower;

import td.enemy.EnemyMob;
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
import java.util.Optional;
import java.util.OptionalInt;

/**
 * What a Beacon's work shows, from what the Beacon publishes: its lantern's picks and panes, a pulse of its light, where
 * its lit side turns. An instance is one frame's lights: which towers stand in a Beacon's light, how far each has
 * answered its last pulse, and whether one teaches or shelters it.
 */
final class BeaconPoses {

    /** A pulse swells the lantern's glow and runs out to the edge of its light over this long. */
    private static final int PULSE_TICKS = MomentLength.LONG.ticks();
    /** A Lit tower's lamp blinks in answer over this long, once the pulse reaches it. */
    private static final int ANSWER_TICKS = MomentLength.SHORT.ticks();
    private static final int BEACON_CUES = 3;
    /** The lantern's bright side sweeps round once in this many seconds while it holds no one. */
    private static final double SWEEP_SECONDS = 9;
    /** A Lit tower at rest, sheltered or not: one instance each, so a frame builds none for a tower nothing reaches. */
    private static final LitBy AT_REST = new LitBy(1f, false, false);
    private static final LitBy AT_REST_SHELTERED = new LitBy(1f, false, true);

    /**
     * What the lights that light a tower show on it.
     *
     * @param answer    how far its lamp has answered the last pulse that reached it: 1 at rest
     * @param taught    whether one teaches it as Mentor's apprentice
     * @param sanctuary whether one keeps every jam and blinding off it
     */
    record LitBy(float answer, boolean taught, boolean sanctuary) {

        /** What a tower no light reaches shows: nothing. */
        static final LitBy DARK = new LitBy(1f, false, false);

        /** What two lights show together: the answer further from rest, either's lesson and shelter. */
        LitBy and(LitBy other) {
            LitBy both = new LitBy(Math.min(this.answer, other.answer), this.taught || other.taught,
                    this.sanctuary || other.sanctuary);
            return both.equals(this) ? this : both;
        }
    }

    /** The towers the Beacons light in one frame, and what the lights show on each. */
    private final Map<Tower, LitBy> lit;

    private BeaconPoses(Map<Tower, LitBy> lit) {
        this.lit = lit;
    }

    /**
     * A Beacon's lantern: whiter in Daylight, a crystal with Prism, its Spotlight pick, a pane for each tower type its
     * light holds while it reads them (Prism the types it carries, Kinship the looks it lights), and a pulse of its
     * light as its recoil, fading as it runs out.
     */
    static TowerPose poseOf(BeaconTower tower, int gameTime, double interpolationAlpha) {
        List<TowerCue> held = new ArrayList<>(BEACON_CUES);
        TowerPoses.hold(held, TowerCue.DAYLIGHT, tower.givesDaylight());
        TowerPoses.hold(held, TowerCue.PRISM, tower.carriesPrism());
        switch (tower.spotlightPick()) {
            case SEARCHLIGHT -> held.add(TowerCue.SEARCHLIGHT);
            case LAST_LIGHT -> held.add(TowerCue.LAST_LIGHT);
            case RINGLEADER -> held.add(TowerCue.RINGLEADER);
            case NONE -> {
            }
        }
        TowerPoses.hold(held, TowerCue.ENEMY_HELD,
                tower.spotlightPick() != SpotlightPick.NONE && tower.heldEnemy().isPresent());
        OptionalInt pulse = tower.ticksSincePulse(gameTime, PULSE_TICKS);
        float left = pulse.isPresent()
                ? 1f - Math.min(1f, (pulse.getAsInt() + (float) interpolationAlpha) / PULSE_TICKS) : 0f;
        return TowerPose.holding(held).withPanes(panesOf(tower)).withRecoil(left);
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
            TowerLook look = types ? TowerBodyLooks.lookFor(lit.getType())
                    : TowerBodyLooks.bodyLookOf(lit);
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
        Optional<EnemyMob> held = tower.heldEnemy();
        return held.isPresent() ? Math.atan2(held.get().getY() - at.getY(), held.get().getX() - at.getX())
                : sweepOf(lifeSeconds);
    }

    /** Where the lantern's bright side turns while it holds no one: round, slowly, on the tower's own clock. */
    private static double sweepOf(float lifeSeconds) {
        return 2 * Math.PI * (lifeSeconds % SWEEP_SECONDS) / SWEEP_SECONDS;
    }

    /**
     * Every tower in a Beacon's light among {@code roster}, with what the lights show on it. A pulse reaches a tower
     * later the farther out it stands.
     */
    static BeaconPoses litAmong(List<Tower> roster, int gameTime, double interpolationAlpha) {
        Map<Tower, LitBy> lit = new IdentityHashMap<>();
        for (int i = 0; i < roster.size(); i++) {
            Tower source = roster.get(i);
            if (source.isFrozen()) {
                continue;
            }
            Optional<BeaconTower> beacon = TowerVisitor.beaconOf(source);
            if (beacon.isPresent()) {
                light(lit, source, beacon.get(), gameTime, interpolationAlpha);
            }
        }
        return new BeaconPoses(lit);
    }

    /** Whether a Beacon lights {@code tower} this frame. */
    boolean lights(Tower tower) {
        return this.lit.containsKey(tower);
    }

    /** What the lights show on {@code tower} this frame; nothing when none lights it. */
    LitBy on(Tower tower) {
        return this.lit.getOrDefault(tower, LitBy.DARK);
    }

    private static void light(Map<Tower, LitBy> lit, Tower source, BeaconTower beacon, int gameTime,
                              double interpolationAlpha) {
        OptionalInt pulse = beacon.ticksSincePulse(gameTime, PULSE_TICKS + ANSWER_TICKS);
        float reach = Math.max(1f, source.getRangeReal());
        LitBy rest = beacon.givesSanctuary() ? AT_REST_SHELTERED : AT_REST;
        Optional<Tower> apprentice = beacon.mentors() ? beacon.apprentice() : Optional.empty();
        for (Tower each : beacon.litTowers()) {
            float answer = 1f;
            if (pulse.isPresent()) {
                double out = Math.hypot(each.getX() - source.getX(), each.getY() - source.getY()) / reach;
                float since = pulse.getAsInt() + (float) interpolationAlpha
                        - (float) (PULSE_TICKS * Math.min(1.0, out));
                answer = since < 0f ? 1f : Math.min(1f, since / ANSWER_TICKS);
            }
            boolean taught = apprentice.isPresent() && apprentice.get() == each;
            LitBy by = answer >= 1f && !taught ? rest : new LitBy(answer, taught, rest.sanctuary());
            lit.merge(each, by, LitBy::and);
        }
    }
}
