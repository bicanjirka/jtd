package td.ui.enemy;

import td.ui.being.TurnReading;
import td.ui.render.RankLook;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * What jumps in each look as it turns: between neighbouring facings of the game's turn, the parts that overlap and swap
 * order, and the flat planes that change tone, the largest first. Read it before a turn sheet: it names the facings to
 * look at. Untimed. Lab code.
 * <p>
 * {@code TurnPrint [LOOK,LOOK,...] [zoom=2.16] [least=3] [lines=8] [gait=0]}: every look when none is named, at its
 * lowest and highest rank, standing where {@code gait} (0 to 1) of its stride is; a change under {@code least} square
 * pixels of the screen is left out, and so is a swap of two parts of one colour. Facing 0 is east and they run
 * clockwise.
 */
public final class TurnPrint {

    private TurnPrint() {
    }

    public static void main(String[] args) {
        double zoom = EnemyLadders.number(args, "zoom", 2.16);
        double least = EnemyLadders.number(args, "least", 3);
        int lines = (int) EnemyLadders.number(args, "lines", 8);
        double gait = EnemyLadders.number(args, "gait", 0);
        System.out.printf(Locale.ROOT, "Jumps of a turn in %d facings, in square pixels at %.2fx, the largest first%n",
                BeingSprites.FACINGS, zoom);
        for (EnemyLadders.Ladder ladder : EnemyLadders.named(args)) {
            print(ladder, ladder.low(), ladder.lowRadius() * zoom, gait, least, lines);
            if (ladder.high() != ladder.low()) {
                print(ladder, ladder.high(), ladder.highRadius() * zoom, gait, least, lines);
            }
        }
    }

    private static void print(EnemyLadders.Ladder ladder, RankLook rank, double radius, double gait, double least, int lines) {
        WalkingDesign design = EnemyBeings.of(ladder.look());
        List<TurnReading.Change> changes = TurnReading.through(design.drawn(design.pose(rank).withGait(gait)), BeingSprites.FACINGS,
                radius, least).stream().sorted(Comparator.comparingDouble(TurnReading.Change::area).reversed()).toList();
        System.out.printf("%s %s: %d%n", ladder.name(), rank.name().toLowerCase(Locale.ROOT), changes.size());
        IntStream.range(0, Math.min(lines, changes.size())).mapToObj(changes::get)
                .forEach(change -> System.out.printf(Locale.ROOT, "  facing %2d to %2d  %5.0f px2  %s%n", change.facing(),
                        (change.facing() + 1) % BeingSprites.FACINGS, change.area(), change.what()));
    }
}
