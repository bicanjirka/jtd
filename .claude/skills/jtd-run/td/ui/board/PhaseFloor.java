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
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.BiPredicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * A level's floor as what stands on it meets it, for {@code LookChecks}: laid by the game's own painters, which are
 * package-private. The floor and its air, and the relief of the place a finished level lies in, before its first round and
 * after its last; a motif the fight tears open is a light of its own, not what a thing stands on.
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
        Area lanes = underLanes(loaded);
        List<Lightest> tones = Stream.of(0, loaded.waveCount())
                .map(sent -> PlaceFrameBuilder.build(sketch.stages(), engine.getGameWorld().waves().clock(), sent, OptionalDouble.empty(), 0, 1, 0).map(PlaceDraw::stage))
                .map(stage -> floor(loaded, stage, darkness))
                .map(floor -> new Lightest(lightest(floor, (_, _) -> true, lightness), lightest(floor, lanes::contains, lightness))).toList();
        Comparator<Color> lighter = Comparator.comparingDouble(lightness);
        return new Lightest(tones.stream().map(Lightest::anywhere).max(lighter).orElseThrow(),
                tones.stream().map(Lightest::underLanes).max(lighter).orElseThrow());
    }

    /** What the marks that run along a lane pass over. */
    private static Area underLanes(LoadedLevel level) {
        Stroke marks = new BasicStroke(level.board().scale() * 0.4f);
        Area under = new Area();
        for (PathRuntime lane : level.paths()) {
            Path2D.Double line = new Path2D.Double();
            for (Vec2 at : lane.lane().authored().points()) {
                FlatShapes.to(line, at.x(), at.y());
            }
            under.add(new Area(marks.createStrokedShape(line)));
        }
        return under;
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

    /** The lightest tone of {@code floor} that is ground, of the pixels that lie {@code within}. */
    private static Color lightest(BufferedImage floor, BiPredicate<Double, Double> within, ToDoubleFunction<Color> lightness) {
        List<Color> tones = IntStream.range(0, floor.getWidth() * floor.getHeight())
                .filter(i -> within.test((double) (i % floor.getWidth()), (double) (i / floor.getWidth())))
                .mapToObj(i -> new Color(floor.getRGB(i % floor.getWidth(), i / floor.getWidth())))
                .sorted(Comparator.comparingDouble(lightness).reversed()).toList();
        return tones.get((int) (tones.size() * GROUND_SHARE));
    }
}
