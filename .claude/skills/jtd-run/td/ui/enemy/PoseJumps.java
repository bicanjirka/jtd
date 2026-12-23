package td.ui.enemy;

import td.enemy.EnemyCatalog;
import td.enemy.Rank;
import td.ui.being.Being;
import td.ui.being.BeingPart;
import td.ui.being.BeingPoint;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * How far the fastest part of each look moves on the screen when its picture changes to the next pose of its stride, for
 * a stride kept in 12 and in 24 poses, walking east, at its lowest and its highest rank: what says how many poses a look
 * needs. Untimed. Lab code.
 * <p>
 * {@code PoseJumps [LOOK,LOOK,...] [zoom=2.16] [most=3]} (every look when none is named, bosses too; a boss in each body
 * {@link BossPoses} has a number for). A part is matched with the nearest of its kind (the same shape, matter and colour) in the next
 * pose, never by its index: parts alike that take each other's place move no further than the eye sees. What a being
 * sheds is matched piece by piece while it is large enough to be seen, and printed apart. A move that more poses do not
 * shorten is a pop, such as a part that ends where the stride wraps, and printed apart too: its design is at fault, not its
 * poses. {@code needs} is 24 where the largest move at 12 poses and the highest rank is over {@code most} pixels;
 * {@code has} is the look's own row, and a row that differs is marked.
 */
public final class PoseJumps {

    private static final int USUAL = Gait.STEPS / 2;
    /** Smaller than this across on the screen, a shed piece is not seen to start or end. */
    private static final double SEEN = 0.5;
    /** A move this share of what it was in half as many poses, or more, is a pop. */
    private static final double POP = 0.75;
    /** A light fainter than this is not seen to come or go. */
    private static final double FAINT = 0.03;

    private PoseJumps() {
    }

    /** The largest move at 12 poses and at 24 of those that more poses shorten, and the largest of those they do not. */
    private record Moves(double usual, double fine, double pop) {
    }

    private record Kind(Class<?> shape, Color color, String matter) {
    }

    public static void main(String[] args) {
        double zoom = EnemyLadders.number(args, "zoom", 2.16);
        double most = EnemyLadders.number(args, "most", 3);
        System.out.printf(Locale.ROOT, "Largest move of a part from one pose to the next, in screen pixels at %.2fx, walking east, "
                + "lowest .. highest rank%n", zoom);
        System.out.printf("%-15s %-16s %-14s %-14s %-14s %-14s %s%n", "look", "radius, px", "12 poses", "24 poses", "shed at 12",
                "pops", "needs / has");
        for (EnemyLadders.Ladder ladder : EnemyLadders.named(args)) {
            double low = ladder.lowRadius() * zoom;
            double high = ladder.highRadius() * zoom;
            Moves lowest = moves(ladder, ladder.low(), low);
            Moves highest = moves(ladder, ladder.high(), high);
            double[] shed = {shedJump(ladder, ladder.low(), low), shedJump(ladder, ladder.high(), high)};
            int needs = Math.max(highest.usual(), shed[1]) > most ? Gait.STEPS : USUAL;
            int has = EnemyBeings.of(ladder.look()).gait().poses();
            System.out.printf(Locale.ROOT, "%-15s %5.1f .. %5.1f   %4.1f .. %4.1f   %4.1f .. %4.1f   %4.1f .. %4.1f   %4.1f .. %4.1f   %d / %d%s%n",
                    ladder.name(), ladder.lowRadius(), ladder.highRadius(), lowest.usual(), highest.usual(),
                    lowest.fine(), highest.fine(), shed[0], shed[1], lowest.pop(), highest.pop(), needs, has, needs == has ? "" : "  <- differs");
        }
    }

    private static Moves moves(EnemyLadders.Ladder ladder, RankLook rank, double radius) {
        double usual = 0;
        double fine = 0;
        double pop = 0;
        for (List<Being> stride : strides(ladder, rank, Gait.STEPS)) {
            for (int step = 0; step < Gait.STEPS; step += 2) {
                double whole = apart(stride, step, step + 2);
                double half = Math.max(apart(stride, step, step + 1), apart(stride, step + 1, step + 2));
                if (half < POP * whole) {
                    usual = Math.max(usual, whole);
                    fine = Math.max(fine, half);
                } else {
                    pop = Math.max(pop, half);
                }
            }
        }
        return new Moves(usual * radius, fine * radius, pop * radius);
    }

