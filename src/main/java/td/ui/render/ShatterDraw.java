package td.ui.render;

/**
 * A freeze's ice bursting at ({@code x}, {@code y}), the frozen enemy's ground: its shards thrown out as far as
 * {@code radius}, its reach, in the tone of {@code ice}, {@code progress} 0..1 through the burst; {@code seed} keeps one
 * burst's shards its own; {@code unit} is a cell.
 */
public record ShatterDraw(float x, float y, float radius, EffectLook ice, float progress, int seed, float unit)
        implements TowerEffectDraw {
}
