package td.sound.scene;

/** That {@code cue} will be heard in {@code ticks} ticks, as far as the board shows by now. */
public record Approach(Cue cue, int ticks) {
}
