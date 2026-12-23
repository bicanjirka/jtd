package td.ui.enemy;

import td.enemy.AbilityCast;
import td.enemy.CastFamily;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobCasting;
import td.enemy.MobMoments.Moment;
import td.enemy.MobPackCalls;
import td.enemy.MobPackCalls.PackCall;
import td.enemy.MobStand;
import td.enemy.TurnBackTimeAction;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.GlassTurnDraw;
import td.ui.render.SandBurstDraw;
import td.ui.render.SandBurstDraw.Place;
import td.ui.render.SandRiseDraw;
import td.ui.render.StasisPaneDraw;
import td.ui.render.TimeTailDraw;
import td.ui.render.TurnAboutDraw;
import td.ui.render.TurnedBodyDraw;
import td.ui.render.TurnedBodyDraw.Sand;
import td.ui.render.WindDialDraw;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Describes the Keeper turning time back. As it winds up, a stream of sand lies back from every enemy it will turn along
 * its lane to where it will stand; as time turns, each stands there cast in sand while a copy of it runs back to it from
 * where it was, its stream running in with it, and those that fell gather up out of the sand. Every turn runs by its
 * standstill's share. The far turn at its stand first shows it winding itself forward: the board stands frozen, a clock
 * face spins on over its glass and sand climbs round it, then it runs along its lane in gold to where it stands, lands in
 * a flash, and a brass frame closes round it; only then does the board run back. The far turn into its last phase runs in
 * beats of its standstill: as the board slides back that frame closes to an hourglass and fills, hangs full over it, then
 * swings end over end while sand curls round every enemy that turned about, and sinks into it.
 * Where it calls a pack in, sand breaks up out of the ground. Its stand is {@link KeeperStandFrameBuilder}'s.
 */
final class KeeperFrameBuilder implements BossBody {

    /** How far apart the points of a stream are, and how wide it is at the enemy, in cells. */
    private static final double TAIL_STEP_CELLS = 0.2;
    private static final float TAIL_WIDTH_CELLS = 0.17f;
    /** How wide it is as it runs in, between bodies and copies in the same sand. */
    private static final float RUNS_IN_CELLS = 0.08f;
    private static final float RISE_CELLS = 1.1f;
    /** How wide the curl round an enemy that turned about swings, in cells. */
    private static final float CURL_CELLS = 0.45f;
    /** How much larger than the frame it stood in its glass grows before it swings, and where in the swing it starts to sink. */
    private static final float GLASS_GROWS = 1.3f;
    private static final float GLASS_SINKS = 0.7f;
    private static final int BURST_TICKS = MomentLength.SLOW.ticks();
    private static final float BURST_CELLS = 0.9f;
    /** The most streams, and the most risings, drawn as time turns: the streams nearest it. */
    private static final int MOST_TAILS = 40;
    /** Where the far turn into its last phase ends its slide back and where its glass starts to tip, as shares of it. */
    private static final float SLID = 0.45f;
    private static final float TIPS = 0.6f;
    /** How strongly sand covers a body turned back, where in the turn it starts to clear, and how strong its copy is where it was. */
    private static final float CAST = 0.62f;
    private static final float CLEARS = 0.6f;
    private static final float COPY = 0.9f;
    /**
     * Through the far turn at its stand, as shares of it: where it sets off along its lane, where it lands, and where the
     * pane has closed round it and the board starts to run back.
     */
    private static final float RUNS = 0.18f;
    private static final float LANDS = 0.45f;
    private static final float CLOSED = 0.62f;
    /** How long its landing's flash lasts, as a share of that turn. */
    private static final float FLASH = 0.1f;
    /** How strong the gold over it is as it runs, how wide the stream it leaves, in cells, and how often the clock's long
     * hand goes round before it lands. */
    private static final float GOLD = 0.75f;
    private static final float WIND_WIDTH_CELLS = 0.3f;
    private static final float DIAL_TURNS = 4f;
    /** How far the clock face reaches, as a share of what wraps its body, and how high over its foot it hangs. */
    private static final float DIAL_REACH = 0.5f;
    private static final float DIAL_HIGH = 1.55f;
    /** How tall the sand climbs round it, as a share of how far its middle stands above its foot. */
    private static final float CLIMB = 2.2f;
    private static final float LANDING_CELLS = 1.6f;
    /** How far the pane it is held in stands out from it, as a share of what wraps its body, how tall it is and how far its
     * foot reaches below its own. */
    private static final float PANE_REACH = 1.35f;
    private static final float PANE_FOOT = 0.4f;
    private static final float PANE_TALL = 3.4f;

