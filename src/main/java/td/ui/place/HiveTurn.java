package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.render.SceneryDraw;

import java.awt.Graphics2D;
import java.util.function.DoubleConsumer;

/**
 * How what stands on the hive's place turns from one stage to the next: most of it from the one look into the other as the
 * ground passes it, and in the scene that turns the place over the gate, the barricade and the amber by a motion of their own.
 */
final class HiveTurn {

    /** A piece as it was before and as it is now, each painted as strongly as it is asked to. */
    record Looks(DoubleConsumer before, DoubleConsumer now) {
    }

    private HiveTurn() {
    }

    /** Paints {@code looks} one over the other, {@code turned} of the way: the new one comes whole before the old one goes. */
    static void blend(double turned, Looks looks) {
        if (turned < 1) {
            looks.before().accept(Math.min(1, 2 - 2 * turned));
        }
        if (turned > 0) {
            looks.now().accept(Math.min(1, 2 * turned));
        }
    }

    /**
     * Paints {@code piece} {@code seconds} into the scene in which the hive wakes, which the ground has passed {@code turned} of
     * the way.
     */
    static void paint(Graphics2D g, SceneryDraw piece, double seconds, double turned, Looks looks) {
        Landmark at = piece.piece().landmark();
        boolean isBack = piece.part() == SceneryDraw.Part.BACK;
        LandmarkKind kind = at.kind();
        if (kind == LandmarkKind.CITY) {
            city(g, at, isBack, seconds, looks);
        } else if (kind == LandmarkKind.CHAMBER) {
            amber(g, at, isBack, seconds, looks);
        } else if (kind == LandmarkKind.BARRICADE) {
            double since = seconds - TurnTimes.BARS_BREAK;
            if (since < 0) {
                looks.before().accept(1);
            } else {
                atFoot(g, at, () -> RoadBars.breaking(g, at.tall(), since));
            }
        } else {
            blend(turned, looks);
        }
    }

    /** The gate shuts, and its lintel is behind whoever comes there from then on; then the windows come on. */
    private static void city(Graphics2D g, Landmark at, boolean isBack, double seconds, Looks looks) {
        double lit = TurnTimes.cityLit(seconds);
        if (isBack) {
            looks.before().accept(1);
            atFoot(g, at, () -> HiveCity.shut(g, TurnTimes.gateShut(seconds)));
            looks.now().accept(lit);
        } else if (lit < 1) {
            looks.before().accept(1);
            looks.now().accept(lit);
        } else {
            looks.now().accept(1);
        }
    }

    /** The lump begins to glow round a plug that stays dull, and that bursts. */
    private static void amber(Graphics2D g, Landmark at, boolean isBack, double seconds, Looks looks) {
        if (isBack) {
            looks.before().accept(1);
        } else {
            looks.now().accept(TurnTimes.amberWoken(seconds));
            atFoot(g, at, () -> HiveAmber.burst(g, TurnTimes.amberOpen(seconds), TurnTimes.sinceAmberOpened(seconds)));
        }
    }

    private static void atFoot(Graphics2D g, Landmark at, Runnable painting) {
        Vec2 foot = HiveMap.foot(at);
        g.translate(foot.x(), foot.y());
        painting.run();
        g.translate(-foot.x(), -foot.y());
    }
}
