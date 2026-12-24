package td.tower.mortar;

import td.projectile.ShellLook;
import td.tower.TowerStats;

import java.util.Optional;

/**
 * What a Mortar fired: the kind of shell, the payload it carries, the stats it lands with however the Mortar changes
 * meanwhile, and who sent it, which says whether it charges an Air Strike.
 */
record FiredShell(ShellKind kind, Optional<ShellKind> carried, TowerStats stats, Source source) {

    /** Who sent a shell. A Flare's call answers from the same source, so a strike never pays for itself. */
    enum Source {
        /** The Mortar's own guns. */
        FIRED,
        /** An Air Strike. */
        STRUCK
    }

    /** {@code held} fired at the Mortar's own aim, at {@code stats}. */
    static FiredShell aimed(HeldShell held, TowerStats stats) {
        return new FiredShell(held.kind(), held.carried(), stats, Source.FIRED);
    }

    /** A Normal called onto a Flare that {@code source} sent, at {@code stats}. */
    static FiredShell called(TowerStats stats, Source source) {
        return new FiredShell(ShellKind.NORMAL, Optional.empty(), stats, source);
    }

    /** {@code held} dropped by an Air Strike, at {@code stats}. */
    static FiredShell struck(HeldShell held, TowerStats stats) {
        return new FiredShell(held.kind(), held.carried(), stats, Source.STRUCK);
    }

    /** Whether, landing on an enemy, it charges an Air Strike. */
    boolean charges() {
        return this.source == Source.FIRED;
    }

    /** How it goes off: a Normal that carries a payload goes off as that payload, at its own blast. */
    ShellLook blastLook() {
        return this.carried.map(ShellKind::look).orElse(this.kind.look());
    }
}
