package td.spell;

import td.enemy.EnemyMob;
import td.path.Vec2;

import java.util.Optional;
import java.util.function.Function;

/** Puts an arrow of a level's spell in flight among the board's shots. */
public interface ArrowFlights {

    /**
     * Shoots the one of {@code archer}, counted from 0 on their building, from {@code from} at {@code to}, {@code speed}
     * pixels a tick; {@code landed} is told where it came down, as it does, and tells whom it struck.
     */
    void loose(int archer, Vec2 from, Vec2 to, float speed, Function<Vec2, Optional<EnemyMob>> landed);
}
