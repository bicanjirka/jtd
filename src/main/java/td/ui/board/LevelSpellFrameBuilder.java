package td.ui.board;

import td.board.BoardGeometry;
import td.board.Landmark;
import td.board.LandmarkKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.path.Vec2;
import td.spell.AmberMark;
import td.spell.ArcherMark;
import td.spell.BreachMark;
import td.spell.HoneyMark;
import td.spell.LevelSpellMark;
import td.spell.MoraleMark;
import td.spell.SpellGround;
import td.spell.SplashMark;
import td.tower.Tower;
import td.ui.enemy.Drenching;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BodyRow;
import td.ui.render.BreachDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.MoraleDraw;
import td.ui.render.PlacedDraw;
import td.ui.render.Scenery;
import td.ui.render.Underpasses;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes what a level's own spells hold: each Morale as the discs that travel round whom it lifts or
 * breaks, and each breach as the floor shattering, the taken dragged down its middle, the crust growing back, and
 * each coming up again where it walks in; those of the hive are {@link HiveSpellFrameBuilder}'s. Keeps nothing between
 * frames.
 */
final class LevelSpellFrameBuilder {

    /** How far out of a body's middle Morale's discs lie and how high they travel, in bodies, and the least of a body. */
    private static final float ENEMY_REACH = 1.6f;
    private static final float ENEMY_HEIGHT = 2.6f;
    private static final float LEAST_BODY = 7f;
    /** The same of a tower, in cells. */
    private static final float TOWER_REACH = 0.6f;
    private static final float TOWER_HEIGHT = 0.8f;
    /** How far off a body's row its two halves are placed, in board pixels: behind and before that body alone. */
    private static final float ROW_ASIDE = 0.5f;
    /** How long a breach takes to shatter the floor, and to drag what it took down its middle. */
    private static final float CRACK_TICKS = MomentLength.FLICKER.ticks();
    private static final float FALL_TICKS = MomentLength.LONG.ticks();
    /** When the crust starts to grow back, ahead of whoever walks up to the hole next, how long it takes, and to fade. */
    private static final float GROW_FROM_TICKS = MomentLength.QUICK.ticks();
    private static final float GROW_TICKS = MomentLength.SLOW.ticks();
    private static final float FADE_TICKS = MomentLength.BEAT.ticks();
    /** How long the taken take to climb out where they come back. */
    private static final float RISE_TICKS = MomentLength.SHORT.ticks();
    /** How long before they climb out the floor there opens, and how long after it takes to close. */
    private static final float MOUTH_LEAD_TICKS = MomentLength.FLICKER.ticks();
    private static final float MOUTH_CLOSE_TICKS = MomentLength.BEAT.ticks();
    /** As far as they rise while still away. */
    private static final float ALL_BUT_RISEN = 0.999f;

    private LevelSpellFrameBuilder() {
    }

    /** The water a body on {@code ground} may stand in: its pond, and what a splash among {@code marks} has thrown out of that. */
    static Drenching drenching(List<LevelSpellMark> marks, SpellGround ground, int gameTime, double interpolationAlpha) {
        Drenching water = Drenching.none();
        for (Landmark landmark : ground.landmarks()) {
            if (landmark.kind() == LandmarkKind.POND) {
                water = Drenching.of(ground.middleOf(landmark), landmark.wide(), landmark.tall(), ground.board().scale());
            }
        }
        for (LevelSpellMark mark : marks) {
            switch (mark) {
                case SplashMark splash -> {
                    return water.under(HiveSpellFrameBuilder.splash(splash, ground.board(), gameTime, interpolationAlpha));
                }
                case MoraleMark _, BreachMark _, AmberMark _, HoneyMark _, ArcherMark _ -> {
                }
            }
        }
        return water;
    }

    /** The draws of {@code standing}, with their places in the paint order as {@code marks} pass over them. */
    static List<PlacedDraw> passed(Scenery standing, List<LevelSpellMark> marks, BoardGeometry board, int gameTime,
                                   double interpolationAlpha) {
        for (LevelSpellMark mark : marks) {
            switch (mark) {
                case HoneyMark honey -> {
                    return standing.under(HiveSpellFrameBuilder.sheet(honey, board, gameTime + interpolationAlpha));
                }
                case MoraleMark _, BreachMark _, AmberMark _, ArcherMark _, SplashMark _ -> {
                }
            }
        }
        return standing.draws();
    }

    /**
     * The draws of {@code marks} on {@code ground}, which is {@code opened} or not, among {@code enemies} on tick
     * {@code gameTime}, those on an enemy hidden with it where it is in {@code underpasses}.
     */
    static List<PlacedDraw> of(List<LevelSpellMark> marks, SpellGround ground, EnemyMob[] enemies, Underpasses underpasses,
                               boolean opened, int gameTime, double interpolationAlpha) {
        if (marks.isEmpty()) {
            return List.of();
        }
        BoardGeometry board = ground.board();
        List<PlacedDraw> placed = new ArrayList<>(2 * marks.size());
        for (LevelSpellMark mark : marks) {
            switch (mark) {
                case MoraleMark morale -> addMorale(placed, morale, board, underpasses, gameTime, interpolationAlpha);
                case BreachMark breach -> placed.add(breach(breach, board, opened, gameTime, interpolationAlpha));
                case AmberMark amber -> HiveSpellFrameBuilder.addAmber(placed, amber, board, underpasses, gameTime, interpolationAlpha);
                case HoneyMark honey -> HiveSpellFrameBuilder.addHoney(placed, honey, board, enemies, gameTime, interpolationAlpha);
                case ArcherMark archers -> placed.add(HiveSpellFrameBuilder.loft(archers, ground, gameTime, interpolationAlpha));
                case SplashMark splash -> HiveSpellFrameBuilder.addSplash(placed, splash, board, gameTime, interpolationAlpha);
            }
        }
        return placed;
    }

