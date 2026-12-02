package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.paint.TowerLooks;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.util.List;
import java.util.Map;

/**
 * The works of the Scorcher and the Soulfire: a pot-bellied tank under an iron turret and a brass-mouthed nozzle, its
 * pilot a small flame standing off the nozzle's lip; the Soulfire's tank in dark iron, its flame violet-white. With
 * Dragon's Breath a dragon's head turns on the tank in place of the nozzle. The tank is its body and swells while it
 * pours, its vents glowing; the nozzle is a head of {@link #FACINGS} turns. Aimed up the screen the nozzle is drawn
 * turned aside and shorter, so it never stands on the tank like a candle's wick, while its stream keeps the true aim.
 * Over the reload the nozzle's tip cools from white to iron.
 */
final class ScorcherWorks implements WorkDesign {

    /** The nozzle turns in this many steps. */
    static final int FACINGS = 64;
    /** How far a nozzle aimed up the screen is turned aside and shortened, in this many steps. */
    private static final int NORTH_STEPS = 4;
    /** A nozzle aimed straight up the screen is drawn turned this far aside, in radians. */
    private static final double NORTH_ASIDE = 0.65;
    /** The tip cools over the reload in this many colours, white first; past the last it is iron. */
    private static final int COOLING_STEPS = 4;
    /** The pilot's glow flickers by up to this share of its strength. */
    private static final double FLICKER = 0.3;

    private static final Color SCORCHER = TowerLooks.color(TowerLook.SCORCHER);
    private static final Color SOUL_TANK = new Color(0x3e3a4e);
    private static final Color SOUL_INLAY = new Color(0x8a6ad8);
    private static final Color IRON = new Color(0x667084);
    private static final Color IRON_DARK = new Color(0x343944);
    private static final Color FROST = new Color(0x9fdcf2);
    private static final Color FLAME = new Color(0xffc860);
    private static final Color SOUL_FLAME = new Color(0xece2ff);
    private static final Color HEATSTROKE_FLAME = new Color(0xfff6b8);
    private static final Color MELTDOWN_FLAME = new Color(0xff9a48);
    private static final Color THERMAL_FLAME = new Color(0xd8f0ff);
    private static final Color BLUE_FLAME = new Color(0x78b4ff);
    private static final Color SLEEPING_PILOT = new Color(0x5a8cff);
    private static final Color VENT = new Color(0xffb050);
    private static final Color VENT_GLOW = new Color(0xff8a30);
    private static final Color MOLTEN = new Color(0xff6a38);
    private static final Color SLAG = new Color(0xff8a3c);
    private static final Color SLAG_HOT = new Color(0xffd890);
    private static final Color SLAG_DRIP = new Color(0xffb060);
    private static final Color CROWN_GLOW = new Color(0xfff0a0);
    private static final Color CANISTER_CAP = new Color(0xf0fbff);
    private static final Color DRAGON_HIDE = new Color(0xa02c20);
    private static final Color HORN = new Color(0xf0e0c0);
    /** The tip's colours as it cools over the reload, hottest first. */
    private static final Color[] COOLING = {Color.WHITE, new Color(0xffe08a), new Color(0xff9a40), new Color(0xb4462a)};
    /** A lamp's colour carries how strong it burns at full wake, as its alpha. */
    private static final int PILOT_STRENGTH = 160;
    private static final int TIP_STRENGTH = 230;
    private static final int MOUTH_STRENGTH = 200;
    /** A swollen tank, as it pours, is this much larger. */
    private static final double SWELL = 0.08;
    /** How strong a halo baked into the body burns awake, and asleep. */
    private static final double HALO_AWAKE = 0.32;
    private static final double HALO_ASLEEP = 0.1;
    /** The nozzle's mouth is the tier's trim from Tier II. */
    private static final int TRIM_FROM = 2;

    private final boolean soul;

    private ScorcherWorks(boolean soul) {
        this.soul = soul;
    }

