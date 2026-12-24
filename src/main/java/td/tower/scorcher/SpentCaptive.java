package td.tower.scorcher;

/**
 * A loose captive whose time was over on {@code endedAtTick}, as it showed last, for the moment the board ends it with;
 * {@code cutShort} by the wave's end, it did not do what it ends with.
 */
public record SpentCaptive(LooseMark last, int endedAtTick, boolean cutShort) {
}
