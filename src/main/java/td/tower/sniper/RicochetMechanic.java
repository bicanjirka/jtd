package td.tower.sniper;

import td.term.TermNumbers;
import td.term.TermText;

/**
 * Ricochet: a shot hops on to an enemy beside its target, picked at random, as a shot of its own for a share of the
 * leg before it; never back to an enemy the shot already struck.
 */
final class RicochetMechanic implements SniperMechanic {

    private final Ricochet ricochet;

    RicochetMechanic(Ricochet ricochet) {
        this.ricochet = ricochet;
    }

    @Override
    public void react(ShotResult result, ShotActions actions) {
        if (this.ricochet.hopsAfter(result)) {
            actions.ricochet(result.target(), this.ricochet);
        }
    }

    @Override
    public TermText describe() {
        String reach = "within " + TermNumbers.cells(this.ricochet.reachCells());
        String share = TermNumbers.percent(this.ricochet.share());
        if (!this.ricochet.critsOnly()) {
            return TermText.of("every shot that lands also hits another enemy in sight " + reach
                    + ", as a shot of its own for " + share + " of its damage that can crit; a spell's shot never hops");
        }
        return TermText.of("a crit also hits another enemy in sight " + reach + ", as a shot of its own for " + share
                + " of its damage that can crit; a hop that crits hops on, each for " + share
                + " of the one before, up to " + this.ricochet.mostHops()
                + " hops, never back to an enemy already hit; a spell's shot never hops");
    }
}
