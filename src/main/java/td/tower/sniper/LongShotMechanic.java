package td.tower.sniper;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Ability;
import td.tower.ability.AbilityCharge;
import td.util.TickRate;

import java.util.Optional;

/**
 * Long Shot: once its Patience is in, the rifle falls silent and aims at the healthiest enemy in sight anywhere, then
 * fires one shot that hurts it many times over and everyone near its line for a share.
 */
final class LongShotMechanic implements SniperMechanic {

    private final int cost;
    private final LongShot shot;
    // Asked for every tick: kept, so asking builds nothing.
    private final Optional<LongShot> owned;
    private final Optional<AbilityCharge> charge;

    /** Costs {@code cost} whole units of its bar and aims and deals as {@code shot} says. */
    LongShotMechanic(int cost, LongShot shot) {
        this.cost = cost;
        this.shot = shot;
        this.owned = Optional.of(shot);
        this.charge = Optional.of(new AbilityCharge(Ability.of(TowerTerm.LONG_SHOT, TowerTerm.PATIENCE, cost)
                .castByPlayer()));
    }

    @Override
    public Optional<AbilityCharge> ability() {
        return this.charge;
    }

    @Override
    public Optional<LongShot> longShot() {
        return this.owned;
    }

    @Override
    public void react(ShotResult result, ShotActions actions) {
        if (result.firedAs(TowerTerm.LONG_SHOT)) {
            actions.strikeAlong(this.shot.lineShare(), this.shot.widthCells());
        }
    }

    @Override
    public TermText describe() {
        return TermText.of("costs " + this.cost + " ").plus(TowerTerm.PATIENCE)
                .plus(", earned by " + this.cost * SniperFlights.HITS_PER_UNIT + " hits that land: a ")
                .plus(TowerTerm.LONG_SHOT)
                .plus(", aimed for " + TermNumbers.seconds(this.shot.aimTicks() / TickRate.TICKS_PER_SECOND)
                        + " at the healthiest enemy in sight anywhere: " + TermNumbers.times(this.shot.damageFactor())
                        + " the shot's damage to it, and " + TermNumbers.percent(this.shot.lineShare())
                        + " of that to every other enemy in sight within " + TermNumbers.cells(this.shot.widthCells())
                        + " of its line");
    }
}