    private static void addMorale(List<PlacedDraw> placed, MoraleMark mark, BoardGeometry board, Underpasses underpasses, int gameTime,
                                  double interpolationAlpha) {
        float seconds = (float) (gameTime - mark.from() + interpolationAlpha) / TickRate.TICKS_PER_SECOND;
        float length = (float) (mark.until() - mark.from()) / TickRate.TICKS_PER_SECOND;
        if (mark.enemy().isPresent()) {
            EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(mark.enemy().get(), interpolationAlpha);
            float size = Math.max(mark.enemy().get().getBodyScale(), LEAST_BODY);
            addMorale(placed, body.x(), body.y(), EnemyFrameBuilder.rowOf(mark.enemy().get(), body, underpasses), ENEMY_REACH * size, ENEMY_HEIGHT * size, false,
                    seconds, length, board.scale());
        } else if (mark.tower().isPresent()) {
            Tower tower = mark.tower().get();
            addMorale(placed, tower.getX(), tower.getY(), BodyRow.open(tower.getY()), TOWER_REACH * board.scale(),
                    TOWER_HEIGHT * board.scale(), true, seconds, length, board.scale());
        }
    }

    /** Both halves of one: the far one just behind what stands at {@code row}, the near one just before it. */
    private static void addMorale(List<PlacedDraw> placed, float x, float y, BodyRow row, float radius, float height,
                                  boolean lifts, float seconds, float length, float cell) {
        placed.add(row.place(new MoraleDraw(x, y, radius, height, lifts, false, seconds, length, cell), -ROW_ASIDE));
        placed.add(row.place(new MoraleDraw(x, y, radius, height, lifts, true, seconds, length, cell), ROW_ASIDE));
    }

    /** The draw of {@code breach} on {@code board}, whose ground is {@code opened} or not, on tick {@code gameTime}. */
    private static PlacedDraw breach(BreachMark breach, BoardGeometry board, boolean opened, int gameTime, double interpolationAlpha) {
        float since = (float) (gameTime - breach.from() + interpolationAlpha);
        float away = breach.until() - breach.from();
        float crack = Math.clamp(since / CRACK_TICKS, 0f, 1f);
        float fall = Math.clamp(since / FALL_TICKS, 0f, 1f);
        float grow = Math.clamp((since - GROW_FROM_TICKS) / GROW_TICKS, 0f, 1f);
        float fade = Math.clamp((since - away) / FADE_TICKS, 0f, 1f);
        // Risen in full only once they are back among the walkers, never a frame early or late.
        float rise = anyAway(breach) ? Math.clamp((since - away + RISE_TICKS) / RISE_TICKS, 0f, ALL_BUT_RISEN) : 1f;
        // The floor opens where they come back a moment before they climb out, and closes after them.
        float opening = Math.clamp((since - away + RISE_TICKS + MOUTH_LEAD_TICKS) / MOUTH_LEAD_TICKS, 0f, 1f);
        float closing = Math.clamp((since - away) / MOUTH_CLOSE_TICKS, 0f, 1f);
        float mouth = (float) (Easing.out(opening) * (1 - Easing.inOut(closing)));
        List<EnemyBodyDraw> falling = new ArrayList<>(fall < 1 ? breach.taken().size() : 0);
        List<EnemyBodyDraw> rising = new ArrayList<>(mouth > 0 ? breach.taken().size() : 0);
        for (BreachMark.Taken taken : breach.taken()) {
            if (fall >= 1 && mouth <= 0) {
                break;
            }
            EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(taken.enemy(), interpolationAlpha);
            if (fall < 1) {
                falling.add(at(body, taken.stood().x(), taken.stood().y(), body.headingRadians()));
            }
            // One whose lane starts off the board walks in as any arrival does.
            Vec2 back = taken.back().position();
            if (mouth > 0 && board.containsPoint(back.x(), back.y())) {
                rising.add(at(body, back.x(), back.y(), taken.back().facingRadians()));
            }
        }
        int seed = breach.from() * 31 + (int) breach.at().x() * 7 + (int) breach.at().y();
        return PlacedDraw.of(new BreachDraw((float) breach.at().x(), (float) breach.at().y(), breach.radius(),
                seed, crack, fall, grow, fade, mouth, rise, opened, falling, rising, board.scale()), (float) breach.at().y());
    }

    private static boolean anyAway(BreachMark breach) {
        for (BreachMark.Taken taken : breach.taken()) {
            if (taken.enemy().accept(EnemyMobVisitor.AS_DEFINED).appearance().errand().isAway()) {
                return true;
            }
        }
        return false;
    }

    /** {@code body} standing at {@code x}, {@code y}, facing {@code heading}. */
    private static EnemyBodyDraw at(EnemyBodyDraw body, double x, double y, double heading) {
        return body.at((float) x, (float) y, heading);
    }
}
