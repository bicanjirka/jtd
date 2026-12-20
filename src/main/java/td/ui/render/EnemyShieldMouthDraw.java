package td.ui.render;

/** The far side of a shield's shell while it still closes: drawn behind the body, whose near side {@code egg} covers. */
public record EnemyShieldMouthDraw(EnemyEggDraw egg) implements EnemyOverlayDraw {
}
