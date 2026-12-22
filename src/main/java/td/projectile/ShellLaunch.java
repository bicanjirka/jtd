package td.projectile;

/** Where a shell starts, for how it is drawn: out of one of its tower's barrels, or let go from above. */
public sealed interface ShellLaunch permits ShellLaunch.Barrel, ShellLaunch.FromAbove {

    /** Out of its tower's barrel {@code n}, counted in the order they fire. */
    static ShellLaunch barrel(int n) {
        return new Barrel(n);
    }

    /** Let go by a plane over its start, so it falls rather than being lobbed. */
    static ShellLaunch fromAbove() {
        return new FromAbove();
    }

    /** Out of its tower's barrel {@code n}, counted in the order they fire. */
    record Barrel(int n) implements ShellLaunch {
    }

    /** Let go by a plane over its start. */
    record FromAbove() implements ShellLaunch {
    }
}
