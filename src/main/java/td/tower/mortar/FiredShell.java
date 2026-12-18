package td.tower.mortar;

import td.projectile.ShellLook;
import td.tower.TowerStats;

import java.util.Optional;

/**
 * What a Mortar fired: the kind of shell, the payload it carries, the stats it lands with however the Mortar changes
 * meanwhile, and whether its landing may call shells onto itself.
 *
 * @param calls false for a shell a landing called, which calls nothing in turn
 */
record FiredShell(ShellKind kind, Optional<ShellKind> carried, TowerStats stats, boolean calls) {

    /** {@code held} fired at the Mortar's own aim, at {@code stats}. */
    static FiredShell aimed(HeldShell held, TowerStats stats) {
        return new FiredShell(held.kind(), held.carried(), stats, true);
    }

    /** {@code held} fired at a landing's call, at {@code stats}: it calls nothing. */
    static FiredShell called(HeldShell held, TowerStats stats) {
        return new FiredShell(held.kind(), held.carried(), stats, false);
    }

    /** How it goes off: a Normal that carries a payload goes off as that payload, at its own blast. */
    ShellLook blastLook() {
        return this.carried.map(ShellKind::look).orElse(this.kind.look());
    }
}