    /** Its sand falls on until it lands from winding itself forward. */
    @Override
    public int wears(DefinedEnemyMob mob) {
        KeeperPoses poses = KeeperPoses.of(mob);
        return Stance.of(mob).isAfield() ? new KeeperPoses(poses.glass(), poses.fallen(), false).number() : poses.number();
    }

    /**
     * How far aside of where it stands the Keeper is drawn, at ({@code x}, {@code y}), as it winds itself forward to its
     * stand; none outside that.
     */
    static Optional<Vec2> flight(DefinedEnemyMob mob, float x, float y) {
        Stance stance = Stance.of(mob);
        if (!stance.isAfield()) {
            return Optional.empty();
        }
        Vec2 from = mob.appearance().stoodBack(stance.woundLeft());
        return Optional.of(new Vec2(from.x() - x, from.y() - y));
    }

    /**
     * How the Keeper stands in one frame.
     *
     * @param stands whether it has come to its stand
     * @param wound  how far along its lane it wound itself forward to it
     * @param wind   how far through the far turn at its stand it is, which first shows it winding itself forward, 0 to
     *               1; negative outside that turn
     */
    private record Stance(boolean stands, double wound, float wind) {

        static Stance of(DefinedEnemyMob keeper) {
            Optional<MobStand.Stand.Standing> standing = standing(keeper);
            return standing.isEmpty() ? new Stance(false, 0, -1f)
                    : new Stance(true, standing.get().wound().orElse(0), windShare(keeper, standing.get()));
        }

        /** Where it stands in its stand, if it does. */
        private static Optional<MobStand.Stand.Standing> standing(DefinedEnemyMob keeper) {
            Optional<MobStand> found = keeper.appearance().mechanic(MobStand.class);
            if (keeper.isDead() || found.isEmpty()) {
                return Optional.empty();
            }
            return switch (found.get().stand()) {
                case MobStand.Stand.Standing standing -> Optional.of(standing);
                case MobStand.Stand.Walking _, MobStand.Stand.Done _ -> Optional.empty();
            };
        }

        private static float windShare(DefinedEnemyMob keeper, MobStand.Stand.Standing standing) {
            Optional<AbilityCast> cast = keeper.moments().lastAbilityCast();
            if (standing.wound().isEmpty() || cast.isEmpty() || cast.get().family() != CastFamily.REWIND
                    || cast.get().tick() != standing.since()) {
                return -1f;
            }
            return turning(keeper, cast.get());
        }

        /** Whether it has yet to land from winding itself forward. */
        boolean isAfield() {
            return this.wind >= 0f && this.wind < LANDS;
        }

        /** Whether it is winding itself forward, and the pane has yet to close round it. */
        boolean isWinding() {
            return this.wind >= 0f && this.wind < CLOSED;
        }

        /** How far back along its lane from where it stands it is drawn. */
        double woundLeft() {
            return this.wind < RUNS ? this.wound
                    : this.wound * (1 - Easing.inOut(Math.min(1f, (this.wind - RUNS) / (LANDS - RUNS))));
        }

        /** How far the pane has closed round it, 0 to 1. */
        float closed() {
            return !this.stands ? 0f : this.wind < 0f ? 1f : Math.clamp((this.wind - LANDS) / (CLOSED - LANDS), 0f, 1f);
        }
    }

