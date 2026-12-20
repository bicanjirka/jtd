package td.tower.sniper;

import td.enemy.EnemyMob;
import td.tower.ShotArming;
import td.tower.TowerStatuses;
import td.tower.TowerTerm;
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Supplier;

/**
 * What a Sniper shows of its next shot and of the enemy it aims at: Frenzy, its count
 * toward a Fourth Shot, and whether its mechanics hunt or may execute that enemy. Read, never changed, by its look.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class SniperTells {

    private final ShotArming arming;
    private final TowerStatuses statuses;
    private final OwnedMechanics<? extends SniperTellMechanic> mechanics;
    private final Supplier<Optional<EnemyMob>> target;
    private final Supplier<BarrelKind> barrel;

    SniperTells(ShotArming arming, TowerStatuses statuses, OwnedMechanics<? extends SniperTellMechanic> mechanics,
                Supplier<Optional<EnemyMob>> target, Supplier<BarrelKind> barrel) {
        this.arming = arming;
        this.statuses = statuses;
        this.mechanics = mechanics;
        this.target = target;
        this.barrel = barrel;
    }

    /** The barrel the rounds it picked give its rifle. */
    public BarrelKind barrel() {
        return this.barrel.get();
    }

    /** Whether Frenzy runs now. */
    public boolean frenzied() {
        return this.statuses.holds(TowerTerm.FRENZY);
    }

    /** Whether a node it owns makes every so many shots a Fourth Shot. */
    public boolean ownsFourthShot() {
        return this.arming.shotsToward(TowerTerm.FOURTH_SHOT).isPresent();
    }

    /** How many shots it has fired toward its next Fourth Shot; 0 while it owns none. */
    public int fourthShotCount() {
        return this.arming.shotsToward(TowerTerm.FOURTH_SHOT).orElse(0);
    }

    /** Whether a mechanic it owns singles out the enemy it aims at now. */
    public boolean huntsItsTarget() {
        return this.target.get().filter(EnemyMob::validTarget)
                .filter(enemy -> this.mechanics.all().stream().anyMatch(mechanic -> mechanic.hunts(enemy)))
                .isPresent();
    }

    /** How many enemies its execute has killed, while it owns one; empty while it owns none. */
    public OptionalInt executions() {
        return this.executionTally().map(tally -> OptionalInt.of(tally.count())).orElse(OptionalInt.empty());
    }

    /** Whether a crit on the enemy it aims at now would execute it. */
    public boolean targetIsExecutable() {
        return this.executionTally().flatMap(tally -> this.target.get().filter(tally::canExecute)).isPresent();
    }

    /** The tally of the mechanic it executes by, if it owns one; asked every frame, so walked without a stream. */
    private Optional<ExecutionTally> executionTally() {
        for (SniperTellMechanic mechanic : this.mechanics.all()) {
            Optional<ExecutionTally> tally = mechanic.executions();
            if (tally.isPresent()) {
                return tally;
            }
        }
        return Optional.empty();
    }
}
