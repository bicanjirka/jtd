package td.tower.sniper;

import td.enemy.EnemyMob;
import td.tower.ShotArming;
import td.tower.ShotCount;
import td.tower.TowerStatuses;
import td.tower.TowerTerm;
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Supplier;

/**
 * What a Sniper shows of its next shot and of the enemy it aims at: Frenzy, its count toward a Fourth Shot and the round
 * that is, its Grudge, and whether its mechanics hunt or may execute that enemy. Read, never changed, by its look.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class SniperTells {

    /** What every fourth shot of it may be, the one that shows before the one it is made of. */
    private static final List<TowerTerm> FOURTH_ROUNDS = List.of(TowerTerm.SILVER_ROUND, TowerTerm.HOLLOW_POINT,
            TowerTerm.FOURTH_SHOT);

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

    /** The tick its Frenzy began; empty while none runs. */
    public OptionalInt frenziedSince() {
        return this.statuses.heldSince(TowerTerm.FRENZY);
    }

    /** How far it has come toward its next Fourth Shot; empty while it owns none. */
    public Optional<ShotCount> fourthShot() {
        return this.arming.shotsToward(TowerTerm.FOURTH_SHOT);
    }

    /** The round its Fourth Shot is: the one it picked, else the plain one; empty while it owns none. */
    public Optional<TowerTerm> fourthRound() {
        for (TowerTerm round : FOURTH_ROUNDS) {
            if (this.arming.shotsToward(round).isPresent()) {
                return Optional.of(round);
            }
        }
        return Optional.empty();
    }

    /** Whether a mechanic it owns singles out the enemy it aims at now. */
    public boolean huntsItsTarget() {
        return this.target.get().filter(EnemyMob::validTarget)
                .filter(enemy -> this.mechanics.all().stream().anyMatch(mechanic -> mechanic.hunts(enemy)))
                .isPresent();
    }

    /** How full the Grudge it holds is, 0..1; empty while it owns nothing that holds one. */
    public OptionalDouble grudgeShare() {
        for (SniperTellMechanic mechanic : this.mechanics.all()) {
            OptionalDouble share = mechanic.grudgeShare();
            if (share.isPresent()) {
                return share;
            }
        }
        return OptionalDouble.empty();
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