    /** The frame round it while it stands, the clock over it as it winds forward and the glass through the far turn. */
    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> before = new ArrayList<>(1);
        Stance stance = Stance.of(fight.mob());
        float wind = stance.wind();
        addPane(before, fight, stance, at, footY, false);
        if (wind >= 0f && wind < LANDS + FLASH) {
            float shown = Math.min(1f, wind / FLASH) * Math.clamp((LANDS + FLASH - wind) / FLASH, 0f, 1f);
            float spun = Math.min(1f, wind / LANDS);
            before.add(new WindDialDraw(at.x(), footY - DIAL_HIGH * (footY - at.middle()), DIAL_REACH * at.hull(),
                    DIAL_TURNS * spun * spun, shown * at.signAlpha()));
        }
        float share = glassTurning(fight);
        if (share >= 0f) {
            before.add(glass(share, at, footY));
        }
        return before;
    }

    /** Adds the pane it is held in while it stands: its glass if {@code behind}, else its frame. */
    private static void addPane(List<BossDraw> draws, BossFight fight, Stance stance, EnemyStatusSpot at, float footY, boolean behind) {
        if (stance.closed() > 0f) {
            draws.add(new StasisPaneDraw(at.x(), paneFoot(at, footY), paneTop(at, footY), PANE_REACH * at.hull(), stance.closed(),
                    KeeperStandFrameBuilder.towardNext(fight.mob()), stance.isWinding() ? 0f : KeeperStandFrameBuilder.flare(fight), at.signAlpha(),
                    behind));
        }
    }

    private static float paneFoot(EnemyStatusSpot at, float footY) {
        return footY + PANE_FOOT * at.hull();
    }

    private static float paneTop(EnemyStatusSpot at, float footY) {
        return footY - PANE_TALL * (footY - at.middle());
    }

    /** The frame it stood in become its glass, {@code share} of the way through the turn: it grows, swings and sinks into it. */
    private static GlassTurnDraw glass(float share, EnemyStatusSpot at, float footY) {
        float foot = paneFoot(at, footY);
        float top = paneTop(at, footY);
        float gathered = Math.min(1f, share / SLID);
        float grown = (float) Easing.inOut(gathered);
        float tipped = share < TIPS ? 0f : (share - TIPS) / (1f - TIPS);
        float left = 1f - Math.max(0f, (tipped - GLASS_SINKS) / (1f - GLASS_SINKS));
        float reach = (foot - top) / 2f * (1f + (GLASS_GROWS - 1f) * grown) * left;
        return new GlassTurnDraw(at.x(), (foot + top) / 2f, reach, PANE_REACH * at.hull() * (1f + (GLASS_GROWS - 1f) * grown) * left,
                gathered, tipped, at.signAlpha());
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        float glass = glassTurning(fight);
        Stance stance = Stance.of(fight.mob());
        List<DefinedEnemyMob> onBoard = fight.mob().appearance().allOnBoard();
        List<BossDraw> under = new ArrayList<>();
        if (glass < 0f) {
            addTime(under, fight, stance, onBoard, at, footY);
        } else if (glass < SLID) {
            addTurned(under, fight, onBoard, glass / SLID, at);
        } else if (glass >= TIPS) {
            addTurnedAbout(under, fight, onBoard, (glass - TIPS) / (1f - TIPS), at);
        }
        SandBurstDraw burst = packCalled(fight, at);
        if (burst != null) {
            KeeperStandFrameBuilder.addBurst(under, burst);
        }
        if (!stance.isWinding()) {
            KeeperStandFrameBuilder.addUnder(fight, onBoard, at, under);
        }
        addPane(under, fight, stance, at, footY, true);
        return under;
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        return KeeperStandFrameBuilder.fallen(fight, x, footY);
    }

    /** Sand bursting up where the last pack it called comes in, while it runs; null with none. */
    private static SandBurstDraw packCalled(BossFight fight, EnemyStatusSpot at) {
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
                Math.max(0f, (fight.gameTime() - call.tick() + fight.into()) / BURST_TICKS), Place.ROUND, at.signAlpha());
    }

    /** Adds what lies under it, whose foot is at {@code footY}, as it turns time back. */
    private static void addTime(List<BossDraw> draws, BossFight fight, Stance stance, List<DefinedEnemyMob> onBoard,
            EnemyStatusSpot at, float footY) {
        DefinedEnemyMob keeper = fight.mob();
        MobCasting casting = keeper.moments().casting();
        Optional<TurnBackTimeAction> turn = casting.turnOfTime();
        if (turn.isPresent()) {
            addWindingUp(draws, keeper, turn.get(), (float) Easing.inOut(casting.woundUpAt(fight.gameTime(), fight.into())), at);
            return;
        }
        if (stance.isWinding()) {
            addTurned(draws, fight, onBoard, 0f, at);
            addWoundForward(draws, fight, stance, at, footY);
            return;
        }
        float turning = stance.wind() >= 0f ? (stance.wind() - CLOSED) / (1f - CLOSED) : turning(fight);
        if (turning >= 0f) {
            addTurned(draws, fight, onBoard, turning, at);
        }
    }

    /**
     * It winds itself forward at its stand, with the board held as time turned it: sand climbs round it where it was; it
     * runs in gold along its lane, a stream of sand and a fading copy of it left behind, to where it stands; and it lands
     * there in a flash, sand thrown up round it.
     */
    private static void addWoundForward(List<BossDraw> draws, BossFight fight, Stance stance, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob keeper = fight.mob();
        double wound = stance.wound();
        float wind = stance.wind();
        EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(keeper, fight.into());
        if (stance.isAfield()) {
            KeeperStandFrameBuilder.addRise(draws, new SandRiseDraw(at.x(), footY, CLIMB * (footY - at.middle()), Math.min(1f, wind / LANDS), at.signAlpha()));
            double head = stance.woundLeft();
            float run = Math.max(0f, (wind - RUNS) / (LANDS - RUNS));
            if (head < wound) {
                draws.add(new TimeTailDraw(stretch(keeper, head, wound), WIND_WIDTH_CELLS * (1f - run) * keeper.cellSize(), 0f, at.signAlpha()));
                draws.add(new TurnedBodyDraw(placed(body, keeper.appearance().stoodBack(wound)), COPY * (1f - run) * at.signAlpha(), Sand.COPY));
            }
            float gold = wind < RUNS ? GOLD * wind / RUNS : GOLD;
            draws.add(new TurnedBodyDraw(placed(body, keeper.appearance().stoodBack(head)), gold * at.signAlpha(), Sand.FORWARD));
            return;
        }
        float landed = (wind - LANDS) / FLASH;
        if (landed < 1f) {
            draws.add(new TurnedBodyDraw(body, (1f - landed) * (1f - landed) * at.signAlpha(), Sand.FORWARD));
        }
        KeeperStandFrameBuilder.addBurst(draws, new SandBurstDraw(body.x(), body.y(), LANDING_CELLS * keeper.cellSize(), (wind - LANDS) / (CLOSED - LANDS), Place.OVER,
                at.signAlpha()));
    }

    /** {@code body} as it is drawn now, standing at {@code at}. */
    private static EnemyBodyDraw placed(EnemyBodyDraw body, Vec2 at) {
        return body.at((float) at.x(), (float) at.y(), body.headingRadians());
    }

    /**
     * The streams that lie back from the others it would turn if it cast now, those nearest it, as far as {@code fill} of
     * the way.
     */
    private static void addWindingUp(List<BossDraw> draws, DefinedEnemyMob keeper, TurnBackTimeAction turn, float fill,
            EnemyStatusSpot at) {
        for (DefinedEnemyMob mob : nearest(keeper, turn.othersTakenBack(keeper))) {
            double back = mob.appearance().stepsBack(turn.windowTicks());
            if (back > 0) {
                draws.add(tail(mob, back * fill, TAIL_WIDTH_CELLS, fill, at));
            }
        }
    }

    /**
     * {@code share} of the way through the turn: each stream and the copy at its end run in to its enemy, those nearest it
     * first, and the fallen gather.
     */
    private static void addTurned(List<BossDraw> draws, BossFight fight, List<DefinedEnemyMob> onBoard, float share,
            EnemyStatusSpot at) {
        float since = fight.since(Moment.TURNED_BACK, BossFight.ANY_TIME);
        float left = 1f - (float) Easing.inOut(share);
        List<DefinedEnemyMob> taken = new ArrayList<>();
        List<DefinedEnemyMob> rose = new ArrayList<>();
        for (DefinedEnemyMob mob : onBoard) {
            if (fight.since(mob, Moment.TURNED_BACK, BossFight.ANY_TIME) == since && mob.appearance().turnedBackBy() > 0) {
                taken.add(mob);
            }
            if (fight.since(mob, Moment.ROSE, BossFight.ANY_TIME) == since) {
                rose.add(mob);
            }
        }
        for (DefinedEnemyMob mob : rose.subList(0, Math.min(rose.size(), MOST_TAILS))) {
            KeeperStandFrameBuilder.addRise(draws, new SandRiseDraw((float) mob.getX(), (float) mob.getY(), RISE_CELLS * mob.cellSize(), share,
                    at.signAlpha()));
        }
        float cast = CAST * at.signAlpha() * (1f - (float) Easing.inOut(CLEARS, 1, share));
        List<DefinedEnemyMob> nearest = nearest(fight.mob(), taken);
        for (DefinedEnemyMob mob : nearest) {
            draws.add(tail(mob, -mob.appearance().turnedBackBy() * left, RUNS_IN_CELLS, mob.isHidden() ? left : 0f, at));
        }
        for (DefinedEnemyMob mob : nearest) {
            if (!mob.isHidden()) {
                double back = -mob.appearance().turnedBackBy() * left;
                EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(mob, fight.into());
                draws.add(new TurnedBodyDraw(placed(body, mob.appearance().stoodBack(back)), COPY * Math.min(1f, 2f * left) * at.signAlpha(), Sand.COPY));
                draws.add(new TurnedBodyDraw(body, cast, Sand.CAST));
            }
        }
        int covered = nearest.size();
        for (DefinedEnemyMob mob : rose) {
            if (covered < MOST_TAILS && !mob.isHidden()) {
                draws.add(new TurnedBodyDraw(EnemyFrameBuilder.bodyOf(mob, fight.into()), cast, Sand.CAST));
                covered++;
            }
        }
    }

    /** Those of {@code mobs} nearest {@code keeper}, as many as streams are drawn for, nearest first. */
    private static List<DefinedEnemyMob> nearest(DefinedEnemyMob keeper, List<DefinedEnemyMob> mobs) {
        DefinedEnemyMob[] nearest = new DefinedEnemyMob[Math.min(mobs.size(), MOST_TAILS)];
        double[] apart = new double[nearest.length];
        int kept = 0;
        for (DefinedEnemyMob mob : mobs) {
            kept = keepNearest(nearest, apart, kept, mob, Math.hypot(mob.getX() - keeper.getX(), mob.getY() - keeper.getY()));
        }
        return Arrays.asList(nearest);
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
    private static void addTurnedAbout(List<BossDraw> draws, BossFight fight, List<DefinedEnemyMob> onBoard, float share,
            EnemyStatusSpot at) {
        float since = fight.since(Moment.TURNED_ABOUT, BossFight.ANY_TIME);
        for (DefinedEnemyMob mob : onBoard) {
            if (mob != fight.mob() && fight.since(mob, Moment.TURNED_ABOUT, BossFight.ANY_TIME) == since) {
                draws.add(new TurnAboutDraw((float) mob.getX(), (float) mob.getY(), (float) mob.appearance().headingRadians(),
                        CURL_CELLS * mob.cellSize(), share, at.signAlpha()));
            }
        }
    }

    /** How far through the turn into the phase its lanes turned over in it is, 0 to 1; negative outside that turn. */
    private static float glassTurning(BossFight fight) {
        DefinedEnemyMob keeper = fight.mob();
        if (keeper.isDead() || fight.since(Moment.TURNED_ABOUT, BossFight.ANY_TIME) < 0f) {
            return -1f;
        }
        float share = keeper.appearance().phase().turnShare();
        return share >= 1f ? -1f : share;
    }

    /** How far through its last turn of time it is, by the standstill's share, 0 to 1; negative once it is over, or with none. */
    private static float turning(BossFight fight) {
        Optional<AbilityCast> cast = fight.mob().moments().lastAbilityCast();
        if (fight.since(Moment.TURNED_BACK, BossFight.ANY_TIME) < 0f || cast.isEmpty() || cast.get().family() != CastFamily.REWIND) {
            return -1f;
        }
        return turning(fight.mob(), cast.get());
    }

    /** The same of {@code cast}, its last. */
    private static float turning(DefinedEnemyMob keeper, AbilityCast cast) {
        Optional<Float> still = keeper.appearance().phase().stillFor(cast.tick());
        return still.isEmpty() || still.get() >= 1f ? -1f : still.get();
    }

    /** A stream from {@code mob} to {@code back} along its lane behind it, or ahead of it if negative. */
    private static TimeTailDraw tail(DefinedEnemyMob mob, double back, float wide, float grain, EnemyStatusSpot at) {
        return new TimeTailDraw(stretch(mob, 0, back), wide * mob.cellSize(), grain, at.signAlpha());
    }

    /** {@code mob}'s lane from {@code from} back from where it stands to {@code to}, in points. */
    private static List<Vec2> stretch(DefinedEnemyMob mob, double from, double to) {
        int points = Math.max(2, (int) Math.ceil(Math.abs(to - from) / (TAIL_STEP_CELLS * mob.cellSize())) + 1);
        List<Vec2> line = new ArrayList<>(points);
        for (int i = 0; i < points; i++) {
            line.add(mob.appearance().stoodBack(from + (to - from) * i / (points - 1)));
        }
        return line;
    }
}
