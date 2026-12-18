package td.tower.mortar;

import td.path.Vec2;
import td.projectile.ShellLook;

/**
 * Where a blast just went off, for the detonation the board draws: its full-damage {@code core}, its {@code edge},
 * what a Heavy's pick added to it ({@link HeavyRider#NONE} for every other shell), and whether it is the aftershock of
 * a shell that landed there before.
 */
public record BlastMark(Vec2 at, float core, float edge, int startedAtTick, ShellLook look, HeavyRider rider,
                        boolean aftershock) {

    /** A blast of {@code look} with nothing a Heavy's pick adds. */
    public static BlastMark of(Vec2 at, float core, float edge, int startedAtTick, ShellLook look) {
        return new BlastMark(at, core, edge, startedAtTick, look, HeavyRider.NONE, false);
    }

    /** The same blast as {@code added} marks it. */
    public BlastMark withRider(HeavyRider added) {
        return new BlastMark(this.at, this.core, this.edge, this.startedAtTick, this.look, added, this.aftershock);
    }

    /** The same blast as the ground's aftershock. */
    public BlastMark asAftershock() {
        return new BlastMark(this.at, this.core, this.edge, this.startedAtTick, this.look, this.rider, true);
    }
}
