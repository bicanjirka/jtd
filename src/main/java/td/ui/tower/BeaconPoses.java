package td.ui.tower;

import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.TowerVisitor;
import td.tower.beacon.BeaconTower;
import td.tower.beacon.SpotlightPick;
import td.ui.paint.MomentLength;
import td.ui.render.LanternPane;
import td.ui.render.TowerCue;
import td.ui.render.TowerPose;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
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
    private static final int BEACON_CUES = 4;
    /** A pulse swings the bell out to this many steps to each side, this many times out and back. */
    static final int SWING_STEPS = 3;
    private static final double SWINGS = 1.5;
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
     * A Beacon's lantern: white in Daylight, slit under Glare, a crystal roof with Prism, its Spotlight pick, a pane for each tower type its
     * light holds while it reads them (Prism the types it carries, Kinship the looks it lights), and a pulse of its
     * light as its recoil, fading as it runs out.
     */
    static TowerPose poseOf(Tower self, BeaconTower tower, int gameTime, double interpolationAlpha) {
        List<TowerCue> held = new ArrayList<>(BEACON_CUES);
        TowerPoses.hold(held, TowerCue.DAYLIGHT, tower.givesDaylight());
        TowerPoses.hold(held, TowerCue.GLARE, tower.givesGlare());
        TowerPoses.hold(held, TowerCue.PRISM, tower.carriesPrism());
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
        return TowerPose.holding(held).withPanes(panesOf(self, tower)).withRecoil(left)
                .withBeat(tower.givesHeadStart() ? swingStep(left) : 0);
    }

    /**
     * The step the bell has swung to {@code left} of the way before a pulse of the light is over: out and back, dying
     * away; 0 hanging still, then the steps to the viewer's right, then those to the left.
     */
    private static int swingStep(float left) {
        if (left <= 0f) {
            return 0;
        }
        double run = 1 - left;
        long out = Math.round(Math.sin(2 * Math.PI * SWINGS * run) * left * SWING_STEPS);
        return out >= 0 ? (int) out : SWING_STEPS - (int) out;
    }

    /**
     * The lit panes of the Beacon {@code self}: one for each other kind of tower in its light, in the order they were
     * built, so that they count what Kinship counts; with Prism each burns in the mark it carries from that kind.
     */
    private static List<LanternPane> panesOf(Tower self, BeaconTower tower) {
        if (!tower.readsTowerTypes()) {
            return List.of();
        }
        boolean marks = tower.carriesPrism();
        List<TowerFactory.Type> kinds = new ArrayList<>();
        List<LanternPane> panes = new ArrayList<>();
        for (Tower lit : tower.litTowers()) {
            TowerFactory.Type kind = lit.getType();
            if (lit != self && !kinds.contains(kind)) {
                kinds.add(kind);
                panes.add(marks ? lit.prismMark().<LanternPane>map(mark -> new LanternPane.Mark(
                        BeaconEffectFrameBuilder.markLook(mark))).orElseGet(() -> kindPane(kind))
                        : kindPane(kind));
            }
        }
        return panes;
    }

    private static LanternPane kindPane(TowerFactory.Type kind) {
        return new LanternPane.Kind(TowerBodyLooks.lookFor(kind));
    }

    /**
     * Where a Beacon turns its lantern's lit side: toward the enemy its Spotlight holds, else where it last faced;
     * nowhere without a Spotlight pick.
     */
    static OptionalDouble headingOf(Tower at, BeaconTower tower, double interpolationAlpha) {
        return tower.spotlightPick() == SpotlightPick.NONE ? OptionalDouble.empty()
                : OptionalDouble.of(tower.lanternRadiansAt(at.isFrozen() ? 1.0 : interpolationAlpha));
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
