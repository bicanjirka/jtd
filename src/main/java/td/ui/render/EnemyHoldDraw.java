package td.ui.render;

/** Something gripping an enemy from outside (tar round its feet, a ball and chain, tendrils), as strong as {@code level}. */
public record EnemyHoldDraw(MarkerLook look, EnemyBodyDraw body, float level, float seed, float seconds, float alpha)
        implements EnemyOverlayDraw {
}
