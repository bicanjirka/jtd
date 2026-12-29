package td.ui.board;

import td.board.BoardGeometry;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.Footing;
import td.path.ArcLengthPath;
import td.path.Lane;
import td.path.Vec2;
import td.spell.AmberMark;
import td.spell.AmberSpell;
import td.spell.ArcherMark;
import td.spell.HoneyMark;
import td.spell.SpellGround;
import td.spell.SplashMark;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.AmberDraw;
import td.ui.render.AmberTakeDraw;
import td.ui.render.BodyRow;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.HoneyCatchDraw;
import td.ui.render.HoneyDraw;
import td.ui.render.LoftDraw;
import td.ui.render.PlacedDraw;
import td.ui.render.SplashDraw;
import td.ui.render.Underpasses;
import td.ui.tower.ArrowArc;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes the spells of the hive: each piece of amber where it lies or as it runs up whoever took it, the wall of honey
 * with whom it carries, the bowmen on their roof, the pond's splash. Keeps nothing between frames.
 */
final class HiveSpellFrameBuilder {

    /** How long amber takes to come down and settle, to slide off a carrier, to run up the next, and to evaporate at its end. */
    private static final float COMES_TICKS = MomentLength.BEAT.ticks();
    private static final float SHEDS_TICKS = MomentLength.SHORT.ticks();
    private static final float TAKES_TICKS = MomentLength.BEAT.ticks();
    private static final float GOES_TICKS = MomentLength.LONG.ticks();
    /** The share of its being taken in which the lump is drawn in to its taker's feet. */
    private static final float PULLED_SHARE = 0.5f;
    /** How long one the honey took sinks into it, and comes out of it where it is set down; how far it leans meanwhile. */
    private static final float SINKS_TICKS = MomentLength.FLICKER.ticks();
    private static final double LEANS = 0.55;
    /** How far up in the lip, in cells, the honey carries whom it took, and between which depths it is up round a body's feet. */
    private static final double RIDES = 0.55;
    private static final double SINKS_FROM = 0;
    private static final double SUNK = 0.6;
    /** What of a pixel parts two rows the carried are painted at: they stay in the order they stand in. */
    private static final float ROWS_APART = 0.001f;
    /** How long the bowmen take to climb up, in time for their first shot, and to climb down. */
    private static final float CLIMBS_TICKS = MomentLength.QUICK.ticks();
    private static final float LEAVES_TICKS = MomentLength.LONG.ticks();
    private static final int BOWMEN = 2;
    /** The ticks of a bow after it is loosed: the string is still, the next arrow is on, the bow is drawn. */
    private static final double STILL = 1;
    private static final double NOCKS = 2.4;
    private static final double DRAWN = 5.6;
    private static final double TURNS = 0.8;
    /** Before their first shot they draw as soon as they are up. */
    private static final double FIRST_DRAWS = 3.5;
    private static final double FIRST_DRAWN = 6;
    /** With nobody to shoot at they let the string down again. */
    private static final double RESTS_FROM = 12;
    private static final double RESTED = 20;
    /** How far their two aims part while they wait, and how much they hold their bows up. */
    private static final double APART = 0.12;
    private static final double HELD_UP = 0.35;

    /** How far before a body's row what is over it is placed, in board pixels: before that body alone. */
    private static final float ROW_ASIDE = 0.5f;

    private HiveSpellFrameBuilder() {
    }

