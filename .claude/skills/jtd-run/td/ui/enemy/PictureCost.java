package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingArt;
import td.ui.being.BeingPictures;
import td.ui.being.Halo;
import td.ui.being.Heat;
import td.ui.being.Placement;
import td.ui.being.Rimmed;
import td.ui.being.Skin;
import td.ui.paint.KeptPictures;
import td.ui.paint.PictureShelf;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * What one kept picture of an enemy's body costs, through the game's own kept pictures: every look that is no boss, as
 * Grunt and as Champion, in six poses of its stride and eight facings. First as a first sight (the being's masses painted
 * into a new picture), then placed again, then the first sights of what lies on it: its outline traced, a rim and a halo
 * made from the outline, a heat from the outline and the kept body. Several rounds, each with new pictures; read the last.
 * Timed, so for a quiet machine. Lab code.
 * <p>
 * {@code PictureCost [zoom=2.16] [rounds=4]}
 */
public final class PictureCost {

    private static final int FACINGS_PAINTED = 8;
    private static final int POSES = 6;
    private static final int PLACED_TIMES = 20;
    /** Body radii in board pixels, about a Grunt's and a Champion's. */
    private static final float GRUNT_RADIUS = 7.4f;
    private static final float CHAMPION_RADIUS = 13.6f;
    private static final double NANOS_PER_MICRO = 1_000.0;
    private static final double MEGA = 1_000_000.0;
    private static final Color HALO_TONE = new Color(0x99, 0x66, 0xFF);

    private PictureCost() {
    }

    public static void main(String[] args) {
        double zoom = EnemyLadders.number(args, "zoom", 2.16);
        int rounds = (int) EnemyLadders.number(args, "rounds", 4);
        List<EnemyLook> looks = Arrays.stream(EnemyLook.values()).filter(look -> !EnemyBodyLooks.bosses().contains(look)).toList();
        System.out.println("=== Picture cost: " + looks.size() + " looks, Grunt and Champion, " + POSES + " poses, "
                + FACINGS_PAINTED + " facings, zoom " + zoom + " ===");
        for (int round = 1; round <= rounds; round++) {
            System.out.println("Round " + round + ": " + round(looks, zoom));
        }
    }

    private static String round(List<EnemyLook> looks, double zoom) {
        KeptPictures kept = new KeptPictures();
        BufferedImage canvas = new BufferedImage(512, 512, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = canvas.createGraphics();
        g2.scale(zoom, zoom);
        long[] nanos = new long[6];
        long[] counts = new long[6];
        long[] masses = new long[1];
        PictureShelf.Tally[] tally = new PictureShelf.Tally[1];
        kept.paint(() -> {
            BeingPictures pictures = BeingPictures.keptIn(kept, Long.MAX_VALUE / 2, Long.MAX_VALUE / 2);
            for (EnemyLook look : looks) {
                WalkingDesign design = EnemyBeings.of(look);
                for (RankLook rank : List.of(RankLook.GRUNT, RankLook.CHAMPION)) {
                    float radius = rank == RankLook.GRUNT ? GRUNT_RADIUS : CHAMPION_RADIUS;
                    for (int pose = 0; pose < POSES; pose++) {
                        Being being = design.drawn(design.pose(rank).withGait((double) pose / POSES));
                        BeingArt art = pictures.art(being, look.ordinal());
                        for (int turn = 0; turn < FACINGS_PAINTED; turn++) {
                            Placement at = Placement.at(120f, 120f, radius, turn * BeingSprites.FACINGS / FACINGS_PAINTED, BeingSprites.FACINGS);
                            int before = pictures.tally().plain().pictures();
                            long start = System.nanoTime();
                            pictures.paint(g2, art, at, Skin.SOLID, SceneLight.none(), 1f);
                            long first = System.nanoTime() - start;
                            if (pictures.tally().plain().pictures() == before) {
                                // A pose its design draws like one before it: no first sight.
                                continue;
                            }
                            nanos[0] += first;
                            counts[0]++;
                            masses[0] += being.parts().size();
                            start = System.nanoTime();
                            for (int i = 0; i < PLACED_TIMES; i++) {
                                pictures.paint(g2, art, at, Skin.SOLID, SceneLight.none(), 1f);
                            }
                            nanos[1] += System.nanoTime() - start;
                            counts[1] += PLACED_TIMES;
                            start = System.nanoTime();
                            pictures.outline(art, BeingPictures.scaleSteps(radius), at.facing(), BeingSprites.FACINGS);
                            nanos[2] += System.nanoTime() - start;
                            counts[2]++;
                            start = System.nanoTime();
                            pictures.paint(g2, art, at, new Rimmed(0x66CCFF), SceneLight.none(), 1f);
                            nanos[3] += System.nanoTime() - start;
                            counts[3]++;
                            start = System.nanoTime();
                            pictures.paint(g2, art, at, Halo.of(HALO_TONE, 0.5f), SceneLight.none(), 1f);
                            nanos[4] += System.nanoTime() - start;
                            counts[4]++;
                            start = System.nanoTime();
                            pictures.paint(g2, art, at, Heat.of(0.5f, false), SceneLight.none(), 1f);
                            nanos[5] += System.nanoTime() - start;
                            counts[5]++;
                        }
                    }
                }
            }
            tally[0] = pictures.tally().plain();
        });
        g2.dispose();
        double megapixels = tally[0].pixels() / MEGA;
        return String.format(Locale.ROOT, "%d pictures, %.2f Mpx (%.0f px each), %.1f masses each; first sight %.0f us a picture"
                        + " (%.0f ms a Mpx, %.1f us a mass); placed again %.2f us; first sights of what lies on it: its outline"
                        + " %.0f us, then a rim %.0f us, a halo %.0f us, a heat %.0f us",
                counts[0], megapixels, tally[0].pixels() / (double) counts[0], masses[0] / (double) counts[0],
                nanos[0] / NANOS_PER_MICRO / counts[0], nanos[0] / MEGA / megapixels, nanos[0] / NANOS_PER_MICRO / masses[0],
                nanos[1] / NANOS_PER_MICRO / counts[1], nanos[2] / NANOS_PER_MICRO / counts[2],
                nanos[3] / NANOS_PER_MICRO / counts[3], nanos[4] / NANOS_PER_MICRO / counts[4],
                nanos[5] / NANOS_PER_MICRO / counts[5]);
    }
}
