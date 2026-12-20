package td.tower.scorcher;

/** A loose captive whose time was over on {@code endedAtTick}, as it showed last, for the moment the board ends it with. */
public record SpentCaptive(LooseMark last, int endedAtTick) {
}
