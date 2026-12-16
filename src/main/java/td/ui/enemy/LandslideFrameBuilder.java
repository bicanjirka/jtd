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
import td.ui.render.LandslideForestDraw;
import td.ui.render.LandslideLampsDraw;
import td.ui.render.LandslideLandDraw;
import td.ui.render.LandslideLandDraw.Rise;
import td.ui.render.LandslideLinkDraw;
import td.ui.render.LandslideMountainDraw;
import td.ui.render.LandslideRocksDraw;
import td.ui.render.LandslideStarsDraw;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Describes what the Landslide has round it: the land it raises, its bursting apart with the rocks that brings down,
 * and the cairns its smallest bodies leave, each with a lamp on it.
 */
final class LandslideFrameBuilder implements BossBody {

    /** By a body's size: how far round it and how high it raises the land, and how far its burst reaches, in cells. */
    private static final float[] LAND_CELLS = {4f, 3f, 2.2f, 1.6f};
    private static final float[] LAND_HIGH = {1.2f, 0.85f, 0.72f, 0.62f};
    private static final float[] BURST_CELLS = {5f, 1.9f, 1.4f, 1f};
    private static final float COMES_UP_CELLS = 3f;
    private static final float SWELLS = 0.35f;
    /** How far round it, in cells, it raises the land as it comes to its end, and for how long after. */
    private static final float QUAKE_CELLS = 15f;
    private static final float QUAKE_SECONDS = 0.4f;
    private static final float CHASM_CELLS = 15f;
    private static final float CHASM_SECONDS = 3.4f;
    private static final float LATER_BURST_SECONDS = 0.8f;
    private static final float LIFTS_CELLS = 5f;
    /** The wood a dead one leaves: how long it stands, and how long it takes to go. */
    private static final float WOOD_SECONDS = 3.6f;
    /** How much of the land under it has sunk once it stands. */
    private static final float WOOD_SINKS = 0.45f;
    private static final float WOOD_GOES_SECONDS = 1.2f;
    private static final float MOUNTAIN_BURSTS_SECONDS = 0.9f;
    /** How much room on the board the mountain takes, up from its foot and to a side. */
    private static final float MOUNTAIN_HIGH_CELLS = 4.4f;
    private static final float MOUNTAIN_WIDE_CELLS = 2.6f;
    private static final float SINKS_SECONDS = 0.45f;
    /** When a body that broke off another begins to raise the land, and when it has, in seconds since. */
    private static final float LANDS_SECONDS = 0.5f;
    private static final float RAISES_SECONDS = 2.6f;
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
    private static final float STARS_SECONDS = 3 * (float) MomentLength.LINGER.seconds();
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
        return isFirstStanding(fight) ? List.of(land(fight)) : List.of();
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        float gathered = BossFight.gathered(mob);
        if (gathered >= 1f || !mob.isDead()) {
            return List.of();
        }
        LandslideDraw cracks = new LandslideDraw(Piece.CRACKS, at.x(), footY, mob.getBodyScale(),
                mob.appearance().headingRadians(), gathered, seed(mob));
        if (mob.appearance().phase().fellStill()) {
            return List.of(cracks, mountain(fight, (float) mob.getX(), footY, gathered, 0f));
        }
        return List.of(cracks, new LandslideDraw(Piece.LIFTED, (float) mob.getX(), footY, LIFTS_CELLS * mob.cellSize(), 0.0, gathered, seed(mob)));
    }

    /** The mountain over ({@code x, footY}), moved to where the board has room for it. */
    private static LandslideMountainDraw mountain(BossFight fight, float x, float footY, float built, float burst) {
        BoardGeometry board = fight.mob().appearance().board();
        float cell = fight.mob().cellSize();
        float wide = MOUNTAIN_WIDE_CELLS * cell;
        return new LandslideMountainDraw(positions(cairns(fight)),
                Math.clamp(x, wide, board.pixelWidth() - wide), Math.max(footY, MOUNTAIN_HIGH_CELLS * cell), built, burst);
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        DefinedEnemyMob mob = fight.mob();
        List<BossDraw> draws = new ArrayList<>();
        boolean isOver = !anyStands(fight);
        if (isOver && mob.appearance().fight().bodies().getLast() == mob) {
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
            List<Vec2> lamps = positions(dead);
            draws.add(new LandslideLampsDraw(lamps, Math.max(0f, set * 2f - 1f), seconds));
            if (isOver && !mob.appearance().fight().goesOn()) {
                this.addEnd(draws, fight, x, footY, lamps, seconds);
            }
        }
        return draws;
    }

    /** What its last body leaves over the whole board: the mountain flying apart, a wood, and the lamps gone up to be stars. */
    private void addEnd(List<BossDraw> draws, BossFight fight, float x, float footY, List<Vec2> lamps, float seconds) {
        BoardGeometry board = fight.mob().appearance().board();
        float cell = fight.mob().cellSize();
        float since = SplitBodies.secondsSinceFall(fight.mob(), fight.gameTime(), fight.into());
        if (since < MOUNTAIN_BURSTS_SECONDS) {
            draws.add(mountain(fight, x, footY, 1f, since / MOUNTAIN_BURSTS_SECONDS));
        }
        if (since < BURST_SECONDS) {
            draws.add(new LandslideDraw(Piece.DUST, x, footY, BURST_CELLS[0] * cell * DUST_REACH, 0.0, Math.min(1f, since / DUST_SECONDS), seed(fight.mob())));
            draws.add(new LandslideDraw(Piece.BURST, x, footY, BURST_CELLS[0] * cell, 0.0, since / BURST_SECONDS, seed(fight.mob())));
        }
        if (since < WOOD_SECONDS) {
            draws.add(new LandslideForestDraw(x, footY, board.pixelWidth(), board.pixelHeight(), since,
                    Math.min(1f, (WOOD_SECONDS - since) / WOOD_GOES_SECONDS)));
        }
        if (since < STARS_SECONDS) {
            draws.add(new LandslideStarsDraw(lamps, board.pixelWidth(), board.pixelHeight(), since / STARS_SECONDS, seconds));
        }
    }

    /** Its smallest bodies that lie fallen, in the order they fell. */
    private static List<DefinedEnemyMob> cairns(BossFight fight) {
        List<DefinedEnemyMob> fallen = new ArrayList<>();
        for (DefinedEnemyMob body : fight.mob().appearance().fight().bodies()) {
            if (body.isDead() && !SplitBodies.isParting(body, fight.gameTime()) && !body.appearance().fight().splits()
                    && body.fate() == EnemyInspection.Fate.KILLED) {
                int since = sinceDeath(body, fight);
                int at = 0;
                while (at < fallen.size() && sinceDeath(fallen.get(at), fight) >= since) {
                    at++;
                }
                fallen.add(at, body);
            }
        }
        return List.copyOf(fallen);
    }

    /** How far a body that broke off another has risen since. */
    private static float risen(DefinedEnemyMob body, BossFight fight) {
        Optional<Float> born = SplitBodies.secondsSinceBorn(body, fight.gameTime(), fight.into());
        return born.isPresent() ? (float) Easing.inOut(LANDS_SECONDS, RAISES_SECONDS, born.get()) : 1f;
    }

    private static List<Vec2> positions(List<DefinedEnemyMob> mobs) {
        List<Vec2> positions = new ArrayList<>(mobs.size());
        for (DefinedEnemyMob mob : mobs) {
            positions.add(mob.position());
        }
        return List.copyOf(positions);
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
        float cell = mob.cellSize();
        float seconds = SplitBodies.secondsSince(mob, fight.gameTime(), fight.into());
        float reach = BURST_CELLS[LandslidePoses.of(mob).size()] * cell;
        if (!SplitBodies.turned(mob, fight.gameTime())) {
            if (seconds < LATER_BURST_SECONDS) {
                float share = seconds / LATER_BURST_SECONDS;
                draws.add(new LandslideDraw(Piece.DUST, x, footY, reach, 0.0, share, seed(mob)));
                draws.add(new LandslideDraw(Piece.BURST, x, footY, reach, 0.0, share, seed(mob)));
            }
            return;
        }
        if (seconds < CHASM_SECONDS) {
            draws.add(new LandslideDraw(Piece.CHASM, x, footY, CHASM_CELLS * cell, mob.appearance().headingRadians() + Math.PI / 2,
                    seconds / CHASM_SECONDS, seed(mob)));
        }
        if (seconds < DUST_SECONDS) {
            draws.add(new LandslideDraw(Piece.DUST, x, footY, reach * DUST_REACH, 0.0, seconds / DUST_SECONDS, seed(mob)));
        }
        draws.add(new LandslideDraw(Piece.RUBBLE, x, footY, reach * RUBBLE_REACH, 0.0, Math.min(1f, seconds / RUBBLE_SECONDS), seed(mob)));
        if (seconds < BURST_SECONDS) {
            draws.add(new LandslideDraw(Piece.BURST, x, footY, reach, 0.0, seconds / BURST_SECONDS, seed(mob)));
        }
        if (seconds < ROCKS_LIE_SECONDS) {
            addRocks(draws, mob, x, footY, seconds);
        }
    }

    private static void addRocks(List<BossDraw> draws, DefinedEnemyMob mob, float x, float footY, float seconds) {
        BoardGeometry board = mob.appearance().board();
        float share = seconds / ROCKS_SECONDS;
        float left = 1f - (float) Easing.inOut(0.8, 1, seconds / ROCKS_LIE_SECONDS);
        for (int air = share < 1f ? 1 : 0; air >= 0; air--) {
            draws.add(new LandslideRocksDraw(air == 1, board.pixelWidth(), board.pixelHeight(), x, footY, share, left,
                    seed(mob)));
        }
    }

    /** Whether it is the first of its fight's bodies that stands, the one the land is drawn with. */
    private static boolean isFirstStanding(BossFight fight) {
        for (DefinedEnemyMob body : fight.mob().appearance().fight().bodies()) {
            if (stands(body, fight)) {
                return body == fight.mob();
            }
        }
        return false;
    }

    private static boolean anyStands(BossFight fight) {
        for (DefinedEnemyMob body : fight.mob().appearance().fight().bodies()) {
            if (stands(body, fight)) {
                return true;
            }
        }
        return false;
    }

    private static boolean stands(DefinedEnemyMob body, BossFight fight) {
        return SplitBodies.isParting(body, fight.gameTime()) || isSeen(body);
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
                high = body.appearance().fight().brokeOffAt().isPresent() ? risen(body, fight)
                        : Math.min(1f, (float) body.appearance().walked(fight.into()) / (COMES_UP_CELLS * body.cellSize()));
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
            float quakes = quakes(body, fight);
            if (quakes > 0f) {
                rises.add(new Rise((float) body.getX(), (float) body.getY(), QUAKE_CELLS * body.cellSize() * Math.min(1f, quakes * 1.8f), quakes));
            }
        }
        BoardGeometry board = fight.mob().appearance().board();
        return new LandslideLandDraw(rises, board.pixelWidth(), board.pixelHeight());
    }

    /** How far it has the whole board's land up as it comes to an end the game stands still for, 0 to 1: rising until it breaks, then sinking. */
    private static float quakes(DefinedEnemyMob body, BossFight fight) {
        if (SplitBodies.isParting(body, fight.gameTime())) {
            return (float) Easing.inOut(BossFight.gathered(body) % 1f);
        }
        if (body.appearance().phase().fellStill()) {
            float fallen = SplitBodies.secondsSinceFall(body, fight.gameTime(), fight.into());
            return 1f - WOOD_SINKS * (float) Easing.inOut(fallen / QUAKE_SECONDS) - (1f - WOOD_SINKS) * (float) Easing.inOut((fallen - WOOD_SECONDS) / QUAKE_SECONDS);
        }
        float seconds = SplitBodies.breaksApart(body) && SplitBodies.turned(body, fight.gameTime())
                        ? SplitBodies.secondsSince(body, fight.gameTime(), fight.into()) : QUAKE_SECONDS;
        return 1f - (float) Easing.inOut(seconds / QUAKE_SECONDS);
    }

    private static Rise rise(DefinedEnemyMob body, float high, BossFight fight) {
        int size = LandslidePoses.of(body).size();
        float x = (float) body.getX();
        float y = (float) body.getY();
        if (!body.isDead()) {
            x = (float) (body.appearance().prevX() + (x - body.appearance().prevX()) * fight.into());
            y = (float) (body.appearance().prevY() + (y - body.appearance().prevY()) * fight.into());
            Optional<Vec2> flight = SplitBodies.flight(body, x, y, fight.gameTime(), fight.into());
            if (flight.isPresent()) {
                x += (float) flight.get().x();
            }
        }
        return new Rise(x, y, LAND_CELLS[size] * body.cellSize(), LAND_HIGH[size] * high);
    }

    private static int seed(DefinedEnemyMob mob) {
        return (int) (mob.id() % 1000) * 7;
    }
}
