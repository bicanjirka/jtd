package td.ui.render;

import java.util.List;

/**
 * A thin rune line in Silence's colour round every field that silences at once, so overlapping fields read as one
 * warded stretch: {@code wards} are the discs it runs round, just inside each field. {@code unit} is a cell, for its
 * stroke.
 */
public record WardOutlineDraw(List<ZoneDraw> wards, float unit) implements TowerEffectDraw {

    public WardOutlineDraw {
        wards = List.copyOf(wards);
    }
}
