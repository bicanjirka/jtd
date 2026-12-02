package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.paint.EffectLooks;
import td.ui.paint.TowerLooks;
import td.ui.render.EffectLook;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The work of the Beacon: a small lighthouse, a stone tower tapering up from its door to a dark gallery, a lantern room
 * of warm light behind bronze mullions under a bronze cone of a roof. Kinship tints the lantern's panes in the colours
 * of the tower types it lights; Daylight burns it white; with Prism a clear crystal stands on the roof with a mote
 * turning in it for each tower type the light carries, and a bead on the footing lights in each one's colour. A
 * Spotlight pick gives it a head of {@link #FACINGS} turns: the pane the lantern's own light shines through, burning in
 * the pick's colour, and awake a soft cone from it widening to a pool on the ground. Awake, moths circle the lantern;
 * a pulse of its light swells the lantern's glow.
 */
final class BeaconWorks implements WorkDesign {

    /** The lantern's lit side turns in this many steps. */
    static final int FACINGS = 32;
    /** The lantern's bright side sweeps round once in this many seconds while it holds no one. */
    private static final double SWEEP_SECONDS = 9;

    private static final Color BEACON = TowerLooks.color(TowerLook.BEACON);
    private static final Color STONE = BeingPainter.mix(new Color(0xc8c0ac), BEACON, 0.25);
    private static final Color BAND = BeingPainter.mix(STONE, new Color(0xb04030), 0.55);
    private static final Color BRONZE = new Color(0x5a4030);
    private static final Color WARM = new Color(0xfff0c0);
    private static final Color WARM_GLOW = new Color(0xffe2a0);
    private static final Color DAY_GLOW = new Color(0xf4f8ff);
    private static final Color DARK_BEAD = new Color(0x3a3c46);
    private static final Color CLEAR = BeingPainter.mix(new Color(0xf2f6ff), TowerLooks.color(TowerLook.AERIE), 0.15);
    private static final Color MOTH = new Color(0xfff6e0);
    /** How far out of the lantern room's middle its lit pane burns, as a share of the room's radius. */
    private static final double PANE_OUT = 0.95;
    private static final Color SEARCHLIGHT = EffectLooks.color(EffectLook.SPOTLIGHT);
    private static final Color LAST_LIGHT = EffectLooks.color(EffectLook.SPOTLIGHT_EMBER);
    private static final Color RINGLEADER = EffectLooks.color(EffectLook.SPOTLIGHT_GOLD);
    /** The tower types whose beads lie round a Prism's footing, in this order. */
    private static final List<TowerLook> TYPES = List.of(TowerLook.SNIPER, TowerLook.BURST, TowerLook.MORTAR,
            TowerLook.SCORCHER, TowerLook.AERIE, TowerLook.OBELISK);
    /** Moths circle the lantern awake: two, three from this tier. */
    private static final int THIRD_MOTH_TIER = 3;
    private static final int MOTH_STRENGTH = 210;
    private static final int MOTE_STRENGTH = 230;
    private static final int CROWN_STRENGTH = 200;
    /** How strong a halo baked into the body burns awake, and asleep. */
    private static final double HALO_AWAKE = 0.5;
    private static final double HALO_ASLEEP = 0.15;
    /** Daylight's glow reaches this far round the lantern, in cells before Tier IV thickens it. */
    private static final double DAY_REACH = 0.42;
    /**
     * The lantern's wide glow stands in the body's picture; the lamp that breathes, gathers and gutters over it is this
     * share of it across, so a breath costs a small stamp, not one as wide as the glow.
     */
    private static final double BREATH_SHARE = 0.5;
    /** How strong the lantern's baked glow burns awake and asleep, and how much more at Tier IV, as a lamp would. */
    private static final double LANTERN_AWAKE = 0.4;
    private static final double LANTERN_ASLEEP = 0.03;
    private static final double LANTERN_GREAT = 0.15;
    /** The inner of the two halos a baked glow is, its share of the outer's reach and how much stronger it is. */
    private static final double CORE_SHARE = 0.4;
    private static final double CORE_STRENGTH = 1.4;
    /** A pulse swells the lantern's glow out by this much at its height, in cells. */
    private static final double PULSE_REACH = 0.35;

    private BeaconWorks() {
    }

    /** The family's line in {@link TowerWorks}. */
    static Map<TowerLook, WorkDesign> designs() {
        return Map.of(TowerLook.BEACON, new BeaconWorks());
    }

    /** Where the lantern's bright side turns while it holds no one: round, slowly, on the tower's own clock. */
    static double sweepOf(float lifeSeconds) {
        return 2 * Math.PI * (lifeSeconds % SWEEP_SECONDS) / SWEEP_SECONDS;
    }

    /**
     * The lighthouse's measures at a tier, in cells, before the tier grows it: the footing's top, how thick its masses
     * are, how far the tier grows it, the gallery's height, the lantern room's radius and top, and the roof's tip.
     */
    private record Lighthouse(double z, double k, double g, double gallery, double room, double roomTop, double crown) {

        static Lighthouse of(int tier) {
            int tall = Math.min(tier, WorkPose.TIERS - 2);
            double z = WorkFooting.top(tier);
            double k = tier == WorkPose.TIERS - 1 ? 1.26 : 1;
            double gallery = z + 0.62 + 0.13 * tall;
            double roomTop = gallery + 0.195;
            return new Lighthouse(z, k, 1 + 0.08 * tall, gallery, 0.058 * k, roomTop, roomTop + 0.16);
        }

        /** A height on the work as the tier grows it. */
        double grown(double height) {
            return this.z + (height - this.z) * this.g;
        }

        /** The height of the lantern's light. */
        double lantern() {
            return this.gallery + 0.1;
        }
    }

    @Override
    public Work built(WorkPose pose) {
        Lighthouse h = Lighthouse.of(pose.tier());
        double lantern = h.grown(h.lantern());
        boolean day = pose.has(TowerCue.DAYLIGHT);
        Work work = Work.of(this.body(pose, h), WorkAnchors.topped(h.grown(h.crown + 0.03))
                .withMuzzle(h.room * h.g * PANE_OUT, lantern, lantern), WorkFooting.footprint(pose.tier()))
                .withLamps(List.of(Lamp.glow(0, 0, lantern, (day ? DAY_REACH * h.k : idleReach(pose)) * BREATH_SHARE,
                        day ? DAY_GLOW : WARM_GLOW)));
        return beamOf(pose).map(beam -> work.withHead(head(pose, h, beam), FACINGS)).orElse(work);
    }

    /**
     * Its lamps this frame: the lantern's breathing lamp its work holds, warm or white, swelling with a pulse; with
     * Prism the crystal's motes turning; awake, the moths circling the lantern.
     */
    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        Lighthouse h = Lighthouse.of(pose.tier());
        double lantern = h.grown(h.lantern());
        double seconds = tower.lifeSeconds();
        boolean day = pose.has(TowerCue.DAYLIGHT);
        List<Lamp> lamps = new ArrayList<>(work.lamps().size() + 3 + pose.panes().size());
        lamps.addAll(work.lamps());
        double idle = idleReach(pose);
        float pulse = tower.pose().recoil();
        if (pulse > 0f) {
            lamps.add(Lamp.glow(0, 0, lantern, idle + PULSE_REACH * pulse * h.k,
                    strength(day ? DAY_GLOW : WARM_GLOW, Math.round(255 * pulse))).withFlame(Lamp.Flame.STEADY));
        }
        if (pose.has(TowerCue.PRISM)) {
            List<TowerLook> carried = pose.panes();
            for (int i = 0; i < carried.size(); i++) {
                double a = seconds * 0.7 + 2 * Math.PI * i / carried.size();
                lamps.add(Lamp.glow(0.05 * h.k * Math.cos(a), 0.035 * h.k * Math.sin(a) + 0.03,
                        h.grown(h.crown + 0.08 + 0.03 * Math.sin(a * 2)), 0.05,
                        strength(BeingPainter.mix(TowerLooks.color(carried.get(i)), Color.WHITE, 0.3), MOTE_STRENGTH))
                        .withFlame(Lamp.Flame.STEADY));
            }
        }
        int moths = pose.tier() >= THIRD_MOTH_TIER ? 3 : 2;
        for (int i = 0; i < moths; i++) {
            double a = seconds * (1.9 + 0.37 * i) + 2.1 * i;
            double out = (0.15 + 0.04 * i) * h.k * (1 + 0.15 * Math.sin(seconds * 3.1 + i));
            lamps.add(Lamp.glow(out * Math.cos(a), out * 0.6 * Math.sin(a), lantern + 0.05 * Math.sin(seconds * 4.3 + i),
                    0.045, strength(MOTH, MOTH_STRENGTH)).withFlame(Lamp.Flame.STEADY));
        }
        return WorkDress.of(List.of(), lamps);
    }

    /** The colour a Spotlight pick's beam burns in: white for the strongest, ember for a leak, gold for a leader. */
    private static Optional<Color> beamOf(WorkPose pose) {
        if (pose.has(TowerCue.SEARCHLIGHT)) {
            return Optional.of(SEARCHLIGHT);
        }
        if (pose.has(TowerCue.LAST_LIGHT)) {
            return Optional.of(LAST_LIGHT);
        }
        return pose.has(TowerCue.RINGLEADER) ? Optional.of(RINGLEADER) : Optional.empty();
    }

    /** The lighthouse on its footing: Prism's beads, the tower, the gallery, the lantern room and its roof. */
    private Being body(WorkPose pose, Lighthouse h) {
        BeingSketch body = new BeingSketch();
        WorkFooting.lay(body, pose.tier(), BEACON, BEACON);
        int work = body.count();
        double z = h.z;
        double k = h.k;
        double halo = pose.stance() == WorkPose.Stance.AWAKE ? HALO_AWAKE : HALO_ASLEEP;
        boolean day = pose.has(TowerCue.DAYLIGHT);
        Color warm = day ? Color.WHITE : WARM;
        Color trim = WorkFooting.trim(pose.tier());
        if (pose.has(TowerCue.PRISM)) {
            beads(body, pose, z, halo);
        }
        double gallery = h.gallery;
        double tall = gallery - z;
        body.limb(0, 0, z, 0.125 * k, 0, 0, gallery, 0.072 * k, STONE);
        body.limb(0, 0, z + tall * 0.3, 0.105 * k, 0, 0, z + tall * 0.3 + 0.05, 0.1 * k, BAND);
        body.limb(0, 0, z + tall * 0.62, 0.09 * k, 0, 0, z + tall * 0.62 + 0.05, 0.086 * k, BAND);
        double[] facing = {0, 1, 0.15};
        body.mark(BRONZE, 0.045 * k, facing, 0, 0.122 * k, z + 0.02, 0, 0.12 * k, z + 0.1);
        body.mark(BeingPainter.mix(BRONZE, Color.BLACK, 0.2), 0.026, facing, 0, 0.088 * k, z + tall * 0.8, 0, 0.085 * k,
                z + tall * 0.8 + 0.05);
        body.drum(0, 0, gallery, gallery + 0.025, 0.125 * k, 0.125 * k, BRONZE, BeingPainter.mix(BRONZE, Color.WHITE, 0.12));
        if (pose.tier() >= 2) {
            body.limb(0, 0, gallery + 0.02, 0.127 * k, 0, 0, gallery + 0.032, 0.127 * k, trim);
        }
        double room = h.room;
        double roomTop = h.roomTop;
        body.flow(0, 0, gallery + 0.03, room, 0, 0, roomTop, room, warm);
        for (int side = -1; side <= 1; side += 2) {
            body.limb(side * room * 0.55, room * 0.84, gallery + 0.03, 0.008, side * room * 0.55, room * 0.84, roomTop,
                    0.008, BRONZE);
        }
        if (!pose.has(TowerCue.PRISM)) {
            panes(body, pose.panes(), room, gallery);
        }
        if (day) {
            body.lamp(0, 0, h.lantern(), room * 0.8, Color.WHITE);
        }
        double lit = (pose.stance() == WorkPose.Stance.AWAKE ? LANTERN_AWAKE : LANTERN_ASLEEP)
                + (pose.great() ? LANTERN_GREAT : 0);
        glow(body, h.lantern(), day ? DAY_REACH * k : idleReach(pose), day ? DAY_GLOW : WARM_GLOW, lit);
        if (pose.has(TowerCue.PRISM) && pose.stance() == WorkPose.Stance.AWAKE) {
            glow(body, h.crown + 0.1, 0.26 * k, Color.WHITE, CROWN_STRENGTH / 255.0);
        }
        if (pose.has(TowerCue.RINGLEADER)) {
            body.ball(0, 0, roomTop + 0.17, 0.032 * k, WorkFooting.GOLD);
        }
        body.limb(0, 0, roomTop - 0.01, 0.085 * k, 0, 0, h.crown, 0.006, BRONZE);
        if (pose.has(TowerCue.PRISM)) {
            body.shard(0, 0, h.crown - 0.02, 0.24, 0.07 * k, 0, 0, CLEAR, pose.great() ? 3 : 2);
        } else {
            body.ball(0, 0, h.crown + 0.01, 0.026 * k, trim);
        }
        if (pose.great()) {
            for (int i = 0; i < 4; i++) {
                double a = Math.toRadians(45 + 90 * i);
                double x = 0.36 * Math.cos(a);
                double y = 0.36 * Math.sin(a);
                body.limb(x, y, z - 0.08, 0.035, x, y, z + 0.08, 0.03, BeingPainter.mix(STONE, Color.BLACK, 0.25));
                body.lamp(x, y, z + 0.12, 0.04, warm);
                body.halo(x, y, z + 0.12, 0.07, WARM_GLOW, halo * 0.8);
            }
        }
        return body.grow(work, h.g, z).shadow(WorkFooting.UNSHADOWED).done();
    }

    /** How far the lantern's own glow reaches round it, in cells, when Daylight does not whiten it. */
    private static double idleReach(WorkPose pose) {
        return pose.great() ? 0.25 : 0.22 + 0.02 * pose.tall();
    }

    /**
     * A steady glow {@code reach} cells round the lantern's axis at {@code height}, baked into the body's picture: a
     * wide faint halo over a brighter core, as a lamp's glow falls off.
     */
    private static void glow(BeingSketch body, double height, double reach, Color colour, double strength) {
        body.halo(0, 0, height, reach, colour, strength * 0.45);
        body.halo(0, 0, height, reach * CORE_SHARE, colour, Math.min(1, strength * CORE_STRENGTH));
    }

    /** Prism's beads round the footing, one per tower type, lit in the colour of each its light carries. */
    private static void beads(BeingSketch body, WorkPose pose, double z, double halo) {
        double out = pose.great() ? 0.31 : 0.26;
        for (int i = 0; i < TYPES.size(); i++) {
            double a = Math.toRadians(30 + 60 * i);
            double x = out * Math.cos(a);
            double y = out * Math.sin(a);
            TowerLook type = TYPES.get(i);
            if (pose.panes().contains(type)) {
                Color colour = TowerLooks.color(type);
                body.lamp(x, y, z + 0.02, 0.036, BeingPainter.mix(colour, Color.WHITE, 0.25));
                body.halo(x, y, z + 0.02, 0.12, colour, halo);
            } else {
                body.lamp(x, y, z + 0.02, 0.036, DARK_BEAD);
            }
        }
    }

    /** Kinship's panes on the lantern's near side, tinted in the colours of the looks it lights. */
    private static void panes(BeingSketch body, List<TowerLook> lit, double room, double gallery) {
        for (int i = 0; i < lit.size(); i++) {
            double a = Math.toRadians(200 + 140.0 * (i + 0.5) / lit.size());
            body.lamp(room * 1.02 * Math.cos(a), -room * 1.02 * Math.sin(a), gallery + 0.11, room * 0.36,
                    BeingPainter.mix(TowerLooks.color(lit.get(i)), Color.WHITE, 0.2));
        }
    }

    /**
     * The lantern's lit side along {@code +x}: the pane its light shines through, burning in {@code beam}; awake, a
     * soft cone of that light from the pane widening to a pool on the ground, never a solid bar, unless it holds an
     * enemy, when its beam runs from the pane to the enemy instead.
     */
    private static Being head(WorkPose pose, Lighthouse h, Color beam) {
        BeingSketch head = new BeingSketch();
        double k = h.k;
        double room = h.room;
        double at = h.lantern();
        head.lamp(room * PANE_OUT, 0, at, room * 0.7, BeingPainter.mix(beam, Color.WHITE, 0.45));
        if (pose.stance() == WorkPose.Stance.AWAKE && !pose.has(TowerCue.ENEMY_HELD)) {
            head.halo(room, 0, at, 0.14 * k, beam, 0.85);
            int steps = 12;
            double reach = 0.78;
            for (int i = 1; i <= steps; i++) {
                double t = i / (double) steps;
                head.halo(room + reach * t, 0, at + (h.z + 0.04 - at) * t, (0.05 + 0.17 * t) * k, beam, 0.5 - 0.012 * i);
            }
            head.halo(room + reach, 0, h.z + 0.03, 0.3 * k, beam, 0.55);
            head.halo(room + reach, 0, h.z + 0.03, 0.12 * k, BeingPainter.mix(beam, Color.WHITE, 0.5), 0.6);
        } else {
            head.halo(room, 0, at, 0.08 * k, beam, 0.3);
        }
        return head.grow(0, h.g, h.z).shadow(WorkFooting.UNSHADOWED).done();
    }

    private static Color strength(Color colour, int alpha) {
        return new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), Math.clamp(alpha, 0, 255));
    }
}