    private static double apart(List<Being> stride, int from, int to) {
        Being a = stride.get(from);
        Being b = stride.get(to % stride.size());
        // Both ways: a part that comes from nowhere jumps as one that goes nowhere does.
        return Math.max(farthest(a, b), farthest(b, a));
    }

    private static double shedJump(EnemyLadders.Ladder ladder, RankLook rank, double radius) {
        double most = 0;
        for (List<Being> stride : strides(ladder, rank, USUAL)) {
            for (int pose = 0; pose < USUAL; pose++) {
                Being from = stride.get(pose);
                Being to = stride.get((pose + 1) % USUAL);
                for (int piece = 0; piece < Math.min(from.shed().size(), to.shed().size()); piece++) {
                    BeingPart a = from.shed().get(piece);
                    BeingPart b = to.shed().get(piece);
                    if (Math.min(sizeOf(a), sizeOf(b)) * radius >= SEEN) {
                        most = Math.max(most, apart(points(a, from.hover()), points(b, to.hover()), Double.MAX_VALUE));
                    }
                }
            }
        }
        return most * radius;
    }

    /**
     * The stride of each body {@code ladder}'s look wears, each once: numbers that come round to a body already drawn, where
     * a boss has fewer, build equal beings.
     */
    private static List<List<Being>> strides(EnemyLadders.Ladder ladder, RankLook rank, int poses) {
        return IntStream.range(0, bodies(ladder)).mapToObj(body -> stride(EnemyBeings.of(ladder.look()), rank, body, poses))
                .distinct().toList();
    }

    /** How many numbers {@code ladder}'s look has for its bodies, from 0. */
    private static int bodies(EnemyLadders.Ladder ladder) {
        if (!EnemyBodyLooks.bosses().contains(ladder.look())) {
            return 1;
        }
        // It has arms for the phases of its own fight and no more, where the others draw any number.
        if (ladder.look() == EnemyLook.IMMACULATE) {
            return (EnemyCatalog.builtIn().get(ladder.enemy(), Rank.BOSS).fight().phases().later().size() + 1) * BossPoses.WEARS;
        }
        return BossPoses.BODIES;
    }

    /** One stride of the body numbered {@code body}. */
    private static List<Being> stride(WalkingDesign design, RankLook rank, int body, int poses) {
        return IntStream.range(0, poses)
                .mapToObj(pose -> design.drawn(design.pose(rank).withBody(body).withGait((double) pose / poses))).toList();
    }

    /** The farthest any part of {@code from} is from the nearest of its kind in {@code to}. */
    private static double farthest(Being from, Being to) {
        Map<Kind, List<List<BeingPoint>>> byKind = new HashMap<>();
        for (BeingPart part : to.parts().stream().filter(PoseJumps::shows).toList()) {
            byKind.computeIfAbsent(kindOf(part), _ -> new ArrayList<>()).add(points(part, to.hover()));
        }
        double most = 0;
        for (int i = 0; i < from.parts().size(); i++) {
            BeingPart part = from.parts().get(i);
            if (!shows(part)) {
                continue;
            }
            List<BeingPoint> points = points(part, from.hover());
            // Its own twin is most often the nearest: asked first, it cuts the search among the others short.
            double nearest = i < to.parts().size() && shows(to.parts().get(i)) && kindOf(to.parts().get(i)).equals(kindOf(part))
                    ? apart(points, points(to.parts().get(i), to.hover()), Double.MAX_VALUE) : Double.MAX_VALUE;
            List<List<BeingPoint>> others = byKind.getOrDefault(kindOf(part), List.of());
            for (int k = 0; k < others.size() && nearest > most; k++) {
                nearest = Math.min(nearest, apart(points, others.get(k), nearest));
            }
            if (nearest < Double.MAX_VALUE) {
                most = Math.max(most, nearest);
            }
        }
        return most;
    }

