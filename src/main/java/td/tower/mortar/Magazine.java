package td.tower.mortar;

import td.util.RandomSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The shells a Mortar has ready, front first: the front one is the one loading. It holds those one firing loads and a
 * few queued behind them. Firing takes shells off the front and draws new ones at the back; a shell of a kind the tower
 * no longer owns leaves, and the ones behind move up.
 *
 * @param lastFired the shell fired last, right in front of the front one; empty before the first firing
 */
public record Magazine(List<ShellKind> shells, Optional<ShellKind> lastFired) {

    /** How many shells it holds behind those one firing loads. */
    public static final int QUEUED = 5;

    private static final Magazine OPENER = new Magazine(List.of(ShellKind.NORMAL, ShellKind.NORMAL, ShellKind.HEAVY,
            ShellKind.NORMAL, ShellKind.NORMAL, ShellKind.NORMAL));

    public Magazine {
        shells = List.copyOf(shells);
    }

    /** {@code shells}, none fired before them. */
    public Magazine(List<ShellKind> shells) {
        this(shells, Optional.empty());
    }

    /** How many shells a magazine holds when one firing loads {@code loading} of them. */
    public static int capacityFor(int loading) {
        return loading + QUEUED;
    }

    /** What a new Mortar has loaded, the same for every one: as many as a magazine that loads one shell holds. */
    public static Magazine opener() {
        return OPENER;
    }

    /** A magazine of {@code capacity} shells drawn from {@code spec}, front to back, as one that has fired long holds. */
    public static Magazine drawn(MagazineSpec spec, int capacity, RandomSource random) {
        return filled(new ArrayList<>(), Optional.empty(), spec, capacity, random);
    }

    /** The front shell, the one loading. */
    public ShellKind front() {
        return this.shells.getFirst();
    }

    /** The {@code count} front shells, as many as it holds. */
    public List<ShellKind> front(int count) {
        return this.shells.subList(0, Math.min(count, this.shells.size()));
    }

    /** Its shells, front first, each with the payload right in front of it that a Normal carries with Coated Shells. */
    public List<HeldShell> held() {
        List<HeldShell> held = new ArrayList<>();
        Optional<ShellKind> inFront = this.lastFired;
        for (ShellKind kind : this.shells) {
            held.add(HeldShell.behind(kind, inFront));
            inFront = Optional.of(kind);
        }
        return List.copyOf(held);
    }

    /** Its shells with the {@code count} front ones fired and the back filled again to {@code capacity}. */
    public Magazine fired(int count, MagazineSpec spec, int capacity, RandomSource random) {
        int firing = Math.min(count, this.shells.size());
        List<ShellKind> left = new ArrayList<>(
                this.shells.subList(firing, Math.min(this.shells.size(), firing + capacity)));
        Optional<ShellKind> last = firing == 0 ? this.lastFired : Optional.of(this.shells.get(firing - 1));
        return filled(left, last, spec, capacity, random);
    }

    /**
     * Its shells with those {@code spec} no longer owns taken out, cut or filled at the back to {@code capacity}; itself
     * when nothing changes.
     */
    public Magazine keptTo(MagazineSpec spec, int capacity, RandomSource random) {
        if (this.shells.size() == capacity && this.shells.stream().allMatch(spec::owns)
                && this.lastFired.stream().allMatch(spec::owns)) {
            return this;
        }
        List<ShellKind> left = new ArrayList<>(this.shells.stream().filter(spec::owns).limit(capacity).toList());
        return filled(left, this.lastFired.filter(spec::owns), spec, capacity, random);
    }

    /** {@code left} drawn full at the back: a Heavy behind a Heavy fuses with it into a Nuke when Heavies fuse. */
    private static Magazine filled(List<ShellKind> left, Optional<ShellKind> lastFired, MagazineSpec spec,
            int capacity, RandomSource random) {
        while (left.size() < capacity) {
            Optional<ShellKind> inFront = left.isEmpty() ? Optional.empty() : Optional.of(left.getLast());
            ShellKind drawn = spec.draw(inFront, random);
            if (spec.fuses() && drawn == ShellKind.HEAVY && inFront.filter(kind -> kind == ShellKind.HEAVY).isPresent()) {
                left.set(left.size() - 1, ShellKind.NUKE);
            } else {
                left.add(drawn);
            }
        }
        return new Magazine(left, lastFired);
    }
}
