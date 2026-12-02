package td.ui.render;

/**
 * Something gripping an enemy from outside (frost, tar round its feet, a ball and chain, tendrils), as strong as
 * {@code level}; {@code middle} is the height of the body's middle and {@code hull} the radius round it, for what clings
 * to the body rather than lies at its feet.
 */
public record EnemyHoldDraw(MarkerLook look, EnemyBodyDraw body, float level, float middle, float hull, float seed,
                            float seconds, float alpha) implements EnemyOverlayDraw {
}
