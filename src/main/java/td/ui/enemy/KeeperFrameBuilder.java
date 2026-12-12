package td.ui.enemy;

import td.enemy.Ability;
import td.enemy.AbilityCast;
import td.enemy.CastFamily;
import td.enemy.CastWindUp;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.MobPackCalls;
import td.enemy.Rank;
import td.enemy.TurnBackTimeAction;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDraw;
import td.ui.render.GlassTurnDraw;
import td.ui.render.SandBurstDraw;
import td.ui.render.SandRiseDraw;
import td.ui.render.TimeTailDraw;
import td.ui.render.TurnAboutDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes the Keeper turning time back. As it winds up, a thread of sand lies back from every enemy it will turn
 * along its lane to where it will stand; as time turns, each stands at the end of its thread and the thread runs in
 * after it, and those that fell gather up out of the sand. The first time in a fight the game stands still for it and
 * it runs by the standstill's share; later it runs in play, quicker. As its lanes turn over, its glass swings end over
 * end above it and a thread of sand curls round every enemy that turned about, by the share of the turn into its phase.
 * Where it calls a pack in, sand bursts up out of the ground.
 */
final class KeeperFrameBuilder implements BossBody {

    private static final int IN_PLAY_TICKS = MomentLength.LONG.ticks();
    /** How far apart the points of a thread are, and how wide it is at the enemy, in cells. */
    private static final double TAIL_STEP_CELLS = 0.2;
    private static final float TAIL_WIDTH_CELLS = 0.09f;
    private static final float RISE_CELLS = 1.1f;
    /** How wide the curl round an enemy that turned about swings, in cells. */
    private static final float CURL_CELLS = 0.45f;
    /** How far each bulb of the glass it turns over reaches, as a share of how far what wraps its body reaches. */
    private static final float GLASS_REACH = 1.6f;
    private static final int BURST_TICKS = MomentLength.SLOW.ticks();
    private static final float BURST_CELLS = 0.9f;

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        float share = glassTurning(fight);
        return share < 0f ? List.of() : List.of(new GlassTurnDraw(at.x(), at.middle(), GLASS_REACH * at.hull(), share, at.seconds(), at.signAlpha()));
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        float glass = glassTurning(fight);
        List<BossDraw> under = glass < 0f ? timeUnder(fight, at) : turnedAbout(fight, glass, at);
        return packCalled(fight, at).map(burst -> {
            List<BossDraw> with = new ArrayList<>(under);
            with.add(burst);
            return with;
        }).orElse(under);
    }

    /** Sand bursting up where the last pack it called comes in, while it runs. */
    private static Optional<BossDraw> packCalled(BossFight fight, EnemyStatusSpot at) {
        return fight.mob().appearance().mechanic(MobPackCalls.class).flatMap(MobPackCalls::last)
                .filter(call -> fight.gameTime() - call.tick() < BURST_TICKS)
                .map(call -> new SandBurstDraw((float) call.at().x(), (float) call.at().y(),
                        BURST_CELLS * fight.mob().cellSize(),
                        Math.max(0f, (fight.gameTime() - call.tick() + fight.into()) / BURST_TICKS), at.signAlpha()));
    }

    /** What lies under it as it turns time back. */
    private static List<BossDraw> timeUnder(BossFight fight, EnemyStatusSpot at) {
        DefinedEnemyMob keeper = fight.mob();
        OptionalInt window = windowOf(keeper);
        if (window.isEmpty()) {
            return List.of();
        }
        Optional<CastWindUp> windUp = keeper.moments().casting().windUp().filter(cast -> cast.family() == CastFamily.REWIND);
        if (windUp.isPresent()) {
            return windingUp(keeper, window.getAsInt(), (float) Easing.inOut(windUp.get().fill()), at);
        }
        float turning = turning(fight);
        return turning < 0f ? List.of() : turned(fight, turning, at);
    }

    /** The threads that lie back from every enemy it will turn, as far as {@code fill} of the way. */
    private static List<BossDraw> windingUp(DefinedEnemyMob keeper, int window, float fill, EnemyStatusSpot at) {
        List<BossDraw> draws = new ArrayList<>();
        for (DefinedEnemyMob mob : keeper.appearance().allOnBoard()) {
            double back = mob.appearance().stepsBack(window);
            if (turns(mob, keeper) && back > 0) {
                draws.add(tail(mob, back * fill, 1, fill, at));
            }
        }
        return draws;
    }

    /** {@code share} of the way through the turn: each thread runs in after its enemy, and the fallen gather. */
    private static List<BossDraw> turned(BossFight fight, float share, EnemyStatusSpot at) {
        DefinedEnemyMob keeper = fight.mob();
        float since = fight.since(Moment.TURNED_BACK, Integer.MAX_VALUE);
        float left = 1f - (float) Easing.inOut(share);
        List<BossDraw> draws = new ArrayList<>();
        for (DefinedEnemyMob mob : keeper.appearance().allOnBoard()) {
            double back = mob.appearance().turnedBackBy();
            if (fight.since(mob, Moment.TURNED_BACK, Integer.MAX_VALUE) == since && back > 0) {
                draws.add(tail(mob, back * left, -1, left, at));
            }
            if (fight.since(mob, Moment.ROSE, Integer.MAX_VALUE) == since) {
                draws.add(new SandRiseDraw((float) mob.getX(), (float) mob.getY(), RISE_CELLS * mob.cellSize(), share,
                        at.seconds(), at.signAlpha()));
            }
        }
        return draws;
    }

    /** A curl of sand round every enemy that turned about with the lanes, {@code share} of the way round. */
    private static List<BossDraw> turnedAbout(BossFight fight, float share, EnemyStatusSpot at) {
        DefinedEnemyMob keeper = fight.mob();
        float since = fight.since(Moment.TURNED_ABOUT, Integer.MAX_VALUE);
        List<BossDraw> draws = new ArrayList<>();
        for (DefinedEnemyMob mob : keeper.appearance().allOnBoard()) {
            if (mob != keeper && fight.since(mob, Moment.TURNED_ABOUT, Integer.MAX_VALUE) == since) {
                draws.add(new TurnAboutDraw((float) mob.getX(), (float) mob.getY(), (float) mob.appearance().headingRadians(),
                        CURL_CELLS * mob.cellSize(), share, at.signAlpha()));
            }
        }
        return draws;
    }

    /** How far through the turn into the phase its lanes turned over in it is, 0 to 1; negative outside that turn. */
    private static float glassTurning(BossFight fight) {
        DefinedEnemyMob keeper = fight.mob();
        if (keeper.isDead() || fight.since(Moment.TURNED_ABOUT, Integer.MAX_VALUE) < 0f) {
            return -1f;
        }
        float share = keeper.appearance().phase().turnShare();
        return share >= 1f ? -1f : share;
    }

    /**
     * How far through its last turn of time it is, 0 to 1: by the standstill's share if the game stood still for it,
     * else by the ticks since; negative once it is over, or with none.
     */
    private static float turning(BossFight fight) {
        float since = fight.since(Moment.TURNED_BACK, IN_PLAY_TICKS);
        if (since < 0f) {
            return -1f;
        }
        Optional<AbilityCast> cast = fight.mob().moments().lastAbilityCast().filter(last -> last.family() == CastFamily.REWIND);
        float share = cast.flatMap(last -> fight.mob().appearance().phase().stillFor(last.tick()))
                .orElse(since / IN_PLAY_TICKS);
        return share >= 1f ? -1f : share;
    }

    /** A thread from {@code mob}, {@code length} along its lane behind it ({@code way} 1) or ahead of it (-1). */
    private static TimeTailDraw tail(DefinedEnemyMob mob, double length, int way, float grain, EnemyStatusSpot at) {
        double step = TAIL_STEP_CELLS * mob.cellSize();
        int points = Math.max(2, (int) Math.ceil(length / step) + 1);
        List<Vec2> line = new ArrayList<>(points);
        for (int i = 0; i < points; i++) {
            line.add(mob.appearance().stoodBack(way * length * i / (points - 1)));
        }
        return new TimeTailDraw(line, TAIL_WIDTH_CELLS * mob.cellSize(), grain, at.signAlpha());
    }

    /** Whether time it turns takes {@code mob} back along its lane: any enemy but a boss, itself included. */
    private static boolean turns(DefinedEnemyMob mob, DefinedEnemyMob keeper) {
        return mob != keeper && mob.getRank() != Rank.BOSS;
    }

    /** How far back it turns time, if it does. */
    private static OptionalInt windowOf(DefinedEnemyMob keeper) {
        return keeper.definition().abilities().stream()
                .map(Ability::action).filter(TurnBackTimeAction.class::isInstance).map(TurnBackTimeAction.class::cast)
                .mapToInt(TurnBackTimeAction::windowTicks).findFirst();
    }
}
