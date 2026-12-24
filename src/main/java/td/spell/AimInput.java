package td.spell;

import td.path.Vec2;

import java.util.Optional;

/** What the player aimed with, in board pixels: the engine turns it into an aim when the cast lands. */
public sealed interface AimInput {

    /** Where the pointer is, if it is what aims. */
    default Optional<Vec2> pointer() {
        return switch (this) {
            case AtPoint point -> Optional.of(point.at());
            case Drawn drawn -> Optional.of(drawn.to());
            case None _, AtSelection _ -> Optional.empty();
        };
    }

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
