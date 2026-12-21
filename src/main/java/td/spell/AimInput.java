package td.spell;

import td.path.Vec2;

/** What the player aimed with, in board pixels: the engine turns it into an aim when the cast lands. */
public sealed interface AimInput {

    /** No aim: a spell that needs none. */
    record None() implements AimInput {
    }

    /** A point on the board, where the cursor was. */
    record AtPoint(Vec2 at) implements AimInput {
    }

    /** A line drawn from {@code from} to {@code to}. */
    record Drawn(Vec2 from, Vec2 to) implements AimInput {
    }

    /** Whatever is selected when the cast lands. */
    record AtSelection() implements AimInput {
    }
}
