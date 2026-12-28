package td.ui.enemy;

import td.ui.render.BodyRow;
import td.ui.render.EnemyBarsDraw;
import td.ui.render.EnemyBeltDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyOverlayDraw;
import td.ui.render.PlacedDraw;
import td.ui.render.RankBadge;
import td.ui.render.RankBadgeDraw;
import td.ui.render.TowerSpriteDraw;

import java.util.ArrayList;
import java.util.List;

/**
 * Parts what the enemies of a crowd carry once all of them are laid out: bars that would touch step down a row, and
 * chevrons that lie on a neighbour's body go. Each comes and goes with the room there is, so nothing jumps as they walk.
 */
final class EnemyCrowdFrameBuilder {

    /** The gap between two plates, in board pixels, from which a bar begins to step down and at which it has. */
    private static final float ROOM = 2.5f;
    private static final float NO_ROOM = 0.8f;
    /** How far apart two bars are, against their width, when one lies over the other, and when they are side by side. */
    private static final float OVER = 0.45f;
    private static final float BESIDE = 0.75f;

    private final List<EnemyHiddenFrameBuilder.Living> living = new ArrayList<>();
    private final List<EnemySignFrameBuilder.Placed> belts = new ArrayList<>();
    private final List<Bars> bars = new ArrayList<>();
    private final List<Badge> badges = new ArrayList<>();

    /** An enemy's bars, with the row its body is painted at. */
    private record Bars(EnemyBarsDraw draw, BodyRow row) {
    }

    /** An enemy's badge of rank, with the row its body is painted at. */
    private record Badge(RankBadgeDraw draw, BodyRow row) {
    }

    void addBody(EnemyBodyDraw body, BodyRow row) {
        this.living.add(new EnemyHiddenFrameBuilder.Living(body, row));
    }

    /** Adds {@code belt}, unless there is none, of an enemy whose body and badge begin at {@code top} on screen. */
    void addBelt(EnemyBeltDraw belt, BodyRow row, float top) {
        if (belt != null) {
            this.belts.add(new EnemySignFrameBuilder.Placed(belt, row, top));
        }
    }

    void addBars(EnemyBarsDraw draw, BodyRow row) {
        if (draw != null) {
            this.bars.add(new Bars(draw, row));
        }
    }

    void addBadge(RankBadgeDraw draw, BodyRow row) {
        if (draw != null) {
            this.badges.add(new Badge(draw, row));
        }
    }

    /** Adds to {@code into} the belts and bars as built, before any made room for another. */
    void addUnparted(List<EnemyOverlayDraw> into) {
        for (EnemySignFrameBuilder.Placed placed : this.belts) {
            into.add(placed.belt());
        }
        for (Bars placed : this.bars) {
            into.add(placed.draw());
        }
    }

    /** Adds to {@code into} all that the crowd carries, parted, and the outlines of those that it or {@code towers} hide. */
    void place(List<TowerSpriteDraw> towers, int scale, List<PlacedDraw> into) {
        List<EnemyHiddenFrameBuilder.Cover> covers = EnemyHiddenFrameBuilder.covers(this.living, towers, scale);
        for (Badge badge : this.badges) {
            RankBadgeDraw draw = badge.draw();
            into.add(badge.row().place(isChevron(draw) ? draw.faded(clearOfBodies(draw, covers)) : draw));
        }
        EnemySignFrameBuilder.place(this.belts, into);
        List<EnemyBarsDraw> before = new ArrayList<>(this.bars.size());
        for (Bars placed : this.bars) {
            EnemyBarsDraw stepped = steppedDown(placed.draw(), before);
            before.add(stepped);
            into.add(placed.row().place(stepped));
        }
        EnemyHiddenFrameBuilder.add(this.living, covers, into);
    }

    /**
     * {@code bars} a row down, or part of one, where those {@code before} them, already in their places, leave no room
     * beside them. One lying over another stays: in a packed file they would step down into a ladder.
     */
    static EnemyBarsDraw steppedDown(EnemyBarsDraw bars, List<EnemyBarsDraw> before) {
        float most = 0f;
        for (int i = 0; i < before.size(); i++) {
            EnemyBarsDraw other = before.get(i);
            float level = 1f - Math.abs(bars.y() - other.y()) / other.height();
            if (level > 0f) {
                float wide = (bars.width() + other.width()) / 2f;
                float apart = Math.abs(bars.x() - other.x());
                float crowded = Math.clamp((ROOM - (apart - wide - 2f * EnemyBarsDraw.RIM)) / (ROOM - NO_ROOM), 0f, 1f);
                float beside = Math.clamp((apart / wide - OVER) / (BESIDE - OVER), 0f, 1f);
                most = Math.max(most, level * crowded * beside * other.height());
            }
        }
        return most > 0f ? bars.lowered(most) : bars;
    }

    private static boolean isChevron(RankBadgeDraw badge) {
        return badge.badge() == RankBadge.ONE_CHEVRON || badge.badge() == RankBadge.TWO_CHEVRON;
    }

    /** How much of {@code badge} lies clear of the bodies of others; a boss is so large that it reads on one. */
    private static float clearOfBodies(RankBadgeDraw badge, List<EnemyHiddenFrameBuilder.Cover> covers) {
        float covered = 0f;
        for (int i = 0; i < covers.size(); i++) {
            EnemyHiddenFrameBuilder.Cover cover = covers.get(i);
            if (!cover.great()) {
                covered = Math.max(covered, cover.at(badge.x(), badge.y()));
            }
        }
        return 1f - covered;
    }
}
