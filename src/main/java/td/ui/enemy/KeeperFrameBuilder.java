package td.ui.enemy;

import td.enemy.AbilityCast;
import td.enemy.CastFamily;
import td.enemy.CastWindUp;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.MobPackCalls;
import td.enemy.MobPackCalls.PackCall;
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

/**
 * Describes the Keeper turning time back. As it winds up, a thread of sand lies back from every enemy it will turn
 * along its lane to where it will stand; as time turns, each stands at the end of its thread and the thread runs in
 * after it, and those that fell gather up out of the sand. A turn the game stands still for runs by the standstill's
 * share; one in play runs quicker. The far turn into its last phase runs in three beats of its standstill: the board
 * slides back into the glass, the glass hangs full and bright over it, then swings end over end while a thread of sand
 * curls round every enemy that turned about. Where it calls a pack in, sand bursts up out of the ground. Its stand is
 * {@link KeeperStandFrameBuilder}'s.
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
    /** The most threads, and the most risings, drawn as time turns: the threads nearest it. */
    private static final int MOST_TAILS = 40;
    /** Where the far turn into its last phase ends its slide back and where its glass starts to tip, as shares of it. */
    private static final float SLID = 0.45f;
    private static final float TIPS = 0.6f;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return KeeperPoses.of(mob).number();
    }

    /** The glass over it through the far turn: gathering as the board slides in, hanging full, then tipping. */
    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        float share = glassTurning(fight);
        if (share < 0f) {
            return List.of();
        }
        float tipped = share < TIPS ? 0f : (share - TIPS) / (1f - TIPS);
        float strength = share < SLID ? share / SLID : 1f - tipped * tipped * tipped;
        return List.of(new GlassTurnDraw(at.x(), at.middle(), GLASS_REACH * at.hull(), tipped, strength, at.seconds(), at.signAlpha()));
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        float glass = glassTurning(fight);
        List<BossDraw> under = new ArrayList<>();
        if (glass < 0f) {
            under.addAll(timeUnder(fight, at));
        } else if (glass < SLID) {
            under.addAll(turned(fight, glass / SLID, at));
        } else if (glass >= TIPS) {
            under.addAll(turnedAbout(fight, (glass - TIPS) / (1f - TIPS), at));
        }
        BossDraw burst = packCalled(fight, at);
        if (burst != null) {
            under.add(burst);
        }
        KeeperStandFrameBuilder.addUnder(fight, at, footY, under);
        return under;
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY) {
        return KeeperStandFrameBuilder.fallen(fight, x, footY);
    }

    /** Sand bursting up where the last pack it called comes in, while it runs; null with none. */
    private static BossDraw packCalled(BossFight fight, EnemyStatusSpot at) {
        Optional<MobPackCalls> calls = fight.mob().appearance().mechanic(MobPackCalls.class);
        if (calls.isEmpty()) {
            return null;
        }
        Optional<PackCall> last = calls.get().last();
        if (last.isEmpty() || fight.gameTime() - last.get().tick() >= BURST_TICKS) {
            return null;
        }
        PackCall call = last.get();
        return new SandBurstDraw((float) call.at().x(), (float) call.at().y(), BURST_CELLS * fight.mob().cellSize(),
                Math.max(0f, (fight.gameTime() - call.tick() + fight.into()) / BURST_TICKS), at.signAlpha());
    }

    /** What lies under it as it turns time back. */
    private static List<BossDraw> timeUnder(BossFight fight, EnemyStatusSpot at) {
        DefinedEnemyMob keeper = fight.mob();
        Optional<TurnBackTimeAction> turn = keeper.definition().action(TurnBackTimeAction.class);
        if (turn.isEmpty()) {
            return List.of();
        }
        Optional<CastWindUp> windUp = keeper.moments().casting().windUp();
        if (windUp.isPresent() && windUp.get().family() == CastFamily.REWIND) {
            return windingUp(keeper, turn.get(), (float) Easing.inOut(windUp.get().fill()), at);
        }
        float turning = turning(fight);
        return turning < 0f ? List.of() : turned(fight, turning, at);
    }

    /** The threads that lie back from every other enemy it would turn if it cast now, as far as {@code fill} of the way. */
    private static List<BossDraw> windingUp(DefinedEnemyMob keeper, TurnBackTimeAction turn, float fill, EnemyStatusSpot at) {
        List<BossDraw> draws = new ArrayList<>();
        for (DefinedEnemyMob mob : turn.othersTakenBack(keeper)) {
            double back = mob.appearance().stepsBack(turn.windowTicks());
            if (back > 0) {
                draws.add(tail(mob, back * fill, 1, fill, at));
            }
        }
        return draws;
    }

    /**
     * {@code share} of the way through the turn: each thread runs in after its enemy, those nearest it first, and the
     * fallen gather.
     */
    private static List<BossDraw> turned(BossFight fight, float share, EnemyStatusSpot at) {
        DefinedEnemyMob keeper = fight.mob();
        float since = fight.since(Moment.TURNED_BACK, Integer.MAX_VALUE);
        float left = 1f - (float) Easing.inOut(share);
        DefinedEnemyMob[] nearest = new DefinedEnemyMob[MOST_TAILS];
        double[] apart = new double[MOST_TAILS];
        int tails = 0;
        int risen = 0;
        List<BossDraw> draws = new ArrayList<>();
        for (DefinedEnemyMob mob : keeper.appearance().allOnBoard()) {
            if (fight.since(mob, Moment.TURNED_BACK, Integer.MAX_VALUE) == since && mob.appearance().turnedBackBy() > 0) {
                tails = keepNearest(nearest, apart, tails, mob, Math.hypot(mob.getX() - keeper.getX(), mob.getY() - keeper.getY()));
            }
            if (risen < MOST_TAILS && fight.since(mob, Moment.ROSE, Integer.MAX_VALUE) == since) {
                draws.add(new SandRiseDraw((float) mob.getX(), (float) mob.getY(), RISE_CELLS * mob.cellSize(), share,
                        at.seconds(), at.signAlpha()));
                risen++;
            }
        }
        for (int i = 0; i < tails; i++) {
            draws.add(tail(nearest[i], nearest[i].appearance().turnedBackBy() * left, -1, left, at));
        }
        return draws;
    }

    /** Puts {@code mob}, {@code far} from it, among the {@code kept} nearest so far, nearest first; how many are kept then. */
    private static int keepNearest(DefinedEnemyMob[] nearest, double[] apart, int kept, DefinedEnemyMob mob, double far) {
        int at = kept;
        while (at > 0 && apart[at - 1] > far) {
            at--;
        }
        if (at >= nearest.length) {
            return kept;
        }
        int last = Math.min(kept, nearest.length - 1);
        System.arraycopy(nearest, at, nearest, at + 1, last - at);
        System.arraycopy(apart, at, apart, at + 1, last - at);
        nearest[at] = mob;
        apart[at] = far;
        return Math.min(kept + 1, nearest.length);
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
        float share = since / IN_PLAY_TICKS;
        Optional<AbilityCast> cast = fight.mob().moments().lastAbilityCast();
        if (cast.isPresent() && cast.get().family() == CastFamily.REWIND) {
            Optional<Float> still = fight.mob().appearance().phase().stillFor(cast.get().tick());
            if (still.isPresent()) {
                share = still.get();
            }
        }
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

}
