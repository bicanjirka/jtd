package td.ui.tower;

/** A Nuke going off at {@code x, y} in board pixels, at game tick {@code startedAtTick}: what may light the board. */
public record NukeFlash(float x, float y, int startedAtTick) {
}