    static void addAmber(List<PlacedDraw> placed, AmberMark mark, BoardGeometry board, Underpasses underpasses, int gameTime,
                         double interpolationAlpha) {
        float since = (float) (gameTime - mark.from() + interpolationAlpha);
        float x = (float) mark.at().x();
        float y = (float) mark.at().y();
        if (mark.carrier().isPresent()) {
            if (since < TAKES_TICKS) {
                EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(mark.carrier().get(), interpolationAlpha);
                BodyRow row = EnemyFrameBuilder.rowOf(mark.carrier().get(), body, underpasses);
                float taken = Math.min(1, since / (TAKES_TICKS * PULLED_SHARE));
                float pulled = (float) Easing.inOut(taken);
                AmberDraw seep = new AmberDraw(x + (body.x() - x) * pulled, y + (body.y() - y) * pulled, true, mark.isShed(), cameTaken(mark, since),
                        Math.clamp((float) (mark.until() - mark.from()) / AmberSpell.LIES_TICKS, 0, 1), 0, taken, AmberSpell.TOUCH_CELLS * board.scale(), 0,
                        seedOf(x, y), board.scale());
                if (taken < 1) {
                    placed.add(PlacedDraw.of(seep, y));
                    placed.add(PlacedDraw.of(seep.standing(), y + (row.foot() + ROW_ASIDE - y) * pulled));
                }
                placed.add(row.place(new AmberTakeDraw(body, since / TAKES_TICKS), 2 * ROW_ASIDE));
            }
            return;
        }
        float came = Math.min(1, since / (mark.isShed() ? SHEDS_TICKS : COMES_TICKS));
        float left = Math.clamp(1 - since / AmberSpell.LIES_TICKS, 0, 1);
        float gone = Math.clamp((since - (mark.until() - mark.from() - GOES_TICKS)) / GOES_TICKS, 0f, 1f);
        AmberDraw seep = new AmberDraw(x, y, true, mark.isShed(), came, left, gone, 0, AmberSpell.TOUCH_CELLS * board.scale(),
                since / TickRate.TICKS_PER_SECOND, seedOf(x, y), board.scale());
        placed.add(PlacedDraw.of(seep, y));
        placed.add(PlacedDraw.of(seep.standing(), y));
    }

    /** How far a piece had come to lie as it was taken {@code since} ticks ago, going on from there; one cast onto its taker is down. */
    private static float cameTaken(AmberMark mark, float since) {
        float lain = AmberSpell.LIES_TICKS - (mark.until() - mark.from()) + since;
        return mark.isShed() ? Math.clamp(lain / SHEDS_TICKS, 0, 1) : Math.clamp(lain / COMES_TICKS, 0.5f, 1);
    }

    /** One piece's own chance, the same as it is taken as while it lay. */
    private static int seedOf(float x, float y) {
        return (int) x * 7 + (int) y;
    }

    /** What the wall of {@code mark} leaves on the ground at {@code now}, in ticks. */
    static HoneyDraw sheet(HoneyMark mark, BoardGeometry board, double now) {
        float drained = (float) Math.clamp((now - mark.until()) / (mark.goneBy() - mark.until()), 0, 1);
        return new HoneyDraw(true, mark.edge(), mark.foot(), (float) mark.frontAt(now), drained, mark.from(), board.scale());
    }

    static void addHoney(List<PlacedDraw> placed, HoneyMark mark, BoardGeometry board, EnemyMob[] enemies, int gameTime,
                         double interpolationAlpha) {
        double now = gameTime + interpolationAlpha;
        HoneyDraw sheet = sheet(mark, board, now);
        placed.add(PlacedDraw.of(sheet, 0));
        // It stands at the row of its upper edge, or a little over it: whoever is in the lip, taken or not, stands out of it.
        placed.add(PlacedDraw.of(sheet.lip(), sheet.row()));
        for (HoneyMark.Dragged dragged : mark.dragged()) {
            if (isAway(dragged.enemy())) {
                HoneyCatchDraw carried = carried(dragged, sheet, now, interpolationAlpha);
                // Nothing the honey runs over stands before whom it carries, however far up in the lip they ride.
                float y = carried.body().y();
                placed.add(PlacedDraw.of(carried, Math.max(PlacedDraw.rowOf(y, carried.body().scale()), sheet.front() + ROWS_APART * y)));
            }
        }
        for (EnemyMob enemy : enemies) {
            double depth = (sheet.front() - enemy.getY()) / board.scale();
            if (enemy.getX() < mark.edge() && depth > SINKS_FROM && depth < HoneyDraw.LIP_CELLS && stands(enemy)) {
                EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(enemy, interpolationAlpha);
                placed.add(PlacedDraw.of(new HoneyCatchDraw(body, false, 0, sunk(sheet, body.y()), sheet.edge(), sheet.front(), board.scale()),
                        PlacedDraw.rowOf(body.y(), body.scale()) + ROW_ASIDE));
            }
        }
    }

