package td.ui.render;

/**
 * A Burst's stone in flight, position already interpolated: {@code x, y} is its point on the ground, where its shadow
 * lies, and it is drawn {@code lift} pixels above it. The shadow shrinks to {@code shadowScale} of its size as the
 * stone climbs. {@code size} is a multiple of the standard stone, and {@code turn} how far it has tumbled, in turns.
 */
public record StoneDraw(float x, float y, float lift, float shadowScale, float size, float turn) implements TowerEffectDraw {
}
