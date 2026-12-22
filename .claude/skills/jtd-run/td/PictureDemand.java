package td;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;
import td.enemy.EnemyMob;
import td.ui.board.BoardRenderer;
import td.ui.board.Java2DFrameRenderer;
import td.ui.board.PaintClock;
import td.ui.paint.BodyPicturesTally;
import td.ui.paint.PictureShelf;
import td.ui.render.RenderFrame;
import td.util.TickRate;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The pictures of enemies' bodies play asks for: plays a loadout of the performance harness once and paints it as a
 * player sees it, several frames a tick, every picture it shows painted whatever it takes, so nothing waits and no
 * stand-in hides one. Prints what is kept of bodies, plain and coated, in pictures and megapixels against the shelves,
 * and how many are first seen in a second of the game: what a shelf is sized by. The harness's own line of kept pictures
 * reads lower: it paints one frame in many. Counts only, nothing is timed. Lab code.
 * <p>
 * {@code PictureDemand [<loadout words of the harness>] [zoom=2.19] [perTick=3] [plays=1]}: no loadout word is the judged
 * board, {@code perTick} the frames painted a tick (3 is a 60 fps screen at normal speed). Where a shelf dropped pictures
 * it is too small for the count, which then counts some twice.
 */
public final class PictureDemand {

    private static final List<String> OWN = List.of("zoom=", "perTick=", "plays=");

    private PictureDemand() {
    }

    public static void main(String[] args) {
        ((Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)).setLevel(Level.WARN);
        double zoom = number(args, "zoom=", 2.19);
        int perTick = (int) number(args, "perTick=", 3);
        int plays = (int) number(args, "plays=", 1);
        HarnessLoadout loadout = HarnessLoadout.of(Arrays.stream(args)
                .filter(arg -> OWN.stream().noneMatch(arg::startsWith)).toList());
        Painter painter = new Painter(zoom);
        Counted counted = new Counted();
        for (int play = 0; play < plays; play++) {
            play(loadout, painter, perTick, counted);
        }
        BodyPicturesTally kept = painter.kept();
        System.out.println("Picture demand: " + loadout.name() + ", zoom " + zoom + ", " + perTick + " frames a tick, plays " + plays);
        System.out.println("Most enemies alive " + counted.peakEnemies + ", ticks " + counted.ticks + ", frames " + counted.frames);
        System.out.println("Kept: " + kept.describe());
        System.out.println("Asked for in all: plain " + megapixels(kept.plain()) + ", coated " + megapixels(kept.coated()));
        System.out.println("First seen in a second of the game: plain " + spread(counted.newPlain) + "; coated " + spread(counted.newCoated));
    }

    private static String megapixels(PictureShelf.Tally shelf) {
        double each = shelf.pictures() == 0 ? 0 : (double) shelf.pixels() / shelf.pictures();
        return String.format(Locale.ROOT, "%.1f Mpx of %.0f%s", each * (shelf.pictures() + shelf.dropped()) / 1_000_000,
                shelf.pixelBudget() / 1_000_000.0, shelf.dropped() > 0 ? " (dropped some: at most this)" : "");
    }

    /** The game's painter on an image as large as its board, painting every picture it is asked for. */
    private static final class Painter {

        private final double zoom;
        private final Java2DFrameRenderer renderer = new Java2DFrameRenderer(PaintClock.none());
        private BufferedImage canvas = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);

        Painter(double zoom) {
            this.zoom = zoom;
        }

        void paint(RenderFrame frame) {
            int width = (int) Math.ceil(frame.maxX() * this.zoom);
            int height = (int) Math.ceil(frame.maxY() * this.zoom);
            if (this.canvas.getWidth() != width || this.canvas.getHeight() != height) {
                this.canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            }
            Graphics2D g2 = this.canvas.createGraphics();
            g2.scale(this.zoom, this.zoom);
            this.renderer.paint(g2, frame);
            g2.dispose();
        }

        BodyPicturesTally kept() {
            return this.renderer.enemyBodiesKept();
        }
    }

    /** What a run counted: one entry a second of the game in each list. */
    private static final class Counted {

        private final List<Long> newPlain = new ArrayList<>();
        private final List<Long> newCoated = new ArrayList<>();
        private long seenPlain;
        private long seenCoated;
        private int peakEnemies;
        private long ticks;
        private long frames;
    }

    private static void play(HarnessLoadout loadout, Painter painter, int perTick, Counted counted) {
        GameEngine engine = HarnessLoadout.newGame();
        BoardRenderer renderer = new BoardRenderer(engine.getGameWorld(), engine::cellHighlight, Optional::empty, List::of,
                engine::getCurrentWaveIndex);
        HarnessPlay play = loadout.begin(engine);
        double clock = 0;
        int tick = 0;
        double secondsPerTick = 1.0 / TickRate.TICKS_PER_SECOND;
        while (tick < HarnessSpan.TICKS_PER_PLAY && !play.isOver()) {
            play.send();
            if (engine.inspectSelectedEnemy().isEmpty()) {
                Arrays.stream(engine.getGameWorld().enemies().getEnemies()).filter(EnemyMob::validTarget).findFirst()
                        .ifPresent(enemy -> engine.requestEnemySelectionAt((int) enemy.getX(), (int) enemy.getY()));
            }
            tick++;
            counted.ticks++;
            int time = HarnessLoadout.LANDED_AT + tick;
            engine.doTick(time);
            for (int frame = 1; frame <= perTick; frame++) {
                double into = (double) frame / perTick;
                painter.paint(renderer.buildFrame(time, into, clock + secondsPerTick * into, engine.inspectSelectedEnemy()));
                counted.frames++;
            }
            clock += secondsPerTick;
            counted.peakEnemies = Math.max(counted.peakEnemies, engine.getGameWorld().enemies().aliveCount());
            if (tick % (int) TickRate.TICKS_PER_SECOND == 0) {
                BodyPicturesTally kept = painter.kept();
                long plain = kept.plain().pictures() + kept.plain().dropped();
                long coated = kept.coated().pictures() + kept.coated().dropped();
                counted.newPlain.add(plain - counted.seenPlain);
                counted.newCoated.add(coated - counted.seenCoated);
                counted.seenPlain = plain;
                counted.seenCoated = coated;
            }
        }
    }

    private static String spread(List<Long> perSecond) {
        if (perSecond.isEmpty()) {
            return "none";
        }
        List<Long> sorted = perSecond.stream().sorted().toList();
        long total = sorted.stream().mapToLong(Long::longValue).sum();
        return String.format(Locale.ROOT, "%d in all, mean %.0f, p90 %d, most %d", total, (double) total / sorted.size(),
                sorted.get((int) Math.min(sorted.size() - 1, Math.round(sorted.size() * 0.9))), sorted.getLast());
    }

    private static double number(String[] args, String name, double usual) {
        return Arrays.stream(args).filter(arg -> arg.startsWith(name)).findFirst()
                .map(arg -> Double.parseDouble(arg.substring(name.length()))).orElse(usual);
    }
}