    /** Whether the player sees it stand on the ground, for the honey to come up round it. */
    private static boolean stands(EnemyMob enemy) {
        return !enemy.isDead() && !enemy.isHidden() && !isAway(enemy) && Footing.onTheGround(enemy);
    }

    private static boolean isAway(EnemyMob enemy) {
        return enemy.accept(EnemyMobVisitor.AS_DEFINED).appearance().errand().isAway();
    }

    /** How far the lip is up round what stands at {@code y}: it rises as the front passes and falls again under its upper edge. */
    private static double sunk(HoneyDraw honey, double y) {
        double depth = (honey.front() - y) / honey.cell();
        return Easing.inOut(SINKS_FROM, SUNK, depth) * (1 - Easing.inOut(HoneyDraw.LIP_CELLS - SUNK, HoneyDraw.LIP_CELLS, depth));
    }

    /**
     * One the honey carries: straight down from where it stood to where it lands. The front runs past it until it is well in
     * the lip, and it is at the front again, and upright, where it is set down.
     */
    private static HoneyCatchDraw carried(HoneyMark.Dragged dragged, HoneyDraw honey, double now, double interpolationAlpha) {
        double way = Math.clamp((now - dragged.from()) / (dragged.until() - dragged.from()), 0, 1);
        double held = Math.min(Easing.inOut((now - dragged.from()) / SINKS_TICKS), Easing.inOut((dragged.until() - now) / SINKS_TICKS));
        Vec2 from = dragged.way().stood();
        Vec2 to = dragged.way().lands().position();
        EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(dragged.enemy(), interpolationAlpha);
        double turn = Math.IEEEremainder(dragged.way().lands().facingRadians() - body.headingRadians(), 2 * Math.PI);
        double y = Math.max(from.y(), from.y() + (to.y() - from.y()) * way - RIDES * honey.cell() * held);
        EnemyBodyDraw there = body.at((float) (from.x() + (to.x() - from.x()) * way), (float) y, body.headingRadians() + turn * Easing.inOut(way));
        double side = (dragged.from() + (int) from.x()) % 2 == 0 ? 1 : -1;
        return new HoneyCatchDraw(there, true, side * LEANS * held, Math.max(held, sunk(honey, y)), honey.edge(), honey.front(), honey.cell());
    }

    static PlacedDraw loft(ArcherMark mark, SpellGround ground, int gameTime, double interpolationAlpha) {
        BoardGeometry board = ground.board();
        double now = gameTime + interpolationAlpha;
        boolean waits = mark.before().isEmpty();
        double rest = waits ? restingAim(mark.at(), ground) : 0;
        double up = Math.min((now - mark.from()) / CLIMBS_TICKS, 1 - (now - mark.until()) / LEAVES_TICKS);
        double left = 1 - (now - mark.from()) / (mark.until() - mark.from());
        List<LoftDraw.Bowman> bowmen = new ArrayList<>(BOWMEN);
        for (int archer = 0; archer < BOWMEN; archer++) {
            bowmen.add(mark.aims().isEmpty() ? new LoftDraw.Bowman(rested(rest, archer), Easing.inOut(FIRST_DRAWS, FIRST_DRAWN, now - mark.from())
                    * (1 - Easing.inOut(RESTS_FROM, RESTED, now - mark.from())), true) : bowman(mark, archer, rest, now - mark.shot(), board.scale()));
        }
        float foot = (float) (mark.at().y() + board.scale() / 2.0);
        return PlacedDraw.of(new LoftDraw((float) mark.at().x(), foot, (float) Math.clamp(up, 0, 1), (float) Math.clamp(left, 0, 1), bowmen,
                (float) (now - mark.from()) / TickRate.TICKS_PER_SECOND, board.scale()), foot);
    }

