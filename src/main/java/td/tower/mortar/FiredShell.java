package td.tower.mortar;

import td.projectile.ShellLook;
import td.tower.TowerStats;

import java.util.Optional;

/**
 * What a Mortar fired: the kind of shell, the payload it carries, and the stats it lands with however the Mortar changes
 * meanwhile.
 */
record FiredShell(ShellKind kind, Optional<ShellKind> carried, TowerStats stats) {

    /** How it goes off: a Normal that carries a payload goes off as that payload, at its own blast. */
    ShellLook blastLook() {
        return this.carried.map(ShellKind::look).orElse(this.kind.look());
    }
}
