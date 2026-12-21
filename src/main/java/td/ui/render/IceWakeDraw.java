package td.ui.render;

import java.util.List;

/**
 * Every Ice Wake on the board: the frost each lays on the ground round a frozen enemy, out to how far it chills. Wakes
 * that overlap lie as one frost of their ice, and a stronger ice over a weaker; {@code wakes} come weakest ice first.
 * {@code unit} is a cell.
 */
public record IceWakeDraw(List<Wake> wakes, float unit) implements TowerEffectDraw {

    public IceWakeDraw {
        wakes = List.copyOf(wakes);
    }

    /** One wake: its centre and reach in board pixels, the tone of its ice, and {@code variant}, how its rime lies. */
    public record Wake(float centerX, float centerY, float radius, EffectLook ice, int variant) {
    }
}
