package td.fixtures;

import td.enemy.EnemyMob;
import td.tower.Tower;
import td.tower.ability.AbilityState;
import td.world.GameWorld;

/** The one cooldown of a tower under test: how it stands, and what the tower's work took off it. */
public final class CooldownFixtures {

    private CooldownFixtures() {
    }

    /** Puts {@code enemies} on the board, counted alive, so cooldowns run as in a wave. */
    public static void letRunWith(GameWorld world, EnemyMob... enemies) {
        world.enemies().setEnemies(enemies);
        world.enemies().setCount(Math.max(1, enemies.length));
    }

    /** The cooldown of {@code tower}'s only ability, as it stands now. */
    public static AbilityState.Cooling of(Tower tower) {
        AbilityState only = tower.abilities().getFirst();
        return switch (only) {
            case AbilityState.Cooling cooling -> cooling;
            case AbilityState.Charging charging -> throw new AssertionError("On no cooldown: " + charging);
        };
    }

    /**
     * How many ticks something other than time took off {@code tower}'s cooldown, which started whole on the first of
     * {@code ticksPlayed} and still runs.
     */
    public static int workedOff(Tower tower, int ticksPlayed) {
        return workedOff(tower, of(tower).totalTicks(), ticksPlayed);
    }

    /** {@link #workedOff(Tower, int)} for a cooldown that started with {@code left} ticks left. */
    public static int workedOff(Tower tower, int left, int ticksPlayed) {
        AbilityState.Cooling now = of(tower);
        if (now.isReady()) {
            throw new AssertionError("Over already, so what was taken off it is not known: " + now);
        }
        return left - now.remainingTicks() - (ticksPlayed - 1);
    }
}
