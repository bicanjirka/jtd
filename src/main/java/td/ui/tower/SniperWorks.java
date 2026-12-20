package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.paint.TowerLooks;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The Sniper's work: a long rifle on a tripod ({@link RifleCut}), green where the eye goes to. The tripod is its body;
 * the rifle is a head of {@link #FACINGS} turns, its nose hanging while it sleeps. A thick barrel fires Heavy Rounds, a
 * ribbon round the barrel is Killing Spree's. The box of rounds that leads up to a Fourth Shot, an executioner's notches
 * on the stock, the bands a Grudge fills on the thick barrel and the red light of a scope that singles an enemy out lie
 * over it as marks. A foot of its tripod calls for a tier that waits; nothing else on it glows.
 */
final class SniperWorks implements WorkDesign {

    /** The rifle turns in this many steps. */
    static final int FACINGS = 64;
    /** An executioner's notches on the stock stop at this many. */
    static final int MOST_NOTCHES = 5;
    /** A full Grudge fills this many bands on the barrel. */
    static final int MOST_BANDS = 5;
    /** Asleep it looks round slowly, so it turns in finer steps, which the eye does not tell apart. */
    private static final int FACINGS_ASLEEP = 256;

    private static final Color NOTCH = new Color(0xc02828);
    /** Brighter than a notch, since it lies on dark steel. */
    private static final Color BAND = new Color(0xe03c32);
    private static final Color SINGLED_OUT = new Color(0xff4038);
    private static final double SINGLED_OUT_REACH = 0.22;
    private static final double CALL_REACH = 0.2;
    private static final Color RIBBON = BeingPainter.mix(TowerLooks.color(TowerLook.SNIPER), Color.WHITE, 0.6);
    private static final Color SASH = new Color(0xa02833);
    private static final Color FRENZY = new Color(0xff4a3a);
    /**
     * A frenzied ribbon whips through this many places, this many a second, up to this far out from where it
     * lies: never inward, where its tails would cross the barrel.
     */
    private static final int WHIPS = 8;
    private static final double WHIP_RATE = 12;
    private static final double WHIP = 0.07;
    /** A frenzied ribbon streams this many times as long. */
    private static final double STREAMING = 1.35;
    /** A Sniper jammed this hard has a dark scope. */
    private static final float JAMMED = 0.5f;
    /** A shot that is the Fourth throws the head back this many times as far. */
    private static final double FOURTH_KICK = 2;
    /** Its box slides this far out over the first part of the reload after it, and back in over the rest, in cells. */
    private static final double BOX_OUT = 0.1;
    private static final double BOX_OUT_BY = 0.35;
    private static final double BOX_IN_BY = 0.8;
    /** Frenzy shakes the head this far along and across the barrel, in cells, on the wall clock. */
    private static final double SHAKE_ALONG = 0.025;
    private static final double SHAKE_ACROSS = 0.02;
    private static final double SHAKE_ALONG_RATE = 41;
    private static final double SHAKE_ACROSS_RATE = 33;

    private final WorkMarks<MarkKey> marks = new WorkMarks<>();

    private enum MarkKind {
        LIT_SCOPE,
        MAGAZINE,
        NOTCHES,
        BANDS,
        RIBBON,
        SASH,
        FRENZIED_RIBBON
    }

    /** A mark as it is kept: its kind, the rifle it lies on, and its variant (a count, a place it whips through). */
    private record MarkKey(MarkKind kind, RifleCut rifle, int variant) {

        WorkMark built() {
            return switch (this.kind) {
                case LIT_SCOPE -> WorkMark.over(this.rifle.lit(SINGLED_OUT));
                case MAGAZINE -> new WorkMark(this.rifle.magazine(), WorkMark.Layer.BEHIND, 0, 0, 0);
                case NOTCHES -> WorkMark.over(this.rifle.notches(this.variant, NOTCH));
                case BANDS -> WorkMark.over(this.rifle.bands(this.variant, BAND));
                case RIBBON -> WorkMark.over(this.rifle.ribbon(0, 0, 1, RIBBON));
                case SASH -> WorkMark.over(this.rifle.ribbon(0, 0, 1, SASH));
                case FRENZIED_RIBBON -> WorkMark.over(this.rifle.ribbon(whip(this.variant), whip(this.variant + 1),
                        STREAMING, FRENZY));
            };
        }
    }

    private static double whip(int place) {
        return WHIP * (1 + Math.sin(2 * Math.PI * place / WHIPS)) / 2;
    }

    /** The Sniper's line in {@link TowerWorks}. */
    static Map<TowerLook, WorkDesign> designs() {
        return Map.of(TowerLook.SNIPER, new SniperWorks());
    }

    @Override
    public Work built(WorkPose pose) {
        RifleCut cut = RifleCut.of(pose);
        BeingPoint foot = cut.leftFoot();
        return Work.of(cut.stand(), cut.anchors(), WorkFooting.footprint(pose.tier()))
                .withHead(cut.rifle(), pose.stance() == WorkPose.Stance.ASLEEP ? FACINGS_ASLEEP : FACINGS)
                .withLamps(List.of(Lamp.call(foot.x(), foot.y(), foot.z(), CALL_REACH * cut.k(), WorkFooting.GOLD)));
    }

    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        TowerPose live = tower.pose();
        RifleCut rifle = RifleCut.of(pose);
        boolean frenzy = live.has(TowerCue.FRENZY);
        double s = tower.lifeSeconds();
        List<WorkMark> on = new ArrayList<>(4);
        if (pose.has(TowerCue.MAGAZINE)) {
            on.add(slid(this.mark(MarkKind.MAGAZINE, rifle, 0), boxOut(live), tower.headingRadians()));
        }
        if (pose.has(TowerCue.RIBBON)) {
            MarkKind ribbon = frenzy ? MarkKind.FRENZIED_RIBBON
                    : pose.has(TowerCue.EXECUTIONER) ? MarkKind.SASH : MarkKind.RIBBON;
            on.add(this.mark(ribbon, rifle, frenzy ? Math.floorMod((int) (s * WHIP_RATE), WHIPS) : 0));
        }
        if (live.tally() > 0) {
            on.add(this.mark(pose.has(TowerCue.EXECUTIONER) ? MarkKind.NOTCHES : MarkKind.BANDS, rifle, live.tally()));
        }
        List<Lamp> lamps = work.lamps();
        if (singlesOut(live) && tower.life().drained() < JAMMED && !tower.life().blinded()) {
            on.add(this.mark(MarkKind.LIT_SCOPE, rifle, 0));
            BeingPoint lens = rifle.lens();
            lamps = List.of(work.lamps().getFirst(), Lamp.glow(lens.x(), lens.y(), lens.z(), SINGLED_OUT_REACH * rifle.k(), SINGLED_OUT)
                    .withFlame(Lamp.Flame.STEADY).carried());
        }
        double kick = afterTheFourth(live) ? FOURTH_KICK : 1;
        return WorkDress.of(on, lamps).withKick(kick).withShake(
                frenzy ? SHAKE_ALONG * Math.sin(s * SHAKE_ALONG_RATE) : 0,
                frenzy ? SHAKE_ACROSS * Math.cos(s * SHAKE_ACROSS_RATE) : 0);
    }

    private static boolean singlesOut(TowerPose live) {
        return live.has(TowerCue.EXECUTABLE) || live.has(TowerCue.HEADHUNTER);
    }

    private static boolean afterTheFourth(TowerPose live) {
        return live.has(TowerCue.MAGAZINE) && live.beat() == 0 && live.reload() < 1f;
    }

    /** How far its box stands out of the rifle, in cells: it is changed while the rifle reloads after the Fourth Shot. */
    private static double boxOut(TowerPose live) {
        if (!afterTheFourth(live)) {
            return 0;
        }
        double r = live.reload();
        double out = r < BOX_OUT_BY ? r / BOX_OUT_BY : 1 - (r - BOX_OUT_BY) / (BOX_IN_BY - BOX_OUT_BY);
        return BOX_OUT * Math.clamp(out, 0, 1);
    }

    /** {@code mark} slid {@code out} to the left of a rifle that points {@code heading}. */
    private static WorkMark slid(WorkMark mark, double out, double heading) {
        return out == 0 ? mark : new WorkMark(mark.being(), mark.layer(), out * Math.sin(heading), -out * Math.cos(heading), 0);
    }

    private WorkMark mark(MarkKind kind, RifleCut rifle, int variant) {
        return this.marks.of(new MarkKey(kind, rifle, variant), MarkKey::built);
    }
}
