package td.tower.mortar;

import td.projectile.ShellLook;
import td.tower.TowerStats;

import java.util.Optional;

/**
 * What a Mortar fired: the kind of shell, the payload it carries, the stats it lands with however the Mortar changes
 * meanwhile, and how it was sent, which says whether its landing may call shells and whether it charges an Air Strike.
 */
record FiredShell(ShellKind kind, Optional<ShellKind> carried, TowerStats stats, Source source) {

    /** How a shell was sent. A strike's shells and those its Flares call charge no strike, so a strike never pays for itself. */
    enum Source {
        /** At the Mortar's own aim. */
        AIMED(true, true),
        /** By a landing's call: it calls nothing in turn. */
        CALLED(false, true),
        /** Dropped by an Air Strike. */
        STRUCK(true, false),
        /** By the call of a Flare an Air Strike dropped. */
        CALLED_BY_STRIKE(false, false);

        private final boolean calls;
        private final boolean charges;

        Source(boolean calls, boolean charges) {
            this.calls = calls;
            this.charges = charges;
        }

        /** Where a shell a Flare of this source calls comes from: a strike's Flare calls shells that charge nothing. */
        Source answer() {
            return this == STRUCK ? CALLED_BY_STRIKE : CALLED;
        }
    }

    /** {@code held} fired at the Mortar's own aim, at {@code stats}. */
    static FiredShell aimed(HeldShell held, TowerStats stats) {
        return new FiredShell(held.kind(), held.carried(), stats, Source.AIMED);
    }

    /** {@code held} fired at a landing's call, at {@code stats}, from {@code source}, the call's answer. */
    static FiredShell called(HeldShell held, TowerStats stats, Source source) {
        return new FiredShell(held.kind(), held.carried(), stats, source);
    }

    /** {@code held} dropped by an Air Strike, at {@code stats}. */
    static FiredShell struck(HeldShell held, TowerStats stats) {
        return new FiredShell(held.kind(), held.carried(), stats, Source.STRUCK);
    }

    /** Whether its landing may call shells onto itself. */
    boolean calls() {
        return this.source.calls;
    }

    /** Whether, landing on an enemy, it charges an Air Strike. */
    boolean charges() {
        return this.source.charges;
    }

    /** How it goes off: a Normal that carries a payload goes off as that payload, at its own blast. */
    ShellLook blastLook() {
        return this.carried.map(ShellKind::look).orElse(this.kind.look());
    }
}
