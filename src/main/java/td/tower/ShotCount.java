package td.tower;

/** How far a count of shots has come: {@code begun} since the last one counted, of the {@code every} that make the next. */
public record ShotCount(int begun, int every) {
}
