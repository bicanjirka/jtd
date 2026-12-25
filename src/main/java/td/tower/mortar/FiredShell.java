package td.tower.mortar;

import td.projectile.ShellLook;
import td.tower.TowerStats;

import java.util.Optional;

/**
 * What a Mortar fired: the kind of shell, the payload it carries, and the stats it lands with however the Mortar changes
 * meanwhile.
 */
record FiredShell(ShellKind kind, Optional<ShellKind> carried, TowerStats stats) {

    /** {@code held} sent at {@code stats}. */
    static FiredShell of(HeldShell held, TowerStats stats) {
        return new FiredShell(held.kind(), held.carried(), stats);
    }

    /** A Normal called onto a Flare, at {@code stats}. */
    static FiredShell called(TowerStats stats) {
        return new FiredShell(ShellKind.NORMAL, Optional.empty(), stats);
    }

    /** How it goes off: a Normal that carries a payload goes off as that payload, at its own blast. */
    ShellLook blastLook() {
        return this.carried.map(ShellKind::look).orElse(this.kind.look());
    }
}
