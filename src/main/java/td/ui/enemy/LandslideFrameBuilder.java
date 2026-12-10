package td.ui.enemy;

import td.board.BoardGeometry;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection;
import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDraw;
import td.ui.render.LandslideDraw;
import td.ui.render.LandslideDraw.Piece;
import td.ui.render.LandslideLampsDraw;
import td.ui.render.LandslideLandDraw;
import td.ui.render.LandslideLandDraw.Rise;
import td.ui.render.LandslideLinkDraw;
import td.ui.render.LandslideRocksDraw;
import td.ui.render.LandslideStarsDraw;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes what the Landslide has round it: the land it raises, its bursting apart with the rocks that brings down,
 * and the cairns its smallest bodies leave, each with a lamp on it.
 */
final class LandslideFrameBuilder implements BossBody {

    /** By a body's size: how far round it and how high it raises the land, and how far its burst reaches, in cells. */
    private static final float[] LAND_CELLS = {4f, 3f, 2.2f, 1.6f};
    private static final float[] LAND_HIGH = {1.2f, 0.85f, 0.72f, 0.62f};
    private static final float[] BURST_CELLS = {4.2f, 3f, 2.1f, 1f};
    /** By the size that breaks: how many rocks come down over the board. */
    private static final int[] ROCKS = {16, 24, 34, 0};
    private static final float COMES_UP_CELLS = 3f;
    private static final float SWELLS = 0.35f;
    private static final float SINKS_SECONDS = 0.7f;
    private static final float BURST_SECONDS = 2.4f;
    private static final float DUST_SECONDS = 1.1f;
    private static final float DUST_REACH = 1.5f;
    private static final float ROCKS_SECONDS = 1.9f;
    private static final float ROCKS_LIE_SECONDS = 8f;
    private static final float RUBBLE_SECONDS = 0.5f;
    private static final float RUBBLE_REACH = 0.3f;
    private static final int LINK_TICKS = MomentLength.BEAT.ticks();
    private static final float LINK_CELLS = 0.5f;
    private static final int CAIRN_TICKS = MomentLength.SLOW.ticks();
    private static final int HILL_TICKS = MomentLength.LINGER.ticks();
    private static final int STARS_TICKS = 3 * MomentLength.LINGER.ticks();
    private static final float CAIRN_CELLS = 0.52f;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return LandslidePoses.of(mob).number();
    }

    @Override
    public boolean showsShield(DefinedEnemyMob mob) {
        return true;
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        return fight.mob() == carrier(fight) ? List.of(land(fight)) : List.of();
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        float gathered = BossFight.gathered(fight.mob());
        return gathered >= 1f || !fight.mob().isDead() ? List.of() : List.of(new LandslideDraw(Piece.CRACKS, at.x(), footY,
                fight.mob().getBodyScale(), fight.mob().appearance().headingRadians(), gathered, seed(fight.mob())));
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY) {
        DefinedEnemyMob mob = fight.mob();
        List<BossDraw> draws = new ArrayList<>();
        DefinedEnemyMob carrier = carrier(fight);
        if (carrier == null && mob.appearance().fight().bodies().getLast() == mob) {
            draws.add(land(fight));
        }
        this.addLink(draws, fight, x, footY);
        if (SplitBodies.breaksApart(mob)) {
            addBurst(draws, fight, x, footY);
            return draws;
        }
        float cell = mob.cellSize();
        float set = since(fight, CAIRN_TICKS);
        draws.add(new LandslideDraw(Piece.CAIRN, x, footY, CAIRN_CELLS * cell, 0.0, set, seed(mob)));
        List<DefinedEnemyMob> dead = cairns(fight);
        if (dead.getLast() == mob) {
            float seconds = (fight.gameTime() + fight.into()) / TickRate.TICKS_PER_SECOND;
            List<Vec2> lamps = dead.stream().map(DefinedEnemyMob::position).toList();
            draws.add(new LandslideLampsDraw(lamps, cell, Math.max(0f, set * 2f - 1f), seconds));
            float over = since(fight, STARS_TICKS);
            if (carrier == null && !mob.appearance().fight().goesOn() && over < 1f) {
                BoardGeometry board = mob.appearance().board();
                draws.add(new LandslideStarsDraw(lamps, board.pixelWidth(), board.pixelHeight(), cell, over, seconds));
            }
        }
        return draws;
    }

    /** Its smallest bodies killed so far, in the order they were. */
    private static List<DefinedEnemyMob> cairns(BossFight fight) {
        return fight.mob().appearance().fight().bodies().stream()
                .filter(body -> body.isDead() && !body.appearance().fight().splits() && body.fate() == EnemyInspection.Fate.KILLED)
                .sorted((a, b) -> Integer.compare(sinceDeath(b, fight), sinceDeath(a, fight))).toList();
    }

    private static int sinceDeath(DefinedEnemyMob body, BossFight fight) {
        return body.moments().ticksSince(Moment.DEATH, fight.gameTime()).orElse(0);
    }

    /** How far through the first {@code ticks} since it died it is; 1 ever after. */
    private static float since(BossFight fight, int ticks) {
        return Math.min(1f, (sinceDeath(fight.mob(), fight) + fight.into()) / ticks);
    }

    private void addLink(List<BossDraw> draws, BossFight fight, float x, float footY) {
        float gone = fight.fallen(LINK_TICKS);
        if (gone < 0f) {
            return;
        }
        for (DefinedEnemyMob body : fight.mob().appearance().fight().bodies()) {
            if (body != fight.mob() && !body.isDead() && body.appearance().fight().isTwinOf(fight.mob().appearance().fight())) {
                draws.add(new LandslideLinkDraw(x, footY, (float) body.getX(), (float) body.getY(), LINK_CELLS * body.cellSize(), gone));
            }
        }
    }

    private static void addBurst(List<BossDraw> draws, BossFight fight, float x, float footY) {
        DefinedEnemyMob mob = fight.mob();
        int size = LandslidePoses.of(mob).size();
        float cell = mob.cellSize();
        float seconds = SplitBodies.secondsSince(mob, fight.gameTime(), fight.into());
        float reach = BURST_CELLS[size] * cell;
        if (seconds < DUST_SECONDS) {
            draws.add(new LandslideDraw(Piece.DUST, x, footY, reach * DUST_REACH, 0.0, seconds / DUST_SECONDS, seed(mob)));
        }
        draws.add(new LandslideDraw(Piece.RUBBLE, x, footY, reach * RUBBLE_REACH, 0.0, Math.min(1f, seconds / RUBBLE_SECONDS), seed(mob)));
        if (seconds < BURST_SECONDS) {
            draws.add(new LandslideDraw(Piece.BURST, x, footY, reach, 0.0, seconds / BURST_SECONDS, seed(mob)));
        }
        if (isFirstOfItsSize(mob, fight.gameTime()) && seconds < ROCKS_LIE_SECONDS) {
            BoardGeometry board = mob.appearance().board();
            float share = seconds / ROCKS_SECONDS;
            float left = 1f - (float) Easing.inOut(0.8, 1, seconds / ROCKS_LIE_SECONDS);
            for (int air = share < 1f ? 1 : 0; air >= 0; air--) {
                draws.add(new LandslideRocksDraw(air == 1, board.pixelWidth(), board.pixelHeight(), cell, x, footY, ROCKS[size], share, left,
                        seed(mob)));
            }
        }
    }

    /** Whether it turned the game as it broke, and of those that did at once was listed first. */
    private static boolean isFirstOfItsSize(DefinedEnemyMob mob, int gameTime) {
        if (!SplitBodies.turned(mob, gameTime)) {
            return false;
        }
        for (DefinedEnemyMob body : mob.appearance().fight().bodies()) {
            if (body == mob || LandslidePoses.of(body).size() == LandslidePoses.of(mob).size() && SplitBodies.turned(body, gameTime)) {
                return body == mob;
            }
        }
        return false;
    }

    /** The first of the fight's bodies that stands; {@code null} once none does. */
    private static DefinedEnemyMob carrier(BossFight fight) {
        for (DefinedEnemyMob body : fight.mob().appearance().fight().bodies()) {
            if (SplitBodies.isParting(body, fight.gameTime()) || isSeen(body)) {
                return body;
            }
        }
        return null;
    }

    private static boolean isSeen(DefinedEnemyMob body) {
        return !body.isDead() && !body.isInactive() && !body.appearance().phase().isUnborn();
    }

    /** The land all the bodies of its fight raise, sinking where one was; once they all lie still it comes up round each again. */
    private static LandslideLandDraw land(BossFight fight) {
        List<Rise> rises = new ArrayList<>();
        float over = 1f;
        boolean isOver = false;
        for (DefinedEnemyMob body : fight.mob().appearance().fight().bodies()) {
            isOver |= body.fate() == EnemyInspection.Fate.KILLED && !body.appearance().fight().goesOn();
            over = Math.min(over, body.isDead() ? (sinceDeath(body, fight) + fight.into()) / HILL_TICKS : 0f);
        }
        for (DefinedEnemyMob body : fight.mob().appearance().fight().bodies()) {
            float high = 0f;
            if (SplitBodies.isParting(body, fight.gameTime())) {
                high = 1f + SWELLS * (BossFight.gathered(body) % 1f);
            } else if (isSeen(body)) {
                high = body.appearance().fight().brokeOffAt().isPresent() ? 1f : Math.min(1f, (float) body.appearance().walked(fight.into()) / (COMES_UP_CELLS * body.cellSize()));
            } else if (body.isDead()) {
                float seconds = body.appearance().fight().splits() ? SplitBodies.secondsSince(body, fight.gameTime(), fight.into())
                        : (sinceDeath(body, fight) + fight.into()) / TickRate.TICKS_PER_SECOND;
                high = 1f - (float) Easing.inOut(seconds / SINKS_SECONDS);
                if (isOver && body.fate() == EnemyInspection.Fate.KILLED && !body.appearance().fight().splits()) {
                    high = Math.max(high, (float) Easing.inOut(over));
                }
            }
            if (high > 0f) {
                rises.add(rise(body, high, fight));
            }
        }
        return new LandslideLandDraw(rises, fight.mob().cellSize());
    }

    private static Rise rise(DefinedEnemyMob body, float high, BossFight fight) {
        int size = LandslidePoses.of(body).size();
        float x = (float) body.getX();
        float y = (float) body.getY();
        if (!body.isDead()) {
            x = (float) (body.appearance().prevX() + (x - body.appearance().prevX()) * fight.into());
            y = (float) (body.appearance().prevY() + (y - body.appearance().prevY()) * fight.into());
            Vec2 flight = SplitBodies.flight(body, x, y, fight.gameTime(), fight.into());
            if (flight != null) {
                x += (float) flight.x();
            }
        }
        return new Rise(x, y, LAND_CELLS[size] * body.cellSize(), LAND_HIGH[size] * high);
    }

    private static int seed(DefinedEnemyMob mob) {
        return (int) (mob.id() % 1000) * 7;
    }
}
