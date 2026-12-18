package td.tower.mortar;

import td.term.TermText;
import td.tower.TowerTerm;

/**
 * Splash: every shell bursts where it lands, its core in full and its edge for a share. It names what every Mortar does
 * from the start; the blast itself is the shell's landing, so the tower holds no check for it.
 */
public final class ShellSplashMechanic implements MortarMechanic {

    @Override
    public TermText describe() {
        return TermText.of("every shell bursts in a ").plus(TowerTerm.SPLASH).plus(" where it lands: every enemy within "
                + "its blast edge takes its kind's share of its hit, every enemy within its blast radius all of it");
    }
}
