package td.ui.tower;

import td.ui.render.LanternPane;
import td.ui.render.LoadedShell;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * What one kept picture of a tower's work shows, and nothing more: its look, its tier, whether it sleeps, the cues it
 * bought, the step of a motion its family draws in steps, its stock and panes. What changes
 * from frame to frame (recoil, a flash, how awake it is between the two stances, a shake, a cue that comes and goes
 * with the fight) is left out, so it never makes a picture: it is a placement, a stamp or a lamp's colour.
 *
 * @param step which step of a motion its family draws in steps, 0 at rest
 */
public record WorkPose(TowerLook look, int tier, Stance stance, Set<TowerCue> cues, int step, List<LoadedShell> stock,
                       List<LanternPane> panes) {

    /** The tiers a work is drawn at: Tier 0 to Tier IV. */
    static final int TIERS = 5;

    /** The cues that come and go with the fight: drawn over the kept pictures, never into them. */
    private static final Set<TowerCue> TOGGLING = Set.of(TowerCue.SINGLES_OUT, TowerCue.CAPTIVE_STIRS,
            TowerCue.RELEASE_READY, TowerCue.ALARM_RINGING, TowerCue.STREAMING, TowerCue.NUKE_LOADED,
            TowerCue.FRENZY);

    /** Asleep between waves, awake while one runs. */
    public enum Stance {
        ASLEEP,
        AWAKE
    }

    public WorkPose {
        cues = Set.copyOf(cues);
        stock = List.copyOf(stock);
        panes = List.copyOf(panes);
    }

    /** {@code tower}'s work in the stance it is nearer, as {@code design} keeps its pictures. */
    static WorkPose of(TowerSpriteDraw tower, WorkDesign design) {
        return of(tower.look(), tower.tier(), tower.pose(), stanceOf(tower), design);
    }

    /** The stance {@code tower} is nearer, whose pictures it is painted in. */
    static Stance stanceOf(TowerSpriteDraw tower) {
        return tower.life().wake() < 0.5f ? Stance.ASLEEP : Stance.AWAKE;
    }

    /** {@code look} at {@code tier} in {@code pose} and {@code stance}, as {@code design} keeps its pictures. */
    static WorkPose of(TowerLook look, int tier, TowerPose pose, Stance stance, WorkDesign design) {
        return new WorkPose(look, Math.clamp(tier, 0, TIERS - 1), stance, bought(pose.cues()), design.stepOf(pose),
                pose.stock(), pose.panes());
    }

    /** This pose in {@code other} stance. */
    WorkPose in(Stance other) {
        return new WorkPose(this.look, this.tier, other, this.cues, this.step, this.stock, this.panes);
    }

    /** This pose without {@code cue}. */
    WorkPose without(TowerCue cue) {
        Set<TowerCue> others = new HashSet<>(this.cues);
        others.remove(cue);
        return new WorkPose(this.look, this.tier, this.stance, others, this.step, this.stock, this.panes);
    }

    boolean has(TowerCue cue) {
        return this.cues.contains(cue);
    }

    /** The tier as far as it adds height: Tier IV stands no taller than Tier III. */
    int tall() {
        return Math.min(this.tier, TIERS - 2);
    }

    /** Tier IV: no taller, thicker. */
    boolean great() {
        return this.tier == TIERS - 1;
    }

    private static Set<TowerCue> bought(Set<TowerCue> cues) {
        if (Collections.disjoint(cues, TOGGLING)) {
            return cues;
        }
        List<TowerCue> bought = new ArrayList<>(cues.size());
        for (TowerCue cue : cues) {
            if (!TOGGLING.contains(cue)) {
                bought.add(cue);
            }
        }
        return Set.copyOf(bought);
    }
}
