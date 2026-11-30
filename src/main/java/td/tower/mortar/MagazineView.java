package td.tower.mortar;

import td.tower.DrawnShares;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A Mortar's magazine as its pane shows it: the shells in the order it sends them, each with the payload it carries,
 * the Normals a volley sneaks in among them; how many front ones the next firing sends; and the share of its shots
 * each kind it can draw comes to, in the kinds' order, and what each of those kinds does, a Normal also as it carries
 * each payload.
 *
 * @param sent how many shells the magazine has fired since the tower was built: a firing raises it, no other change does
 */
public record MagazineView(List<LinedUpShell> shells, int loading, long sent, Map<ShellKind, Float> chances,
                           List<ShellProfile> profiles) {

    public MagazineView {
        shells = List.copyOf(shells);
        chances = DrawnShares.of(ShellKind.class, chances);
        profiles = List.copyOf(profiles);
    }

    /** {@code shells}, the next firing sending {@code loading} front ones, of a magazine that has fired none yet. */
    public static MagazineView of(List<LinedUpShell> shells, int loading, Map<ShellKind, Float> chances,
            List<ShellProfile> profiles) {
        return new MagazineView(shells, loading, 0, chances, profiles);
    }

    /** Itself, of a magazine that has fired {@code count} shells. */
    public MagazineView withSent(long count) {
        return new MagazineView(this.shells, this.loading, count, this.chances, this.profiles);
    }

    /** What {@code shell} does, with the payload it carries; empty for a kind it no longer loads. */
    public Optional<ShellProfile> profileOf(HeldShell shell) {
        return this.profiles.stream()
                .filter(profile -> profile.kind() == shell.kind() && profile.carried().equals(shell.carried()))
                .findFirst();
    }
}
