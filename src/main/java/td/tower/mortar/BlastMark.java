package td.tower.mortar;

import td.path.Vec2;
import td.projectile.ShellLook;

import java.util.Optional;

/**
 * Where a blast just went off, for the detonation the board draws: its full-damage {@code core}, its {@code edge},
 * what a Heavy's pick added to it ({@link HeavyRider#NONE} for every other shell), and the tremor it is part of, for a
 * shell whose ground bursts again and for that aftershock.
 */
public record BlastMark(Vec2 at, float core, float edge, int startedAtTick, ShellLook look, HeavyRider rider,
                        Optional<Tremor> tremor) {

    /** A blast of {@code look} with nothing a Heavy's pick adds. */
    public static BlastMark of(Vec2 at, float core, float edge, int startedAtTick, ShellLook look) {
        return new BlastMark(at, core, edge, startedAtTick, look, HeavyRider.NONE, Optional.empty());
    }

    /** The same blast as {@code added} marks it. */
    public BlastMark withRider(HeavyRider added) {
        return new BlastMark(this.at, this.core, this.edge, this.startedAtTick, this.look, added, this.tremor);
    }

    /** The same blast as one of the two {@code shaking} joins. */
    public BlastMark inTremor(Tremor shaking) {
        return new BlastMark(this.at, this.core, this.edge, this.startedAtTick, this.look, this.rider, Optional.of(shaking));
    }

    /** Whether this is the ground bursting again, not a shell landing. */
    public boolean isAftershock() {
        return this.tremor.isPresent() && this.tremor.get().burstsAtTick() == this.startedAtTick;
    }

    /** A shell landing at {@code landedAtTick} and the ground there due to burst again at {@code burstsAtTick}. */
    public record Tremor(int landedAtTick, int burstsAtTick) {
    }
}