    /** The family's line in {@link TowerWorks}. */
    static Map<TowerLook, WorkDesign> designs() {
        return Map.of(TowerLook.SCORCHER, new ScorcherWorks(false), TowerLook.SOULFIRE, new ScorcherWorks(true));
    }

    /** How far up the screen {@code heading} aims, 0 level or down to 1 straight up; a dragon's head never turns aside. */
    private static double northOf(double heading, boolean dragon) {
        return dragon ? 0 : Math.max(0, -Math.sin(heading));
    }

    /** The step of turning aside and shortening a nozzle aimed at {@code heading} is drawn in: 0 aimed level or down. */
    static int northStep(double heading, boolean dragon) {
        return (int) Math.round(northOf(heading, dragon) * (NORTH_STEPS - 1));
    }

    /** Where a nozzle aimed at {@code heading} is drawn turned: aside from straight up the screen, toward its side. */
    static double drawnHeading(double heading, boolean dragon) {
        double north = northOf(heading, dragon);
        return heading + NORTH_ASIDE * north * north * (Math.cos(heading) < 0 ? -1 : 1);
    }

    /**
     * The tank's measures at a tier, in cells, before the tier grows it: the footing's top, how thick its masses are,
     * how far the tier grows it, its belly's radius, its cap's height and how high the nozzle rides.
     */
    private record Tank(double z, double k, double g, double belly, double cap, double h) {

        static Tank of(int tier) {
            int tall = Math.min(tier, WorkPose.TIERS - 2);
            double z = WorkFooting.top(tier);
            double k = tier == WorkPose.TIERS - 1 ? 1.26 : 1;
            double belly = 0.21 * (1 + 0.05 * tall) * k;
            double cap = z + belly * 1.75;
            return new Tank(z, k, 1 + 0.08 * tall, belly, cap, cap + 0.14 * k);
        }

        /** A height on the work as the tier grows it. */
        double grown(double height) {
            return this.z + (height - this.z) * this.g;
        }
    }

    /** The nozzle's measures: how far out its tip lies and how far it drops there, shortened as it aims up. */
    private record Nozzle(double tip, double drop) {

        static Nozzle of(boolean longBarrel, int north) {
            double up = north / (double) (NORTH_STEPS - 1);
            return new Nozzle((longBarrel ? 0.6 : 0.47) * (1 - 0.3 * up), 0.06 * up);
        }

        double tipZ(Tank t) {
            return t.h - this.drop;
        }
    }

    /** How far out a dragon's mouth is: a longer snout with more reach. */
    private static double mouthOf(boolean longBarrel) {
        return 0.47 + (longBarrel ? 0.1 : 0);
    }

    /** Which step of the nozzle's turning aside the pose shows, and whether it pours, as one step. */
    @Override
    public int stepOf(TowerPose pose) {
        return pose.beat() * 2 + (pose.has(TowerCue.STREAMING) ? 1 : 0);
    }

    private static int northOf(WorkPose pose) {
        return pose.step() / 2;
    }

    private static boolean pouring(WorkPose pose) {
        return pose.step() % 2 == 1;
    }

    @Override
    public Work built(WorkPose pose) {
        Tank t = Tank.of(pose.tier());
        boolean dragon = pose.has(TowerCue.DRAGONS_BREATH);
        Being head = dragon ? this.dragon(pose, t) : this.nozzle(pose, t);
        return Work.of(this.body(pose, t), anchors(pose, t, dragon), WorkFooting.footprint(pose.tier()))
                .withHead(head, FACINGS);
    }

