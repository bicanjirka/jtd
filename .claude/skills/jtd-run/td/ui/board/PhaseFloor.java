package td.ui.board;

import td.GameEngine;
import td.board.BoardMood;
import td.board.Darkness;
import td.level.LevelDefinition;
import td.path.Vec2;
import td.ui.paint.FlatShapes;
import td.ui.paint.KeptPictures;
import td.ui.place.PlaceFrameBuilder;
import td.ui.render.GroundMood;
import td.ui.render.PlaceDraw;
import td.ui.render.PlaceStage;
import td.world.GameHost;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * A level's floor as what stands on it meets it, for {@code LookChecks}: laid by the game's own painters, which are
 * package-private. The floor and its air, and the relief of the place a finished level lies in, in every stage it goes
 * through; a motif the fight tears open is a light of its own, not what a thing stands on.
 */
public final class PhaseFloor {

    /** The share of the board a tone must cover to be ground: a lit edge a pixel or two wide is no floor. */
    private static final double GROUND_SHARE = 0.005;

    private PhaseFloor() {
    }

    /** A floor's lightest tone {@code anywhere} on it, and {@code underLanes}, where the relief of a place lies flatter. */
    public record Lightest(Color anywhere, Color underLanes) {
    }

    /** The lightest tones of {@code level}'s floor in {@code darkness}, by {@code lightness}. */
    public static Lightest lightest(LevelDefinition level, Darkness darkness, ToDoubleFunction<Color> lightness) {
        GameEngine engine = new GameEngine(GameHost.noOp());
        engine.loadLevel(level);
        LoadedLevel loaded = engine.getGameWorld().level();
        LaneSketch sketch = LaneSketch.of(loaded);
        int[] board = IntStream.range(0, loaded.board().maxX() * loaded.board().maxY()).toArray();
        int[] lanes = underLanes(loaded);
        List<Lightest> tones = IntStream.rangeClosed(0, loaded.waveCount())
                .mapToObj(sent -> PlaceFrameBuilder.build(sketch.stages(), engine.getGameWorld().waves().clock(), sent, OptionalDouble.empty(), 0, 1, 0).map(PlaceDraw::stage))
                .distinct()
                .map(stage -> floor(loaded, stage, darkness))
                .map(floor -> new Lightest(lightest(floor, board, lightness), lightest(floor, lanes, lightness))).toList();
        Comparator<Color> lighter = Comparator.comparingDouble(lightness);
        return new Lightest(tones.stream().map(Lightest::anywhere).max(lighter).orElseThrow(),
                tones.stream().map(Lightest::underLanes).max(lighter).orElseThrow());
    }

    /** The pixels the marks that run along a lane pass over, row by row. */
    private static int[] underLanes(LoadedLevel level) {
        Stroke marks = new BasicStroke(level.board().scale() * 0.4f);
        Area under = new Area();
        for (PathRuntime lane : level.roads()) {
            Path2D.Double line = new Path2D.Double();
            for (Vec2 at : lane.lane().authored().points()) {
                FlatShapes.to(line, at.x(), at.y());
            }
            under.add(new Area(marks.createStrokedShape(line)));
        }
        int width = level.board().maxX();
        return IntStream.range(0, width * level.board().maxY()).filter(i -> under.contains(i % width, i / width)).toArray();
    }

    private static BufferedImage floor(LoadedLevel level, Optional<PlaceStage> stage, Darkness darkness) {
        int width = level.board().maxX();
        int height = level.board().maxY();
        GroundPainter.Layout layout = GroundPainter.Layout.of(level.ground().withoutMotif(), level.board().scale(), width, height).withStage(stage);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        new KeptPictures().paint(() -> {
            GroundPainter.paintUnwalled(g, layout);
            GroundDark.lay(g, layout, GroundDark.Dark.of(layout, new GroundMood(BoardMood.dark(darkness), false)));
        });
        g.dispose();
        return image;
    }

    /** The lightest tone of {@code floor} that is ground, of its {@code pixels}, counted row by row. */
    private static Color lightest(BufferedImage floor, int[] pixels, ToDoubleFunction<Color> lightness) {
        int[] tones = floor.getRGB(0, 0, floor.getWidth(), floor.getHeight(), null, 0, floor.getWidth());
        Map<Integer, Long> shares = IntStream.of(pixels).mapToObj(i -> tones[i])
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        List<Color> lightestFirst = shares.keySet().stream().map(Color::new)
                .sorted(Comparator.comparingDouble(lightness).reversed()).toList();
        long lighter = 0;
        for (Color tone : lightestFirst) {
            lighter += shares.get(tone.getRGB());
            if (lighter > (long) (pixels.length * GROUND_SHARE)) {
                return tone;
            }
        }
        throw new IllegalArgumentException("no pixels to measure");
    }
}
