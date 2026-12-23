package td.ui.board;

import td.board.BoardGround;
import td.board.BoardMood;
import td.board.Darkness;
import td.ui.render.GroundMood;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Comparator;
import java.util.function.ToDoubleFunction;
import java.util.stream.IntStream;

/**
 * A level's floor in a boss's phase, for {@code LookChecks}: laid by the game's own painters, which are package-private.
 * The floor and its air only: a motif the fight tears open is a light of its own, not what a thing stands on.
 */
public final class PhaseFloor {

    /** The air thins evenly from the far edge to the near one, so a column this high holds every stop to a level or so. */
    private static final int HEIGHT = 64;
    private static final int WIDTH = 8;

    private PhaseFloor() {
    }

    /** The stop of {@code ground}'s floor, in {@code darkness}, where {@code lightness} is most. */
    public static Color lightest(BoardGround ground, Darkness darkness, ToDoubleFunction<Color> lightness) {
        GroundPainter.Layout layout = GroundPainter.Layout.of(ground.withoutMotif(), WIDTH, WIDTH, HEIGHT);
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        GroundPainter.paintUnwalled(g, layout);
        GroundDark.lay(g, layout, GroundDark.Dark.of(layout, new GroundMood(BoardMood.dark(darkness), false)));
        g.dispose();
        return IntStream.range(0, HEIGHT).mapToObj(y -> new Color(image.getRGB(WIDTH / 2, y)))
                .max(Comparator.comparingDouble(lightness)).orElseThrow();
    }
}
