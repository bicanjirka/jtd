package td.stat;

/**
 * What a row would become: its value now and with a change, both in the row's unit, and
 * {@code base}, what the row starts from.
 */
public record StatPreview(float before, float after, float base) {
}
