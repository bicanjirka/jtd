package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.ui.render.BodyRow;
import td.ui.render.EnemyBeltDraw;
import td.ui.render.PlacedDraw;
import td.ui.render.RuneMark;
import td.ui.render.RuneSignDraw;
import td.ui.render.SilenceMarkDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Describes the signs of a live enemy's statuses that are symbols rather than art on its body: the belt before its
 * feet, and the Silence mark and a rune's count over its head. Each returns {@code null} when there is nothing to draw.
 */
final class EnemySignFrameBuilder {

    /** The belt's row stands before the feet, at least this share of a symbol below them so it never hides them. */
    private static final float ROW_BELOW_SYMBOL_SHARE = 0.8f;
    private static final float ROW_BELOW_BODY_SHARE = 0.6f;
    private static final float ROW_BELOW_CELL_SHARE = 0.05f;
    private static final float SILENCE_MARK_GAP = 4f;
    /** The zoom a frame is laid out for: a symbol is no larger at any other, so nothing it makes room for overlaps. */
    private static final double LAYOUT_ZOOM = 1.0;

    private EnemySignFrameBuilder() {
    }

    /**
     * Over the head, clear of the badge row: its height is a share of the cell, which the painter raises to its least
     * size on screen.
     */
    static SilenceMarkDraw silence(DefinedEnemyMob mob, Set<EffectKind> active, float x, float y, float above,
            float visibility, int gameTime, double interpolationAlpha) {
        if (!active.contains(EffectKind.SILENCED)) {
            return null;
        }
        float cell = mob.cellSize();
        float top = above + EnemyBadgeFrameBuilder.rowHeight(cell);
        float laidOut = BeltDetail.symbolHeight(cell, LAYOUT_ZOOM);
        return new SilenceMarkDraw(x, y - top - SILENCE_MARK_GAP - laidOut / 2f, BeltDetail.symbolHeightInCells(cell),
                SignNews.swell(SignNews.landing(mob, EffectKind.SILENCED, gameTime, interpolationAlpha)),
                seen(visibility) * (1f - SignNews.ending(mob, EffectKind.SILENCED)));
    }

    /**
     * Over the head, above Silence's mark when that shows: how far {@code mob}'s Toll has counted toward the next strike
     * of a rune that reaches it, as {@code mark} says; {@code null} without one.
     */
    static RuneSignDraw rune(DefinedEnemyMob mob, RuneMark mark, Set<EffectKind> active, float x, float y, float above,
            float visibility) {
        if (mark == null) {
            return null;
        }
        float cell = mob.cellSize();
        float laidOut = BeltDetail.symbolHeight(cell, LAYOUT_ZOOM);
        float top = above + EnemyBadgeFrameBuilder.rowHeight(cell) + SILENCE_MARK_GAP + laidOut / 2f
                + (active.contains(EffectKind.SILENCED) ? laidOut + SILENCE_MARK_GAP : 0f);
        return new RuneSignDraw(x, y - top, BeltDetail.symbolHeightInCells(cell), mark, seen(visibility));
    }

    /**
     * The belt of {@code mob}'s marks and weaknesses, its row centred before the feet at {@code x, y}; {@code focus} is
     * what the selected tower applies and {@code uncapped} whether the player inspects this enemy.
     */
    static EnemyBeltDraw belt(DefinedEnemyMob mob, Set<EffectKind> active, Set<EffectKind> focus, boolean uncapped,
            float x, float y, float visibility, int gameTime, double interpolationAlpha) {
        List<SignBelt.Worn> worn = new ArrayList<>(0);
        for (EffectKind kind : active) {
            if (SignPlace.of(kind) == SignPlace.BELT) {
                worn.add(new SignBelt.Worn(kind, mob.effectStacks(kind), SignNews.settled(mob.moments().ticksSinceEffectGained(kind, gameTime), interpolationAlpha),
                        mob.appearance().timeLeftShare(kind)));
            }
        }
        if (worn.isEmpty()) {
            return null;
        }
        SignBelt belt = SignBelt.of(worn, focus, uncapped);
        return new EnemyBeltDraw(x, y + rowBelow(mob.getBodyScale(), mob.cellSize()), seen(visibility), belt.signs(),
                belt.piled(), uncapped, Float.MAX_VALUE);
    }

    /** An enemy's belt, the row its body is painted at and how high on screen that body begins, its badge included. */
    record Placed(EnemyBeltDraw belt, BodyRow row, float top) {
    }

    /** Adds {@code belts} to {@code into}, each at its enemy's row and knowing the room it has. */
    static void place(List<Placed> belts, List<PlacedDraw> into) {
        for (int i = 0; i < belts.size(); i++) {
            into.add(belts.get(i).row().place(cleared(belts, i)));
        }
    }

    /**
     * The {@code index}th of {@code belts}, saying how tall its symbols may be before they run into a neighbour's or onto the head
     * of the one before it. The zoom decides how tall they are, so whether they fit is the painter's to say.
     */
    static EnemyBeltDraw cleared(List<Placed> belts, int index) {
        EnemyBeltDraw belt = belts.get(index).belt();
        float clears = Float.MAX_VALUE;
        for (int i = 0; i < belts.size(); i++) {
            if (i != index) {
                clears = Math.min(clears, clearOf(belt, belts.get(i), clears));
            }
        }
        return belt.withClears(clears);
    }

    /**
     * The symbol height at which {@code belt} touches {@code other}: side by side or one over the other, whichever leaves
     * more room; {@code most} as soon as it is sure to be more than that.
     */
    private static float clearOf(EnemyBeltDraw belt, Placed other, float most) {
        float lower = other.belt().y() - belt.y();
        float upright = lower > 0f ? Math.max(0f, 2f * (other.top() - belt.y())) : -lower;
        if (upright >= most) {
            return most;
        }
        float aside = other.belt().x() - belt.x();
        float reach = aside > 0f ? belt.rightReach() + other.belt().leftReach() : belt.leftReach() + other.belt().rightReach();
        return Math.max(Math.abs(aside) / reach, upright);
    }

    /** How far the belt's row lies below the feet of a body of {@code scale} on a board of {@code cell}. */
    private static float rowBelow(float scale, float cell) {
        return Math.max(ROW_BELOW_SYMBOL_SHARE * BeltDetail.symbolHeight(cell, LAYOUT_ZOOM),
                ROW_BELOW_BODY_SHARE * scale + ROW_BELOW_CELL_SHARE * cell);
    }

    /** How far below the feet the belt reaches, for what is laid out under it. */
    static float beltBottom(DefinedEnemyMob mob) {
        return rowBelow(mob.getBodyScale(), mob.cellSize()) + BeltDetail.symbolHeight(mob.cellSize(), LAYOUT_ZOOM) / 2f;
    }

    /** A hidden enemy's signs stay faint, as its badge row does, never gone: nothing new is told by them. */
    private static float seen(float visibility) {
        return Math.max(visibility, EnemyBadgeFrameBuilder.HIDDEN_ROW_ALPHA);
    }
}
