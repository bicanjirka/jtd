package td.ui.render;

/**
 * A spell's ball in flight, almost straight, thrown in place of a stone or flying home: {@code x, y} its point on the
 * ground, where its shadow lies, drawn {@code lift} pixels above it, {@code radius} pixels across its head, with its tail
 * behind it.
 */
public record SpellOrbDraw(SpellOrbLook look, float x, float y, float lift, float radius, FlightTrail trail) implements SpellDraw {
}
