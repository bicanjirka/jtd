package td.ui.place;

import td.path.Vec2;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Noise;
import td.ui.paint.Tones;
import td.ui.render.BoardDark;
import td.ui.render.PlaceDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Area;
import java.awt.geom.CubicCurve2D;
import java.awt.geom.Line2D;
import java.util.List;

/** Dunes by the hour: sand blows over them and a worm crawls between them, until time runs back and undoes both. */
final class HourPlace implements Place {

    private static final Color SAND = new Color(0xF2C48C);
    /** The sand's light while time runs back. */
    private static final Color COLD = new Color(0x8CD7E1);
    private static final BasicStroke GUST = new BasicStroke(0.034f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final BasicStroke GRAIN = new BasicStroke(0.032f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final double GUSTS_A_CELL = 0.2;
    private static final int GRAINS = 14;
    /** How many of the longest troughs the worm takes in turn. */
    private static final int WORM_WAYS = 2;
    /** In cells: how far the wind carries a gust past the board before it comes again. */
    private static final double PAST_BOARD = 2.5;

    private final Dunes dunes;
    private final List<Way> ways;
    private final List<Vec2> falls;
    private final double wide;
    private final double tall;

    /** A trough the worm takes, and the small dunes at its ends, which cover {@code under}. */
    private record Way(Dunes.Trough trough, List<SmallDune> ends, List<Area> under) {

        static Way of(Dunes dunes, Dunes.Trough trough) {
            List<SmallDune> ends = dunes.endsOf(trough);
            return new Way(trough, ends, ends.stream().map(SmallDune::covered).toList());
        }
    }

    HourPlace(Site site) {
        this.dunes = new Dunes(site);
        this.ways = this.dunes.troughs().stream().limit(WORM_WAYS).map(trough -> Way.of(this.dunes, trough)).toList();
        this.falls = site.marks();
        this.wide = site.wide();
        this.tall = site.tall();
    }

    @Override
    public void paintRelief(Graphics2D g) {
        this.dunes.paint(g);
        this.ways.forEach(way -> way.ends().forEach(end -> end.paint(g)));
    }

    @Override
    public void paintLife(Graphics2D g, PlaceDraw place, BoardDark dark) {
        double ran = HourTimes.ran(place.seconds());
        double turned = HourTimes.turned(place.seconds());
        if (!this.ways.isEmpty()) {
            Way way = this.ways.get(HourTimes.hour(place.seconds()) % this.ways.size());
            new SandWorm(this.dunes, way.trough(), ran / HourTimes.RUNS, place.life()).paint(g, turned, way.under());
        }
        Color sand = Tones.toward(SAND, COLD, (float) turned);
        g.setStroke(GRAIN);
        g.setColor(ColorAlpha.faded(sand, 0.37 * place.life()));
        this.falls.forEach(at -> fall(g, at, ran));
        g.setStroke(GUST);
        int gusts = (int) (this.wide * this.tall * GUSTS_A_CELL);
        for (int i = 0; i < gusts; i++) {
            g.setColor(ColorAlpha.faded(sand, place.life() * (0.13 + 0.16 * Noise.of(i, 554) + 0.18 * turned)));
            this.gust(g, i, ran);
        }
    }

    private void gust(Graphics2D g, int i, double ran) {
        double span = this.wide + 2 * PAST_BOARD;
        double x = wrapped((ran + 60) * (1.35 + 1.65 * Noise.of(i, 550)) + Noise.of(i, 551) * span, span) - PAST_BOARD;
        double y = Noise.of(i, 552) * this.tall + Math.sin(ran * 0.8 + i) * 0.14;
        double length = 0.6 + Noise.of(i, 553);
        g.draw(new CubicCurve2D.Double(x, y, x + length * 0.35, y - 0.13, x + length * 0.65, y + 0.1, x + length, y));
    }

    /** The thread of sand that falls onto its heap. */
    private static void fall(Graphics2D g, Vec2 at, double ran) {
        for (int i = 0; i < GRAINS; i++) {
            double down = wrapped(ran * (1.1 + 0.3 * Noise.of(i, 560)) + Noise.of(i, 561), 1);
            double x = at.x() + (Noise.of(i, 562) - 0.5) * 0.16 * down;
            double y = at.y() - 1.05 + down * 1.25;
            g.draw(new Line2D.Double(x, y, x, y + 0.1));
        }
    }

    private static double wrapped(double value, double span) {
        return value - Math.floor(value / span) * span;
    }
}