    /** Where their bows point before their first shot: at the nearest spot of a lane in play, whence whoever comes will come. */
    private static double restingAim(Vec2 at, SpellGround ground) {
        double nearest = Double.MAX_VALUE;
        double aim = 0;
        for (Lane lane : ground.lanes()) {
            if (lane.course().isPresent()) {
                ArcLengthPath course = lane.course().get();
                ArcLengthPath.Nearest near = course.nearest(at.x(), at.y());
                if (near.distance() < nearest) {
                    nearest = near.distance();
                    Vec2 spot = course.poseAt(near.along()).position();
                    aim = Math.atan2(spot.y() - at.y(), spot.x() - at.x());
                }
            }
        }
        // Held up a little on whichever side it points to.
        return aim + (Math.cos(aim) >= 0 ? -HELD_UP : HELD_UP);
    }

    private static double rested(double rest, int archer) {
        return rest + (archer % 2 == 0 ? -APART : APART);
    }

    private static LoftDraw.Bowman bowman(ArcherMark mark, int archer, double rest, double sinceShot, int scale) {
        // One with nobody to shoot at holds his bow where the other shoots.
        double to = aim(mark, mark.aims(), Math.min(archer, mark.aims().size() - 1), scale);
        double from = mark.before().isEmpty() ? rested(rest, archer) : aim(mark, mark.before(), Math.min(archer, mark.before().size() - 1), scale);
        double aim = from + Math.IEEEremainder(to - from, 2 * Math.PI) * Easing.out(sinceShot / TURNS);
        if (archer >= mark.aims().size()) {
            return new LoftDraw.Bowman(aim, 0, true);
        }
        double drawn = sinceShot < STILL ? 1 - sinceShot / STILL
                : Easing.inOut(NOCKS, DRAWN, sinceShot) * (1 - Easing.inOut(RESTS_FROM, RESTED, sinceShot));
        return new LoftDraw.Bowman(aim, drawn, sinceShot >= NOCKS);
    }

    /** Where {@code archer} points his bow to shoot at his of {@code aims}. */
    private static double aim(ArcherMark mark, List<Vec2> aims, int archer, int scale) {
        return ArrowArc.of(mark.at(), archer, aims.get(archer), scale).heading(0);
    }

    /** The water of {@code mark} as it lies on the ground. */
    static SplashDraw splash(SplashMark mark, BoardGeometry board, int gameTime, double interpolationAlpha) {
        // Bodies are drawn between their last two ticks, a tick behind, and so is the water that carries them.
        return new SplashDraw(true, (float) mark.at().x(), (float) mark.at().y(), mark.pond().wide(), mark.pond().tall(), mark.radius(),
                (float) (gameTime - mark.from() + interpolationAlpha) / TickRate.TICKS_PER_SECOND,
                (float) (mark.ebbs() + 1 - mark.from()) / TickRate.TICKS_PER_SECOND, (float) (mark.home() + 1 - mark.from()) / TickRate.TICKS_PER_SECOND,
                mark.from(), board.scale());
    }

    static void addSplash(List<PlacedDraw> placed, SplashMark mark, BoardGeometry board, int gameTime, double interpolationAlpha) {
        SplashDraw water = splash(mark, board, gameTime, interpolationAlpha);
        placed.add(PlacedDraw.of(water, 0));
        placed.add(PlacedDraw.of(water.thrown(), (float) mark.at().y()));
    }
}
