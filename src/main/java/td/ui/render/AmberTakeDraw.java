package td.ui.render;

/** Amber running up over the {@code body} that took it and back down to its feet, {@code p} of the way from 0 to 1. */
public record AmberTakeDraw(EnemyBodyDraw body, float p) implements LevelSpellDraw {
}