    /** How far the farthest point of {@code a} is from the nearest of {@code b}, on the screen; once over {@code enough}, that. */
    private static double apart(List<BeingPoint> a, List<BeingPoint> b, double enough) {
        double farthest = 0;
        for (int i = 0; i < a.size() && farthest < enough; i++) {
            double nearest = Double.MAX_VALUE;
            for (BeingPoint to : b) {
                nearest = Math.min(nearest, Math.hypot(to.x() - a.get(i).x(), to.screenY() - a.get(i).screenY()));
            }
            farthest = Math.max(farthest, nearest);
        }
        return farthest;
    }

    private static boolean shows(BeingPart part) {
        return !(part instanceof BeingPart.Halo halo) || halo.alpha() >= FAINT;
    }

    private static Kind kindOf(BeingPart part) {
        return switch (part) {
            case BeingPart.Ball ball -> new Kind(BeingPart.Ball.class, ball.color(), ball.material() + " " + ball.face().isPresent());
            case BeingPart.Limb limb -> new Kind(BeingPart.Limb.class, limb.color(), limb.material().name());
            case BeingPart.Plate plate -> new Kind(BeingPart.Plate.class, plate.front(), "");
            case BeingPart.Veil veil -> new Kind(BeingPart.Veil.class, veil.color(), "");
            case BeingPart.Halo halo -> new Kind(BeingPart.Halo.class, halo.color(), "");
            case BeingPart.Mark mark -> new Kind(BeingPart.Mark.class, mark.color(), "");
            case BeingPart.Facet facet -> new Kind(BeingPart.Facet.class, facet.color(), facet.finish().name());
            case BeingPart.Band band -> new Kind(BeingPart.Band.class, band.color(), "");
            case BeingPart.Bend bend -> new Kind(BeingPart.Bend.class, bend.color(), "");
        };
    }

    /** How large {@code piece} is, half across. */
    private static double sizeOf(BeingPart piece) {
        return switch (piece) {
            case BeingPart.Ball ball -> ball.radius();
            case BeingPart.Limb limb -> Math.max(limb.fromRadius(), limb.toRadius());
            case BeingPart.Halo halo -> halo.radius();
            case BeingPart.Plate plate -> Math.max(plate.across().length(), plate.up().length());
            case BeingPart.Veil veil -> Math.max(veil.across().length(), veil.up().length());
            case BeingPart.Mark mark -> mark.width();
            case BeingPart.Band band -> Math.max(band.from().radius(), band.to().radius());
            case BeingPart.Bend bend -> bend.path().getFirst().radius();
            case BeingPart.Facet facet -> facet.corners().stream()
                    .mapToDouble(corner -> Math.hypot(corner.x() - facet.middle().x(), corner.z() - facet.middle().z())).max().orElse(0);
        };
    }

    /** The points of {@code part} whose move is its own: a ball's middle, a limb's ends, a wing's and a plate's tips. */
    private static List<BeingPoint> points(BeingPart part, double hover) {
        List<BeingPoint> points = switch (part) {
            case BeingPart.Ball ball -> List.of(ball.at());
            case BeingPart.Limb limb -> List.of(limb.from(), limb.to());
            case BeingPart.Plate plate -> tips(plate.middle(), plate.across(), plate.up());
            case BeingPart.Veil veil -> tips(veil.middle(), veil.across(), veil.up());
            case BeingPart.Halo halo -> List.of(halo.at());
            case BeingPart.Mark mark -> mark.path();
            case BeingPart.Facet facet -> facet.corners();
            case BeingPart.Band band -> List.of(band.from().at(), band.to().at());
            case BeingPart.Bend bend -> bend.path().stream().map(BeingPart.Knot::at).toList();
        };
        return points.stream().map(point -> new BeingPoint(point.x(), point.y(), point.z() + hover)).toList();
    }

    private static List<BeingPoint> tips(BeingPoint middle, BeingPoint across, BeingPoint up) {
        List<BeingPoint> tips = new ArrayList<>();
        for (BeingPoint half : List.of(across, up)) {
            for (int end = -1; end <= 1; end += 2) {
                tips.add(new BeingPoint(middle.x() + end * half.x(), middle.y() + end * half.y(), middle.z() + end * half.z()));
            }
        }
        return tips;
    }
}
