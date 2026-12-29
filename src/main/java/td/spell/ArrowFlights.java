package td.spell;

import td.path.Vec2;

import java.util.function.Consumer;

/** Puts an arrow of a level's spell in flight among the board's shots. */
public interface ArrowFlights {

    /** Shoots one from {@code from} at {@code to}, {@code speed} pixels a tick; {@code landed} is told where it came down, as it does. */
    void loose(Vec2 from, Vec2 to, float speed, Consumer<Vec2> landed);
}
