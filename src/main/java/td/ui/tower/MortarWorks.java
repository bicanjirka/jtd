package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.paint.TowerLooks;
import td.ui.render.LoadedShell;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The Mortar's work, cut in flat faces: a steep, stout barrel of dark iron with a hoop and a wide mouth of the tower's
 * copper, or three slimmer ones standing as its volley loads them ({@link MortarBattery}), blunt steel teeth round each
 * mouth from Tier I and a second ring of them in the hoop's place at Tier IV. What stands under it ({@link MortarBody}) is its body,
 * kept in a few steps of its squat and of the pump as it cocks ({@link MortarPump}); the barrels are a head of
 * {@link #FACINGS} turns, slid down as the body squats. The top of each shell loaded lies over the barrel it is in as a
 * mark. Between waves the barrel stands straight up, and the ring of teeth at its mouth turns now and then
 * ({@link MortarGear}). Nothing on it glows but a Nuke in its barrel, and a lamp on its hip while a tier waits to be bought.
 */
final class MortarWorks implements WorkDesign {

    /** The barrel turns in this many steps. */
    static final int FACINGS = 32;

    static final Color GUN = new Color(0x4a5164);
    static final Color STEEL = new Color(0x828da2);
    static final Color BORE = new Color(0x15161a);
    private static final Color COPPER = BeingPainter.mix(TowerLooks.color(TowerLook.MORTAR), Color.WHITE, 0.06);
    /** The second ring of teeth is darker, so the barrel parts from it and from the first. */
    private static final Color STEEL_BEHIND = new Color(0x667085);
    private static final Color STEEL_EDGE = new Color(0x525b6e);
    private static final Color CALL = WorkFooting.GOLD;
    /** The lamp on its hip that calls for a tier: how far it lies to the side the crate leaves free and to the front, and how far it reaches, in cells. */
    private static final double CALL_ASIDE = 0.17;
    private static final double CALL_OUT = 0.12;
    private static final double CALL_REACH = 0.2;
    /** A loaded Nuke's glow in the bore: its colour carries how strong it burns, as its alpha. */
    private static final Color NUKE_GLOW = new Color(0xc8, 0xf0, 0x4a, 210);
    private static final double NUKE_REACH = 0.24;

    /** A shell's top as a share of its barrel's width, and how far it stands out of the bore, in cells. */
    static final double SHELL_TOP = 0.58;
    private static final double SHELL_OUT = 0.016;
    /** What a barrel wears, as shares of its width: its hoop, its lip, the bore in it, the plate its teeth stand on, their reach. */
    private static final double HOOP = 1.16;
    private static final double LIP = 1.2;
    private static final double BORE_WIDE = 0.9;
    private static final double COLLAR = 1.36;
    private static final double TEETH_OUT = 1.64;
    private static final int TEETH = 8;

    private final WorkMarks<TopKey> tops = new WorkMarks<>();

    /** A shell's top as it is kept: the barrel of the battery it lies in, and its kind. */
    private record TopKey(MortarStrider strider, MortarBattery battery, int barrel, LoadedShell kind) {

        WorkMark built() {
            MortarBattery.Barrel in = this.battery.barrels(this.strider).get(this.barrel);
            BeingSketch top = new BeingSketch();
            MortarShells.top(top, this.kind, new BeingPoint(in.mouth().x() + 0.004, in.mouth().y(),
                    in.mouth().z() + SHELL_OUT), in.wide() * SHELL_TOP);
            return WorkMark.over(WorkFooting.finished(top));
        }
    }

    /** The Mortar's line in {@link TowerWorks}. */
    static Map<TowerLook, WorkDesign> designs() {
        return Map.of(TowerLook.MORTAR, new MortarWorks());
    }

    /** The Strider {@code pose} stands as. */
    private static MortarStrider striderOf(WorkPose pose) {
        return MortarStrider.of(pose.tier(), pose.has(TowerCue.LONG_BARREL));
    }

    /** {@code s} as its barrel stands on it in {@code pose}: asleep, straight up. */
    private static MortarStrider barrelOn(MortarStrider s, WorkPose pose) {
        return pose.stance() == WorkPose.Stance.ASLEEP ? s.upright() : s;
    }

    /**
     * How far its barrel stands off its place as it tips between straight up and its lean, in cells along the aim: the
     * mouths of both stances are in one place where the one takes over from the other.
     */
    private static double tipped(WorkPose pose, MortarStrider s, float wake) {
        return s.mouthX() * (pose.stance() == WorkPose.Stance.ASLEEP ? wake : wake - 1);
    }

    /** It tips over, so its two stances are never seen at once. */
    @Override
    public boolean fadesBetweenStances() {
        return false;
    }

    @Override
    public Work built(WorkPose pose) {
        MortarStrider s = striderOf(pose);
        Work work = Work.of(MortarBody.standing(pose, s), anchors(s), WorkFooting.footprint(pose.tier()))
                .withHead(head(pose, barrelOn(s, pose)), FACINGS)
                .withLamps(List.of(Lamp.call(CALL_ASIDE * s.grown() * s.k(), CALL_OUT * s.grown() * s.k(), s.hip(),
                        CALL_REACH * s.k(), CALL)));
        return pose.has(TowerCue.QUICK_LOAD) ? work.withFront(MortarBody.shellCase(pose, s)) : work;
    }

    private static WorkAnchors anchors(MortarStrider s) {
        return WorkAnchors.topped(s.mouthZ() + s.wide() * 0.5)
                .withMuzzle(s.mouthX(), s.mouthZ(), s.baseZ())
                .withRecoil(s.slideBack());
    }

    @Override
    public int stepOf(TowerPose pose) {
        return MortarPump.of(pose).step() + pose.beat() * MortarPump.STEPS;
    }

    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        TowerPose live = tower.pose();
        MortarStrider s = barrelOn(striderOf(pose), pose);
        MortarBattery battery = MortarBattery.of(pose);
        List<MortarBattery.Barrel> barrels = battery.barrels(s);
        List<LoadedShell> load = live.load();
        int in = Math.min(battery.loadedAt(live.reload()), load.size());
        List<WorkMark> on = new ArrayList<>(in);
        List<Lamp> lamps = work.lamps();
        for (int i = 0; i < in; i++) {
            LoadedShell kind = load.get(load.size() - 1 - i);
            on.add(this.tops.of(new TopKey(s, battery, i, kind), TopKey::built));
            if (kind == LoadedShell.NUKE) {
                BeingPoint mouth = barrels.get(i).mouth();
                lamps = List.of(Lamp.glow(mouth.x(), mouth.y(), mouth.z() + 0.02, NUKE_REACH * s.k(), NUKE_GLOW)
                        .withFlame(Lamp.Flame.STEADY).carried());
            }
        }
        double sink = MortarBody.HIP_DROP * MortarPump.of(live).squat() + s.slideDown() * live.recoil();
        return WorkDress.of(on, lamps).withSink(sink).withShake(tipped(pose, striderOf(pose), tower.life().wake()), 0);
    }

    /** The barrels along {@code +x}, leaning steeply up from the hip, each laid from its breech to its mouth. */
    private static Being head(WorkPose pose, MortarStrider s) {
        BeingSketch head = new BeingSketch();
        for (MortarBattery.Barrel barrel : MortarBattery.of(pose).barrels(s)) {
            double r = barrel.wide();
            length(head, barrel, 0, pose.great() ? 0.2 : 0.28, r * 1.05, GUN);
            if (pose.great()) {
                teeth(head, barrel, 0.2, 0.28, 0, STEEL_BEHIND);
            } else {
                length(head, barrel, 0.28, 0.42, r * HOOP, COPPER);
            }
            length(head, barrel, pose.great() ? 0.28 : 0.42, 0.86, r, GUN);
            if (pose.tier() > 0) {
                teeth(head, barrel, 0.83, 0.9, pose.step() / MortarPump.STEPS / (double) MortarGear.STEPS, STEEL);
            }
            length(head, barrel, 0.9, 1, r * LIP, COPPER);
            WorkCut.cap(head, barrel.breech(), barrel.mouth(), r * LIP, 0.004, WorkCut.GREAT_SIDES, COPPER);
            WorkCut.cap(head, barrel.breech(), barrel.mouth(), r * BORE_WIDE, 0.012, WorkCut.GREAT_SIDES, BORE);
        }
        return WorkFooting.finished(head);
    }

    /** A length of {@code barrel} between two shares of the way to its mouth, {@code r} wide. */
    private static void length(BeingSketch head, MortarBattery.Barrel barrel, double from, double to, double r, Color color) {
        WorkCut.bar(head, barrel.at(from), r, barrel.at(to), r, WorkCut.GREAT_SIDES, color);
    }

    /**
     * A steel plate with a ring of blunt teeth between two shares of the way to {@code barrel}'s mouth, turned {@code turn}
     * of the way from one tooth to the next.
     */
    private static void teeth(BeingSketch head, MortarBattery.Barrel barrel, double from, double to,
                              double turn, Color steel) {
        double r = barrel.wide();
        WorkCut.toothed(head, barrel.at(from), barrel.at(to), r * 0.9, r * COLLAR, r * TEETH_OUT, TEETH, turn, steel,
                STEEL_EDGE);
    }
}
