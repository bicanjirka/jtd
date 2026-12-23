package td.ui.board;

import td.ui.paint.SceneLight;
import td.ui.render.BoardDark;
import td.ui.render.GroundMood;
import td.ui.tower.ZonePainter;
import td.util.ThreadConfined;

import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The ground in the moods a boss's fight has lately put it in, each its own kept picture. A mood that comes is laid a
 * little in each paint, and the ground stays in the mood it was in until the new one is whole: laid in one paint, it
 * would hold the fight's loudest moment up. The sweep then starts from nothing and still ends when the fight's does.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class GroundMoods {

    /** As many as a fight goes round in, so one that comes back is there already. */
    private static final int KEPT = 3;

    /** The one shown least lately first. */
    private final List<GroundCoverLayer> layers = new ArrayList<>();
    private Optional<Shown> shown = Optional.empty();
    /** How far the sweep had got when the ground it brings was last not whole yet. */
    private float waited;

    /** Its fields are painted by {@code zones}. */
    GroundMoods(ZonePainter zones) {
        KeptDarks darks = new KeptDarks();
        Stream.generate(() -> new GroundCoverLayer(darks, zones)).limit(KEPT).forEach(this.layers::add);
    }

    /** The mood the ground was last seen in, under whatever sweeps in over it. */
    private record Shown(GroundPainter.Layout layout, GroundMood mood) {
    }

    /** What a paint of the ground is made from: the bare ground, and what lies on it, in {@code light}. */
    record Scene(GroundPainter.Painted bare, GroundCover cover, SceneLight light, GraphicsConfiguration configuration) {

        GroundPainter.Layout layout() {
            return this.bare.layout();
        }
    }

    /** Paints {@code scene} in {@code dark} on {@code g2}, which draws in device pixels. */
    void paint(Graphics2D g2, Scene scene, BoardDark dark) {
        boolean seen = this.shown.filter(last -> last.layout().equals(scene.layout())).isPresent();
        GroundMood under = this.shown.filter(_ -> seen).map(Shown::mood).orElse(dark.from());
        if (dark.isSettled() || dark.swept() < this.waited) {
            this.waited = 0f;
        }
        // A ground first seen, and a game begun again, has no ground before it to show meanwhile.
        boolean ready = !seen || under.equals(dark.mood()) || dark.isSettled() && dark.mood().equals(GroundMood.calm())
                || this.layOn(scene, dark.mood());
        if (ready && dark.isSettled()) {
            under = dark.mood();
        }
        this.shown = Optional.of(new Shown(scene.layout(), under));
        g2.drawImage(this.picture(scene, under), 0, 0, null);
        if (dark.isSettled() || under.equals(dark.mood())) {
            return;
        }
        if (ready) {
            float swept = (dark.swept() - this.waited) / (1 - this.waited);
            GroundSweep.paint(g2, this.picture(scene, dark.mood()), dark.x(), dark.y(), swept, scene.layout());
        } else {
            this.waited = dark.swept();
        }
    }

    /** {@code scene} in {@code mood}, laid at once where it is not kept. */
    private BufferedImage picture(Scene scene, GroundMood mood) {
        if (isBare(scene, mood)) {
            return scene.bare().image();
        }
        return this.layerFor(scene.layout(), mood).over(scene, mood);
    }

    /** Lays a little more of {@code scene} in {@code mood}; whether it is whole. */
    private boolean layOn(Scene scene, GroundMood mood) {
        return isBare(scene, mood) || this.layerFor(scene.layout(), mood).layOn(scene, mood);
    }

    private static boolean isBare(Scene scene, GroundMood mood) {
        return scene.cover().isNone() && mood.equals(GroundMood.calm());
    }

    /** The layer that holds {@code layout} in {@code mood}, or the one shown least lately; now the one shown last. */
    private GroundCoverLayer layerFor(GroundPainter.Layout layout, GroundMood mood) {
        GroundCoverLayer layer = this.layers.stream().filter(one -> one.isOf(layout, mood)).findFirst()
                .orElseGet(this.layers::getFirst);
        this.layers.remove(layer);
        this.layers.add(layer);
        return layer;
    }
}
