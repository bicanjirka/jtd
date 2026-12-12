package td.enemy;

import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;
import td.world.LoadedLevel;

import java.util.Optional;

/**
 * Stops its enemy where another lane crosses its own, as its {@code stops} say, and holds it there with its door open
 * for the whole stand: it comes with the place, not as a cast, so nothing that holds or silences it ends the stand or
 * spends the crossing. While it stands open, what hurts it is carried off the body that takes its place, as a share of
 * full health for a share, and each enemy that comes near the crossing gains a shield, once a stop, as its
 * {@code plating} says, but none while a Silence is on it.
 * <p>
 * Once its fight comes to phase {@code emptiedIn} it is emptied: it stops no more, and falls at the next crossing it
 * reaches, or at once past the last, a kill as any other, since the towers emptied it.
 *
 * @param floorShare the least share of its health the body taking its place keeps, whatever was carried
 */
public record CrossingStopRule(Stops stops, int emptiedIn, Plating plating, float floorShare) implements EnemyMechanic {

    public CrossingStopRule {
        if (emptiedIn < 1 || floorShare <= 0f || floorShare > 1f) {
            throw new IllegalArgumentException("A stop is emptied in a phase after the first and leaves its heir some health: "
                    + emptiedIn + ", " + floorShare);
        }
    }

    /** It stops from crossing {@code first} on, the first being 0, for {@code standTicks} at each. */
    public record Stops(int first, int standTicks) {

        public Stops {
            if (first < 0 || standTicks < 1) {
                throw new IllegalArgumentException("A stop begins at a crossing and lasts: " + first + ", " + standTicks);
            }
        }
    }

    /** Each enemy that comes within {@code reachCells} of an open stop gains a shield of {@code shieldShare} of its own full health. */
    public record Plating(float reachCells, float shieldShare) {

        public Plating {
            if (reachCells <= 0f || shieldShare <= 0f) {
                throw new IllegalArgumentException("A stop plates within a reach, with something: " + reachCells + ", " + shieldShare);
            }
        }
    }

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobCrossingStops(this, CrossingStation.along(level, pathIndex), pathIndex);
    }

    @Override
    public Optional<String> squadsCome() {
        return Optional.of("onto the lane that crosses its own, just before the crossing where it stands open");
    }

    @Override
    public Optional<AbilityEntry> entry() {
        return Optional.of(new AbilityEntry(AbilityTerm.OPEN_FURNACE, TermText.of("stands open for "
                + TermNumbers.seconds((float) this.stops.standTicks() / TickRate.TICKS_PER_SECOND) + " where another lane crosses its own, from crossing "
                + (this.stops.first() + 1) + " on, and nothing holds it shut: what hurts it then is carried into what it holds,"
                + " which keeps at least " + TermNumbers.percent(this.floorShare) + " of its health, and each enemy that runs past"
                + " gains a ").plus(EffectKind.SHIELD).plus(" of " + TermNumbers.percent(this.plating.shieldShare())
                + " of its own full health, until broken, but none while a ").plus(EffectKind.SILENCED).plus(" is on it, nor does it call its squad then; from phase "
                + (this.emptiedIn + 1) + " on it stops no more, and falls at the next crossing it comes to")));
    }
}
