package td.ui.paint;

import td.ui.paint.MarkLayers.Layer;
import td.ui.paint.MarkLayers.Tone;
import td.ui.render.SpellLook;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The table of spell tile marks: the flat symbol a spell's tile on the spell bar shows, in three tones of the spell's
 * colour, drawn as a tower's tile mark is. Until a spell has a mark of its own, its tile wears its pip's mark, grown to
 * the tile with a shade under it.
 */
public final class SpellTileMarks {

    /** How wide a pip's mark grows on the tile's grid, a pip's radius being one. */
    private static final double PIP_SCALE = 15;
    /** How far a mark's shade falls below and to the right of it. */
    private static final double SHADE_DROP = 1.4;

    private static final Map<SpellLook, List<Layer>> MARKS = marks();

    private SpellTileMarks() {
    }

    private static Map<SpellLook, List<Layer>> marks() {
        Map<SpellLook, List<Layer>> marks = new EnumMap<>(SpellLook.class);
        for (SpellLook look : SpellLook.values()) {
            marks.put(look, fromPip(look));
        }
        return marks;
    }

    private static List<Layer> fromPip(SpellLook look) {
        Shape pip = SpellLooks.mark(look);
        AffineTransform onTile = new AffineTransform(PIP_SCALE, 0, 0, PIP_SCALE, MarkLayers.CENTRE, MarkLayers.CENTRE);
        AffineTransform shaded = AffineTransform.getTranslateInstance(SHADE_DROP, SHADE_DROP);
        shaded.concatenate(onTile);
        return List.of(new Layer(Tone.SHADE, shaded.createTransformedShape(pip)),
                new Layer(Tone.BODY, onTile.createTransformedShape(pip)));
    }

    /** {@code look}'s tile mark centred on the pen, for a tile {@code size} wide. */
    public static void paint(Graphics2D g2, SpellLook look, double size) {
        MarkLayers.paint(g2, MARKS.get(look), SpellLooks.color(look), size);
    }
}
