package td.ui.render;

/**
 * A ring of the rune's parts over an enemy a rune reaches, {@code size} pixels tall, as many filled as its Toll has
 * counted toward the next strike.
 */
public record RuneSignDraw(float x, float y, float size, RuneMark mark, float alpha) implements EnemyOverlayDraw {
}
