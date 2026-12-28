package td.ui.board;

import td.path.Vec2;
import td.ui.paint.KeptPictures;
import td.ui.paint.SceneLight;
import td.ui.place.PlacePainter;
import td.ui.render.BoardDark;
import td.ui.render.GroundMood;
import td.ui.render.PlaceDraw;
import td.ui.tower.ZonePainter;
import td.util.ThreadConfined;

import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.stream.Stream;

/**
 * The ground in the moods a boss's fight has lately put it in, each its own kept picture. A mood that comes is laid a
 * little in each paint, and the ground stays in the mood it was in until the new one is whole: laid in one paint, it
 * would hold the fight's loudest moment up. The sweep then starts from nothing and still ends when the fight's does. The next
 * stage of a level's place comes the same way, spreading over the one before it from where its place says, no farther
 * than whatever brings it lets it.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class GroundMoods {

    /** As many as a fight goes round in, so one that comes back is there already. */
    private static final int KEPT = 3;
    /** In seconds: how long a place's next stage takes to spread at the least. */
    private static final double SPREADS = 1.6;

    /** The one shown least lately first. */
    private final List<GroundCoverLayer> layers = new ArrayList<>();
    private Optional<Shown> shown = Optional.empty();
    private Optional<Change> change = Optional.empty();
    /** How far the sweep had got when the ground it brings was last not whole yet. */
    private float waited;
    private BoardDark dark = BoardDark.none();

    /** Its fields are painted by {@code zones}. */
    GroundMoods(ZonePainter zones) {
        KeptDarks darks = new KeptDarks();
        Stream.generate(() -> new GroundCoverLayer(darks, zones)).limit(KEPT).forEach(this.layers::add);
    }

    /** The mood the ground was last seen in, under whatever sweeps in over it. */
    private record Shown(GroundPainter.Painted bare, GroundMood mood) {

        GroundPainter.Layout layout() {
            return this.bare.layout();
        }
    }

    /**
     * The ground {@code before} a place's next stage, which has spread {@code far} of the way over it as of {@code seconds} on
     * the wall clock; it waits until it is whole.
     */
    private record Change(GroundPainter.Painted before, double far, OptionalDouble seconds) {
    }

    /** What a paint of the ground is made from: the bare ground, and what lies on it, in {@code light}. */
    record Scene(GroundPainter.Painted bare, GroundCover cover, SceneLight light, GraphicsConfiguration configuration) {

        GroundPainter.Layout layout() {
            return this.bare.layout();
        }

        Scene on(GroundPainter.Painted other) {
            return new Scene(other, this.cover, this.light, this.configuration);
        }
    }

    /**
     * How far a place's stage may have spread by now, 1 for all the way, in how many seconds it does at the least, and what
     * the wall clock says.
     */
    record Spread(double most, double least, double seconds) {

        static Spread of(Optional<PlaceDraw> place) {
            // A scene says at each moment how far: the ground only follows it.
            return place.map(now -> new Spread(now.spread(), now.scene().isPresent() ? 0 : SPREADS, now.seconds()))
                    .orElseGet(() -> new Spread(1, SPREADS, 0));
        }

        /** Whether a scene has begun that has not turned any of the ground yet: a boss's last dark lifts from the old one. */
        boolean isAwaited() {
            return this.least == 0 && this.most <= 0;
        }
    }

    /** Paints {@code scene} in {@code dark} on {@code g2}, which draws in device pixels, a stage that comes as far as {@code spread} says. */
    void paint(Graphics2D g2, Scene scene, BoardDark dark, Spread spread) {
        if (KeptPictures.current().allowance().isOpen()) {
            this.shown.filter(last -> scene.layout().isLaterStageOf(last.layout()))
                    .ifPresent(last -> this.change = Optional.of(new Change(last.bare(), 0, OptionalDouble.empty())));
        }
        // Another level or a board of another size has nothing of the ground before it to show.
        this.change = this.change.filter(last -> dark.isSettled() && scene.layout().isLaterStageOf(last.before().layout())).flatMap(last -> this.goOn(last, scene, dark.mood(), spread));
        if (this.change.isPresent()) {
            this.paintChange(g2, this.change.get(), scene, dark.mood());
        } else {
            this.paintIn(g2, scene, dark);
        }
    }

    /** Forgets what it has shown: the next ground comes at once. */
    void forget() {
        this.shown = Optional.empty();
        this.change = Optional.empty();
    }

    /**
     * The dark as the ground was last painted in it: it comes later than the frame's where its picture was not whole yet.
     * What of a standing thing is ground darkens by this, and so with the ground beside it.
     */
    BoardDark dark() {
        return this.dark;
    }

    /** Whether a place's next stage waits to spread or is spreading. */
    boolean isSpreading() {
        return this.change.isPresent();
    }

    /** The stage before the one that waits to spread or is spreading, and how far that has spread; empty when none does. */
    Optional<PlacePainter.Coming> coming() {
        return this.change.flatMap(last -> last.before().layout().stage().map(before -> new PlacePainter.Coming(before, last.far())));
    }

    /** {@code last} a paint later: it waits for {@code scene}'s ground to be whole, then spreads it; empty once that is done. */
    private Optional<Change> goOn(Change last, Scene scene, GroundMood mood, Spread spread) {
        if (last.seconds().isEmpty()) {
            return Optional.of(this.layOn(scene, mood) ? new Change(last.before(), 0, OptionalDouble.of(spread.seconds())) : last);
        }
        double further = spread.least() > 0 ? last.far() + (spread.seconds() - last.seconds().getAsDouble()) / spread.least() : 1;
        return Optional.of(new Change(last.before(), Math.max(last.far(), Math.min(spread.most(), further)), OptionalDouble.of(spread.seconds())))
                .filter(going -> going.far() < 1);
    }

    private void paintChange(Graphics2D g2, Change change, Scene scene, GroundMood mood) {
        GroundPainter.Layout layout = scene.layout();
        this.shown = Optional.of(new Shown(scene.bare(), mood));
        this.dark = BoardDark.settled(mood);
        g2.drawImage(this.picture(scene.on(change.before()), mood), 0, 0, null);
        if (change.far() > 0) {
            Vec2 from = PlacePainter.spreadsFrom(layout.stage().orElseThrow(),
                    new PlacePainter.Board(layout.scale(), layout.width(), layout.height(), mood.turned()));
            GroundSweep.paint(g2, this.picture(scene, mood), (float) from.x() * layout.scale(), (float) from.y() * layout.scale(), (float) change.far(), layout);
        }
    }

    private void paintIn(Graphics2D g2, Scene scene, BoardDark dark) {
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
        this.shown = Optional.of(new Shown(scene.bare(), under));
        this.dark = BoardDark.settled(under);
        g2.drawImage(this.picture(scene, under), 0, 0, null);
        if (dark.isSettled() || under.equals(dark.mood())) {
            return;
        }
        if (ready) {
            float swept = (dark.swept() - this.waited) / (1 - this.waited);
            this.dark = new BoardDark(under, dark.mood(), swept, dark.x(), dark.y());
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
