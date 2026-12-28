package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;

import java.awt.BasicStroke;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The narrow lanes people have walked from door to door: the shortest that join the doors, the kept hive, the city and the
 * landing, and never cross a road. Where two meet they run on into one another in one bend, and a third comes in from the side.
 */
final class VillageLanes {

    private static final double WIDE = 0.12;
    /** In cells: how near a road of the game a lane may come, and how long one may be. */
    private static final double CLEAR_OF_ROAD = 0.42;
    private static final double LONGEST = 3.05;
    /** How far a lane bows, and how far it holds the direction it leaves an end in, by its length. */
    private static final double BOW = 0.14;
    private static final double HELD = 0.24;

    private final HiveMap map;
    private final List<Vec2> ends = new ArrayList<>();
    private final List<Link> links;

    /** A lane from one of the ends to another. */
    private record Link(int from, int to, double length) {

        /** The end it leads to from {@code end}, or {@code end} itself where it does not lead from there. */
        private int across(int end) {
            return end == this.from ? this.to : end == this.to ? this.from : end;
        }
    }

    VillageLanes(HiveMap map) {
        this.map = map;
        map.all(LandmarkKind.HOUSE, LandmarkKind.MILL, LandmarkKind.CITY).forEach(at -> this.ends.add(HiveMap.foot(at)));
        map.all(LandmarkKind.VILLAGE_HIVE).forEach(hive -> this.ends.add(HiveMap.middle(hive)));
        map.all(LandmarkKind.POND).forEach(pond -> this.ends.add(HiveMap.foot(pond)));
        this.links = this.joined();
    }

    /** All of them as one shape. */
    Shape trodden() {
        Path2D.Double all = new Path2D.Double();
        for (Link link : this.links) {
            Vec2 a = this.ends.get(link.from());
            Vec2 b = this.ends.get(link.to());
            Vec2 out = this.leaving(link.from(), link.to());
            Vec2 in = this.leaving(link.to(), link.from());
            double held = HELD * link.length();
            all.moveTo(a.x(), a.y());
            all.curveTo(a.x() + out.x() * held, a.y() + out.y() * held, b.x() + in.x() * held, b.y() + in.y() * held, b.x(), b.y());
        }
        return new BasicStroke((float) WIDE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(all);
    }

    private List<Link> joined() {
        List<Link> possible = new ArrayList<>();
        for (int a = 0; a < this.ends.size(); a++) {
            for (int b = a + 1; b < this.ends.size(); b++) {
                Link link = new Link(a, b, Math.hypot(this.ends.get(a).x() - this.ends.get(b).x(), this.ends.get(a).y() - this.ends.get(b).y()));
                if (link.length() < LONGEST && this.isClearOfRoads(this.ends.get(a), this.ends.get(b))) {
                    possible.add(link);
                }
            }
        }
        possible.sort(Comparator.comparingDouble(Link::length));
        int[] group = new int[this.ends.size()];
        for (int i = 0; i < group.length; i++) {
            group[i] = i;
        }
        List<Link> kept = new ArrayList<>();
        for (Link link : possible) {
            int from = group[link.from()];
            int to = group[link.to()];
            if (from != to) {
                for (int i = 0; i < group.length; i++) {
                    group[i] = group[i] == to ? from : group[i];
                }
                kept.add(link);
            }
        }
        return kept;
    }

    private boolean isClearOfRoads(Vec2 a, Vec2 b) {
        Vec2 bow = this.bow(a, b);
        for (double t = 0; t <= 1; t += 0.05) {
            double x = (1 - t) * (1 - t) * a.x() + 2 * t * (1 - t) * bow.x() + t * t * b.x();
            double y = (1 - t) * (1 - t) * a.y() + 2 * t * (1 - t) * bow.y() + t * t * b.y();
            if (this.map.gap(x, y) <= CLEAR_OF_ROAD) {
                return false;
            }
        }
        return true;
    }

    /** Which way the lane to {@code to} leaves {@code from}: straight across from the one it runs on from, else in its own bow. */
    private Vec2 leaving(int from, int to) {
        int before = this.runsOnFrom(from, to);
        Vec2 at = this.ends.get(from);
        Vec2 on = this.ends.get(to);
        if (before == from || this.runsOnFrom(from, before) != to) {
            return toward(at, this.bow(at, on));
        }
        Vec2 ahead = toward(at, on);
        Vec2 back = toward(at, this.ends.get(before));
        return toward(back, ahead);
    }

    /** Of the ends that lanes lead to from {@code at}, the one most nearly opposite {@code to}; {@code at} itself where there is no other. */
    private int runsOnFrom(int at, int to) {
        Vec2 ahead = toward(this.ends.get(at), this.ends.get(to));
        int most = at;
        double least = Double.MAX_VALUE;
        for (Link link : this.links) {
            int end = link.across(at);
            if (end != at && end != to) {
                Vec2 way = toward(this.ends.get(at), this.ends.get(end));
                double alike = way.x() * ahead.x() + way.y() * ahead.y();
                if (alike < least) {
                    least = alike;
                    most = end;
                }
            }
        }
        return most;
    }

    /** The point a lane from {@code a} to {@code b} is drawn toward, away from the pond. */
    private Vec2 bow(Vec2 a, Vec2 b) {
        double x = (a.x() + b.x()) / 2;
        double y = (a.y() + b.y()) / 2;
        double aside = BOW;
        for (Landmark pond : this.map.all(LandmarkKind.POND)) {
            Vec2 middle = HiveMap.middle(pond);
            aside *= (a.y() - b.y()) * (middle.x() - x) + (b.x() - a.x()) * (middle.y() - y) > 0 ? -1 : 1;
        }
        return new Vec2(x + (a.y() - b.y()) * aside, y + (b.x() - a.x()) * aside);
    }

    private static Vec2 toward(Vec2 from, Vec2 to) {
        double length = Math.max(1e-6, Math.hypot(to.x() - from.x(), to.y() - from.y()));
        return new Vec2((to.x() - from.x()) / length, (to.y() - from.y()) / length);
    }
}
