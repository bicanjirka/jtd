package td.ui.enemy;

import td.ui.being.*;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * An enemy's identity colour, for {@code LookChecks}: its being's base coat, the colour its design gives the parts that
 * cover most of it. Each opaque pixel of its icon (unlit, as panels paint it) counts toward the design colour nearest
 * it, so a coat shaded across many tones still outweighs a flat dark trim.
 */
public final class EnemyCoats {

    /** An icon this wide is enough for its coat to outnumber every trim. */
    private static final int ICON_SIZE = 48;

    private EnemyCoats() {
    }

    public static Color coatOf(EnemyLook look) {
        List<Color> colours = EnemyBeings.of(look).standing(RankLook.GRUNT).parts().stream()
                .map(EnemyCoats::colourOf).distinct().toList();
        int side = ICON_SIZE * 3;
        BufferedImage image = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(side / 2.0, side / 2.0);
        new td.ui.paint.KeptPictures().paint(() -> EnemySprites.paintIcon(g, look, ICON_SIZE));
        g.dispose();
        Map<Color, Integer> counts = new LinkedHashMap<>();
        for (int y = 0; y < side; y++) {
            for (int x = 0; x < side; x++) {
                int argb = image.getRGB(x, y);
                if (argb >>> 24 == 255) {
                    counts.merge(nearest(colours, new Color(argb)), 1, Integer::sum);
                }
            }
        }
        return counts.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
    }

    private static Color colourOf(BeingPart part) {
        return switch (part) {
            case BeingPart.Ball ball -> ball.color();
            case BeingPart.Limb limb -> limb.color();
            case BeingPart.Plate plate -> plate.front();
            case BeingPart.Veil veil -> veil.color();
            case BeingPart.Halo halo -> halo.color();
            case BeingPart.Mark mark -> mark.color();
            case BeingPart.Facet facet -> facet.color();
            case BeingPart.Band band -> band.color();
            case BeingPart.Bend bend -> bend.color();
        };
    }

    private static Color nearest(List<Color> colours, Color pixel) {
        Color best = colours.getFirst();
        int bestDistance = Integer.MAX_VALUE;
        for (Color colour : colours) {
            int dr = colour.getRed() - pixel.getRed();
            int dg = colour.getGreen() - pixel.getGreen();
            int db = colour.getBlue() - pixel.getBlue();
            int distance = dr * dr + dg * dg + db * db;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = colour;
            }
        }
        return best;
    }
}
