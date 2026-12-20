package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.paint.EffectLooks;
import td.ui.paint.TowerLooks;
import td.ui.render.EffectLook;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The work of the Beacon: a lighthouse ({@link LighthouseCut}), its lantern room in the tower's own warm light, white in
 * Daylight, burning through slits under Glare, its roof a clear crystal with Prism. A Spotlight pick turns a lit side in
 * its lantern, a head of {@link #FACINGS} turns, in the pick's colour and a shape of its own: a broad window for the
 * Searchlight, a narrow slit for Last Light, a tall slit between two short ones for the Ringleader, the one the others
 * follow. Turned away from the viewer it hides under the roof, and is seen through the glass on the near side. A
 * pulse of its light swells a glow round the lantern and rings the bell, and its foot calls for a tier that waits;
 * nothing else on it glows.
 */
final class BeaconWorks implements WorkDesign {

    /** The lantern's lit side turns in this many steps. */
    static final int FACINGS = 32;
    /** Asleep it looks round slowly, so it turns in finer steps, which the eye does not tell apart. */
    private static final int FACINGS_ASLEEP = 256;
    /** The bell swings out this far at the most. */
    private static final double SWING = Math.toRadians(45);
    /** Its foot calls for a tier that waits, a glow this wide. */
    private static final double CALL_REACH = 0.16;
    private static final double FINIAL = 0.035;

    private static final Color BEACON = TowerLooks.color(TowerLook.BEACON);
    private static final Color WARM_GLOW = new Color(0xffe2a0);
    private static final Color DAY_GLOW = new Color(0xf4f8ff);
    private static final Color SEARCHLIGHT = EffectLooks.color(EffectLook.SPOTLIGHT);
    private static final Color LAST_LIGHT = EffectLooks.color(EffectLook.SPOTLIGHT_EMBER);
    private static final Color RINGLEADER = EffectLooks.color(EffectLook.SPOTLIGHT_GOLD);
    /** A pulse swells a glow round the lantern out to this far at its height, in cells. */
    private static final double PULSE_REACH = 0.5;
    /** The lit side lies this much outside the lantern's glass, so it stands over it whichever way it turns. */
    private static final double OVER_GLASS = 1.02;
    /** It is laid in pieces this many radians round. */
    private static final double PIECE = Math.toRadians(9);
    /** How far round each side of its aim each lit side reaches, in radians, and how far the Ringleader's short slits stand from its tall one. */
    private static final double BROAD = Math.toRadians(48);
    private static final double SLIT = Math.toRadians(13);
    private static final double PODIUM_OUT = Math.toRadians(34);
    /** The Ringleader's slits beside the middle one reach this share of the way up. */
    private static final double SIDE_SLITS = 0.55;
    /** Its pieces overlap by this much, so no seam shows between them. */
    private static final double OVERLAP = Math.toRadians(1.5);
    /** How much of the glass's height, at top and foot, a lit side leaves. */
    private static final double MARGIN = 0.1;
    /** Asleep, a lit side burns this much darker. */
    private static final double ASLEEP = 0.3;
    /** The light seen through the lantern is this much darker than the side it turns to. */
    private static final double THROUGH = 0.12;

    private BeaconWorks() {
    }

    /** The family's line in {@link TowerWorks}. */
    static Map<TowerLook, WorkDesign> designs() {
        return Map.of(TowerLook.BEACON, new BeaconWorks());
    }

    @Override
    public Work built(WorkPose pose) {
        LighthouseCut h = LighthouseCut.of(pose.tier());
        WorkAnchors anchors = WorkAnchors.topped(h.roofTop() + FINIAL).withMuzzle(h.room(), h.lantern(), h.lantern());
        BeingPoint call = h.call();
        Work work = Work.of(body(pose, h), anchors, WorkFooting.footprint(pose.tier()))
                .withLamps(List.of(Lamp.call(call.x(), call.y(), call.z(), CALL_REACH * h.k(), WorkFooting.GOLD)));
        int facings = pose.stance() == WorkPose.Stance.ASLEEP ? FACINGS_ASLEEP : FACINGS;
        return spotOf(pose).map(spot -> work.withHead(head(h, spot, pose.stance()), facings)).orElse(work);
    }

    /** The bell's swing is its step. */
    @Override
    public int stepOf(TowerPose pose) {
        return pose.beat();
    }

    /** How far the bell is swung at {@code step}, in radians, the viewer's right positive. */
    static double swingOf(int step) {
        int out = BeaconPoses.SWING_STEPS;
        return step <= out ? SWING * step / out : -SWING * (step - out) / out;
    }

    /** Its lamps this frame: the call, and a pulse of its light swelling round the lantern, warm or white. */
    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        float pulse = tower.pose().recoil();
        if (pulse <= 0f) {
            return WorkDress.plain(work);
        }
        LighthouseCut h = LighthouseCut.of(pose.tier());
        Color glow = pose.has(TowerCue.DAYLIGHT) ? DAY_GLOW : WARM_GLOW;
        return WorkDress.of(List.of(), List.of(work.lamps().getFirst(), Lamp.glow(0, 0, h.lantern(),
                PULSE_REACH * pulse * h.k(), Lamp.strength(glow, Math.round(255 * pulse))).withFlame(Lamp.Flame.STEADY)));
    }

    /** The shape a Spotlight pick's lit side takes. */
    private enum Shape {
        BROAD,
        SLIT,
        PODIUM
    }

    /** A Spotlight's lit side: its shape and its colour. */
    private record Spot(Shape shape, Color colour) {
    }

    private static Optional<Spot> spotOf(WorkPose pose) {
        if (pose.has(TowerCue.SEARCHLIGHT)) {
            return Optional.of(new Spot(Shape.BROAD, SEARCHLIGHT));
        }
        if (pose.has(TowerCue.LAST_LIGHT)) {
            return Optional.of(new Spot(Shape.SLIT, LAST_LIGHT));
        }
        return pose.has(TowerCue.RINGLEADER) ? Optional.of(new Spot(Shape.PODIUM, RINGLEADER)) : Optional.empty();
    }

    /** The lighthouse on its footing. */
    private static Being body(WorkPose pose, LighthouseCut h) {
        BeingSketch body = new BeingSketch();
        WorkFooting.lay(body, pose.tier(), BEACON, BEACON);
        h.cut(body, pose);
        return WorkFooting.finished(body);
    }

    /**
     * A Spotlight's lit side round {@code +x}, over the lantern's glass: pieces that face out, so that each one turned
     * away from the viewer is not drawn and the roof's side of the lantern stays whole, and the same light seen through
     * the lantern across from it.
     */
    private static Being head(LighthouseCut h, Spot spot, WorkPose.Stance stance) {
        BeingSketch head = new BeingSketch();
        double r = h.room() * OVER_GLASS;
        double foot = h.glassFoot();
        double high = h.glassTop() - foot;
        double z0 = foot + high * MARGIN;
        double z1 = h.glassTop() - high * MARGIN;
        Color lit = stance == WorkPose.Stance.AWAKE ? BeingPainter.mix(spot.colour(), Color.WHITE, 0.25)
                : BeingPainter.mix(spot.colour(), Color.BLACK, ASLEEP);
        lit(head, spot.shape(), r, 0, z0, z1, lit);
        lit(head, spot.shape(), r, Math.PI, z0, z1, BeingPainter.mix(lit, Color.BLACK, THROUGH));
        return WorkFooting.finished(head);
    }

    /**
     * The lit side's {@code shape} round {@code aim} radians, over the glass: the side it turns to, or the same light
     * seen through the lantern on the side across from it, as the side turned away hides under the roof.
     */
    private static void lit(BeingSketch head, Shape shape, double r, double aim, double z0, double z1, Color colour) {
        switch (shape) {
            case BROAD -> band(head, r, aim - BROAD, aim + BROAD, z0, z1, colour);
            case SLIT -> band(head, r, aim - SLIT, aim + SLIT, z0, z1, colour);
            case PODIUM -> {
                double low = z0 + (z1 - z0) * (1 - SIDE_SLITS);
                band(head, r, aim - SLIT, aim + SLIT, z0, z1, colour);
                band(head, r, aim - PODIUM_OUT - SLIT, aim - PODIUM_OUT + SLIT, z0, low, colour);
                band(head, r, aim + PODIUM_OUT - SLIT, aim + PODIUM_OUT + SLIT, z0, low, colour);
            }
        }
    }

    /** A band of the lit side from {@code from} to {@code to} radians round the aim, between two heights. */
    private static void band(BeingSketch head, double r, double from, double to, double z0, double z1, Color colour) {
        int pieces = Math.max(1, (int) Math.ceil((to - from) / PIECE));
        for (int i = 0; i < pieces; i++) {
            double a = from + (to - from) * i / pieces - (i > 0 ? OVERLAP : 0);
            double c = from + (to - from) * (i + 1) / pieces;
            head.facet(colour, true, 0, 0, (z0 + z1) / 2, List.of(new double[] {r * Math.cos(a), r * Math.sin(a), z0},
                    new double[] {r * Math.cos(c), r * Math.sin(c), z0}, new double[] {r * Math.cos(c), r * Math.sin(c), z1},
                    new double[] {r * Math.cos(a), r * Math.sin(a), z1}));
        }
    }
}