    /**
     * The one lamp lit now: the fire in a dragon's mouth; else the nozzle's tip while it pours white-hot and cools over
     * the reload, one colour a step; else the pilot's glow, flickering.
     */
    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        TowerPose live = tower.pose();
        Tank t = Tank.of(pose.tier());
        Color flame = this.flameOf(pose);
        boolean streaming = live.has(TowerCue.STREAMING);
        if (pose.has(TowerCue.DRAGONS_BREATH)) {
            double mouth = mouthOf(pose.has(TowerCue.LONG_BARREL));
            Lamp fire = Lamp.glow(mouth * t.g, 0, t.grown(t.h - 0.055), 0.22 * t.k,
                    strength(streaming ? BeingPainter.mix(flame, Color.WHITE, 0.5) : flame, MOUTH_STRENGTH)).carried();
            return WorkDress.of(List.of(), List.of(streaming ? fire.withFlame(Lamp.Flame.STEADY) : fire));
        }
        Nozzle n = Nozzle.of(pose.has(TowerCue.LONG_BARREL), northOf(pose));
        double tipZ = n.tipZ(t);
        int cooling = streaming ? 0 : coolingStep(live);
        if (cooling < COOLING_STEPS) {
            return WorkDress.of(List.of(), List.of(Lamp.glow(n.tip * t.g, 0, t.grown(tipZ), (0.2 - 0.03 * cooling) * t.k,
                    strength(COOLING[cooling], TIP_STRENGTH)).withFlame(Lamp.Flame.STEADY).carried()));
        }
        int flickered = (int) Math.round(PILOT_STRENGTH * (1 - FLICKER * flicker(tower)));
        return WorkDress.of(List.of(), List.of(Lamp.glow((n.tip + 0.04) * t.g, 0, t.grown(tipZ + 0.07), 0.14 * t.k,
                strength(flame, flickered)).carried()));
    }

    /** Which colour the tip has cooled to over the reload: 0 white-hot, {@link #COOLING_STEPS} back to iron. */
    private static int coolingStep(TowerPose live) {
        return live.reload() >= 1f ? COOLING_STEPS : Math.min(COOLING_STEPS - 1, (int) (live.reload() * COOLING_STEPS));
    }

    /** How far the pilot has flickered down now, 0..1, on the wall clock. */
    private static double flicker(TowerSpriteDraw tower) {
        double s = tower.lifeSeconds();
        return Math.abs(0.58 * Math.sin(s * 9) + 0.42 * Math.sin(s * 14.3));
    }

    /** The colour its flame burns: blue with Blue Flame, violet-white in Soulfire, else as its Burning pick tints it. */
    private Color flameOf(WorkPose pose) {
        if (pose.has(TowerCue.BLUE_FLAME)) {
            return BLUE_FLAME;
        }
        if (this.soul) {
            return SOUL_FLAME;
        }
        if (pose.has(TowerCue.HEATSTROKE)) {
            return HEATSTROKE_FLAME;
        }
        if (pose.has(TowerCue.THERMAL_SHOCK)) {
            return THERMAL_FLAME;
        }
        return pose.has(TowerCue.MELTDOWN) ? MELTDOWN_FLAME : FLAME;
    }

    private Color tankOf() {
        return this.soul ? SOUL_TANK : SCORCHER;
    }

    private Color metalOf() {
        return this.soul ? IRON : WorkFooting.BRASS;
    }

    /** The tank on its footing, swollen with its vents lit while it pours, and the sign of its Burning pick. */
    private Being body(WorkPose pose, Tank t) {
        BeingSketch body = new BeingSketch();
        Color tank = this.tankOf();
        Color metal = this.metalOf();
        WorkFooting.lay(body, pose.tier(), this.soul ? SOUL_INLAY : SCORCHER, this.soul ? SOUL_INLAY : SCORCHER);
        int work = body.count();
        double z = t.z;
        double k = t.k;
        double halo = pose.stance() == WorkPose.Stance.AWAKE ? HALO_AWAKE : HALO_ASLEEP;
        if (pose.great()) {
            for (int side = -1; side <= 1; side += 2) {
                body.ball(-0.06, 0.27 * side, z + 0.12, 0.125, BeingPainter.mix(tank, Color.BLACK, 0.12));
                body.lamp(-0.06, 0.27 * side, z + 0.235, 0.05, metal);
            }
        }
        double belly = t.belly * (pouring(pose) ? 1 + SWELL : 1);
        body.ball(0, 0, z + t.belly * 0.9, belly, tank);
        if (pouring(pose)) {
            for (int side = -1; side <= 1; side += 2) {
                body.lamp(0.08 * side, belly * 0.95, z + belly * 0.95, 0.03 * k, VENT);
            }
            body.halo(0, belly, z + belly, 0.25 * k, VENT_GLOW, 0.4);
        }
        double cap = t.cap;
        boolean thermal = pose.has(TowerCue.THERMAL_SHOCK);
        body.limb(0, 0, cap, 0.1 * k, 0, 0, cap + 0.03, 0.1 * k, thermal ? FROST : metal);
        if (pose.has(TowerCue.HEATSTROKE)) {
            for (int i = 0; i < 8; i++) {
                double a = Math.toRadians(45 * i + 10);
                body.limb(0.11 * k * Math.cos(a), 0.11 * k * Math.sin(a), cap + 0.01, 0.034 * k, 0.24 * k * Math.cos(a),
                        0.24 * k * Math.sin(a), cap + 0.03, 0.008, WorkFooting.GOLD);
            }
            body.halo(0, 0, cap, Math.min(0.3 * k, LampArt.MOST_REACH / 2), CROWN_GLOW, halo);
        }
        if (pose.has(TowerCue.MELTDOWN)) {
            body.flow(0, 0, z + t.belly * 0.8, t.belly * 1.02, 0, 0, z + t.belly * 0.93, t.belly * 1.01, MOLTEN);
            body.lamp(0.1, 0.3, z + 0.004, 0.1 * k, SLAG);
            body.lamp(0.1, 0.3, z + 0.006, 0.055 * k, SLAG_HOT);
            body.lamp(0.06, 0.2, z + 0.1, 0.03, SLAG_DRIP);
            body.halo(0.1, 0.3, z + 0.01, 0.24 * k, MOLTEN, halo);
        }
        if (thermal) {
            body.ball(-0.22 * k, 0.14, z + 0.13, 0.115 * k, FROST);
            body.lamp(-0.22 * k, 0.14, z + 0.25 * k, 0.045 * k, CANISTER_CAP);
            body.limb(-0.2 * k, 0.12, z + 0.2, 0.03, -0.08, 0.04, cap, 0.028, BeingPainter.mix(FROST, Color.WHITE, 0.3));
            body.halo(-0.22 * k, 0.14, z + 0.18, 0.24 * k, FROST, halo);
        }
        return body.grow(work, t.g, z).shadow(WorkFooting.UNSHADOWED).done();
    }

    /**
     * The turret and its nozzle along {@code +x}: a dark iron pipe to a brass mouth, or a flat fan with the Wide
     * Nozzle, shorter and dropping as it aims up the screen; the Soulfire's bead on the turret.
     */
    private Being nozzle(WorkPose pose, Tank t) {
        BeingSketch head = new BeingSketch();
        double k = t.k;
        double h = t.h;
        Color metal = pose.tier() >= TRIM_FROM ? WorkFooting.trim(pose.tier()) : this.metalOf();
        Nozzle n = Nozzle.of(pose.has(TowerCue.LONG_BARREL), northOf(pose));
        double tip = n.tip;
        double hm = h - n.drop * (tip - 0.17) / tip;
        double hf = h - n.drop * (tip - 0.07) / tip;
        head.ball(-0.02, 0, h - 0.03, 0.1 * k, IRON);
        head.limb(0.04, 0, h, 0.075 * k, tip - 0.17, 0, hm, 0.058 * k, IRON_DARK);
        if (pose.has(TowerCue.WIDE_NOZZLE)) {
            head.limb(tip - 0.17, 0, hm, 0.058 * k, tip - 0.07, 0, hf, 0.07 * k, metal);
            head.plate(tip - 0.04, 0, hf, new double[] {0.07, 0, 0}, new double[] {0, 0.16 * k, 0}, 0.4, metal,
                    BeingPainter.mix(metal, Color.BLACK, 0.3));
        } else {
            head.limb(tip - 0.17, 0, hm, 0.058 * k, tip - 0.07, 0, hf, 0.092 * k, metal);
        }
        if (this.soul) {
            head.lamp(-0.02, 0, h + 0.13 * k, 0.04, this.flameOf(pose));
        }
        double ht = n.tipZ(t);
        if (pouring(pose)) {
            head.lamp(tip, 0, ht + 0.005, 0.046 * k, Color.WHITE);
        } else if (pose.stance() == WorkPose.Stance.ASLEEP) {
            head.lamp(tip + 0.03, 0, ht + 0.03, 0.022 * k, SLEEPING_PILOT);
        } else {
            // The pilot stands upright off the lip, so it reads as a flame whichever way the nozzle turns.
            Color flame = this.flameOf(pose);
            head.flow(tip + 0.03, 0, ht + 0.03, 0.03 * k, tip + 0.035, 0, ht + 0.15 * k, 0.004, flame);
            head.flow(tip + 0.03, 0, ht + 0.035, 0.015 * k, tip + 0.032, 0, ht + 0.09 * k, 0.003,
                    BeingPainter.mix(flame, Color.WHITE, 0.6));
        }
        return head.grow(0, t.g, t.z).shadow(WorkFooting.UNSHADOWED).done();
    }

    /** A dragon's head along {@code +x}: horns, lit eyes, the fire in its mouth, a jaw that opens as it pours. */
    private Being dragon(WorkPose pose, Tank t) {
        BeingSketch head = new BeingSketch();
        double k = t.k;
        double h = t.h;
        boolean pouring = pouring(pose);
        Color flame = this.flameOf(pose);
        Color hide = BeingPainter.mix(this.tankOf(), DRAGON_HIDE, 0.45);
        Color eyes = pouring ? BeingPainter.mix(flame, Color.WHITE, 0.6) : flame;
        double snout = mouthOf(pose.has(TowerCue.LONG_BARREL)) - 0.47;
        head.limb(-0.04, 0, h + 0.02, 0.17 * k, 0.36 + snout, 0, h - 0.02, 0.115 * k, hide);
        head.limb(0.22, 0, h - 0.1, 0.08 * k, 0.4 + snout, 0, h - 0.11 - (pouring ? 0.06 : 0), 0.06 * k,
                BeingPainter.mix(hide, Color.BLACK, 0.22));
        for (int side = -1; side <= 1; side += 2) {
            head.limb(-0.08, 0.1 * side * k, h + 0.12, 0.05 * k, -0.32, 0.18 * side * k, h + 0.28, 0.01, HORN);
            if (pose.great()) {
                head.limb(-0.1, 0.12 * side * k, h + 0.02, 0.035, -0.28, 0.24 * side, h + 0.08, 0.01, HORN);
            }
            head.lamp(0.15, 0.11 * side * k, h + 0.1, 0.036 * k * (pouring ? 1.2 : 1), eyes);
        }
        head.lamp(0.47 + snout, 0, h - 0.055, 0.046 * k, flame);
        return head.grow(0, t.g, t.z).shadow(WorkFooting.UNSHADOWED).done();
    }

    private static WorkAnchors anchors(WorkPose pose, Tank t, boolean dragon) {
        double along;
        double high;
        if (dragon) {
            along = mouthOf(pose.has(TowerCue.LONG_BARREL));
            high = t.h - 0.055;
        } else {
            Nozzle n = Nozzle.of(pose.has(TowerCue.LONG_BARREL), northOf(pose));
            along = n.tip;
            high = n.tipZ(t);
        }
        return WorkAnchors.topped(t.grown(t.h + 0.1 * t.k)).withMuzzle(along * t.g, t.grown(high), t.grown(t.h));
    }

    private static Color strength(Color colour, int alpha) {
        return new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), alpha);
    }
}
