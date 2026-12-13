package td.ui.enemy;

import td.enemy.AbilityCast;
import td.enemy.BodyArchetype;
import td.enemy.CastFamily;
import td.enemy.CastWindUp;
import td.enemy.DefinedEnemyMob;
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
import td.ui.render.SandRiseDraw;
import td.ui.render.StasisPaneDraw;
import td.ui.render.TimeTailDraw;
import td.ui.render.TurnAboutDraw;
import td.ui.render.TurnedBodyDraw;
import td.ui.render.WindDialDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Describes the Keeper turning time back. As it winds up, a thread of sand lies back from every enemy it will turn
 * along its lane to where it will stand; as time turns, each stands at the end of its thread, veiled grey and smeared
 * toward where it was, and the thread runs in after it, and those that fell gather up out of the sand. Every turn runs
 * by its standstill's share. The far turn at its stand first shows it winding itself forward: the board stands frozen,
 * a clock face spins on over its glass and sand climbs round it, then it runs along its lane in gold to where it stands,
 * lands in a flash, and the pane closes round it facet by facet as its sand stops; only then does the board run back. The far turn into its last phase runs in three beats of its standstill:
 * the board slides back into the glass, the glass hangs full and bright over it, then swings end over end while a
 * thread of sand curls round every enemy that turned about. While it stands it is held in a still pane, faintly grey.
 * Where it calls a pack in, sand bursts up out of the ground. Its stand is {@link KeeperStandFrameBuilder}'s.
 */
final class KeeperFrameBuilder implements BossBody {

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
    /** How strong the grey over a body turned back is, and over the Keeper held in its stasis. */
    private static final float VEIL = 0.6f;
    private static final float HELD_VEIL = 0.25f;
    /** Where in a turn the grey starts to fade. */
    private static final float VEIL_FADES = 0.75f;
    /** How far apart the outlines a turned body is smeared from stand, in cells, and how many show it winding forward. */
    private static final double SMEAR_CELLS = 0.3;
    private static final int WIND_ECHOES = 4;
    /**
     * Through the far turn at its stand, as shares of it: where it sets off along its lane, where it lands, and where the
     * pane has closed round it and the board starts to run back.
     */
    private static final float RUNS = 0.18f;
    private static final float LANDS = 0.45f;
    private static final float CLOSED = 0.62f;
    /** How long its landing's flash lasts, as a share of that turn. */
    private static final float FLASH = 0.1f;
    /** How strong the gold over it is as it runs, how far apart its outlines trail it, in cells, and how often the clock's
     * long hand goes round before it lands. */
    private static final float GOLD = 0.7f;
    private static final double TRAIL_CELLS = 0.5;
    private static final float DIAL_TURNS = 4f;
    /** How far the clock face reaches, as a share of what wraps its body, and how high over its foot it hangs. */
    private static final float DIAL_REACH = 0.5f;
    private static final float DIAL_HIGH = 1.55f;
    /** How tall the sand climbs round it, as a share of how far its middle stands above its foot. */
    private static final float CLIMB = 2.2f;
    private static final float LANDING_CELLS = 1.6f;
    /** How far the pane it is held in stands out from it, as a share of what wraps its body, and how tall it is. */
    private static final float PANE_REACH = 1.35f;
    private static final float PANE_TALL = 3.4f;

    /** Its sand falls on until it lands from winding itself forward. */
    @Override
    public int wears(DefinedEnemyMob mob) {
        KeeperPoses poses = KeeperPoses.of(mob);
        float wind = windShare(mob);
        return wind >= 0f && wind < LANDS ? new KeeperPoses(poses.glass(), poses.fallen(), false).number() : poses.number();
    }

    /**
     * How far aside of where it stands the Keeper is drawn, at ({@code x}, {@code y}), as it winds itself forward to its
     * stand; none outside that, or for any other body.
     */
    static Optional<Vec2> flight(DefinedEnemyMob mob, float x, float y) {
        if (mob.definition().archetype() != BodyArchetype.KEEPER) {
            return Optional.empty();
        }
        float wind = windShare(mob);
        MobStand.Stand.Standing standing = standing(mob);
        if (wind < 0f || wind >= LANDS || standing == null) {
            return Optional.empty();
        }
        Vec2 from = mob.appearance().stoodBack(woundLeft(standing.wound().orElse(0), wind));
        return Optional.of(new Vec2(from.x() - x, from.y() - y));
    }

    /** Whether it is winding itself forward to its stand, and the pane has yet to close round it. */
    static boolean isWinding(DefinedEnemyMob keeper) {
        float wind = windShare(keeper);
        return wind >= 0f && wind < CLOSED;
    }

    /**
     * How far through the far turn at its stand it is, which first shows it winding itself forward, 0 to 1; negative
     * outside that turn.
     */
    private static float windShare(DefinedEnemyMob keeper) {
        MobStand.Stand.Standing standing = standing(keeper);
        if (standing == null || standing.wound().isEmpty()) {
            return -1f;
        }
        Optional<AbilityCast> cast = keeper.moments().lastAbilityCast();
        if (cast.isEmpty() || cast.get().family() != CastFamily.REWIND || cast.get().tick() != standing.since()) {
            return -1f;
        }
        Optional<Float> still = keeper.appearance().phase().stillFor(cast.get().tick());
        return still.isEmpty() || still.get() >= 1f ? -1f : still.get();
    }

    /** How far back along its lane from where it stands it is drawn {@code wind} of the way through, of {@code wound}. */
    private static double woundLeft(double wound, float wind) {
        return wind < RUNS ? wound : wound * (1 - Easing.inOut(Math.min(1f, (wind - RUNS) / (LANDS - RUNS))));
    }

    /** The glass over it through the far turn: gathering as the board slides in, hanging full, then tipping. */
    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> before = new ArrayList<>(1);
        float wind = windShare(fight.mob());
        float closed = wind < 0f ? 1f : Math.clamp((wind - LANDS) / (CLOSED - LANDS), 0f, 1f);
        if (standing(fight.mob()) != null && closed > 0f) {
            before.add(new StasisPaneDraw(at.x(), footY + 0.2f * at.hull(), footY - PANE_TALL * (footY - at.middle()),
                    PANE_REACH * at.hull(), (float) Easing.out(closed), at.signAlpha()));
        }
        if (wind >= 0f && wind < LANDS + FLASH) {
            float shown = Math.min(1f, wind / FLASH) * Math.clamp((LANDS + FLASH - wind) / FLASH, 0f, 1f);
            float spun = Math.min(1f, wind / LANDS);
            before.add(new WindDialDraw(at.x(), footY - DIAL_HIGH * (footY - at.middle()), DIAL_REACH * at.hull(),
                    DIAL_TURNS * spun * spun, shown * at.signAlpha()));
        }
        float share = glassTurning(fight);
        if (share >= 0f) {
            float tipped = share < TIPS ? 0f : (share - TIPS) / (1f - TIPS);
            float strength = share < SLID ? share / SLID : 1f - tipped * tipped * tipped;
            before.add(new GlassTurnDraw(at.x(), at.middle(), GLASS_REACH * at.hull(), tipped, strength, at.seconds(), at.signAlpha()));
        }
        return before;
    }

    /** Where it stands in its stand; null while it does not. */
    private static MobStand.Stand.Standing standing(DefinedEnemyMob keeper) {
        Optional<MobStand> found = keeper.appearance().mechanic(MobStand.class);
        if (keeper.isDead() || found.isEmpty()) {
            return null;
        }
        return switch (found.get().stand()) {
            case MobStand.Stand.Standing standing -> standing;
            case MobStand.Stand.Walking _, MobStand.Stand.Done _ -> null;
        };
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        float glass = glassTurning(fight);
        List<BossDraw> under = new ArrayList<>();
        if (glass < 0f) {
            under.addAll(timeUnder(fight, at, footY));
        } else if (glass < SLID) {
            under.addAll(turned(fight, glass / SLID, at));
        } else if (glass >= TIPS) {
            under.addAll(turnedAbout(fight, (glass - TIPS) / (1f - TIPS), at));
        }
        BossDraw burst = packCalled(fight, at);
        if (burst != null) {
            under.add(burst);
        }
        float wind = windShare(fight.mob());
        if (standing(fight.mob()) != null && wind < CLOSED) {
            float held = wind < 0f ? 1f : Math.max(0f, (wind - LANDS) / (CLOSED - LANDS));
            if (held > 0f) {
                under.add(new TurnedBodyDraw(EnemyFrameBuilder.bodyOf(fight.mob(), fight.into()), List.of(), HELD_VEIL * held * at.signAlpha(), false));
            }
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

    /** What lies under it, whose foot is at {@code footY}, as it turns time back. */
    private static List<BossDraw> timeUnder(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob keeper = fight.mob();
        Optional<TurnBackTimeAction> turn = keeper.definition().action(TurnBackTimeAction.class);
        if (turn.isEmpty()) {
            return List.of();
        }
        Optional<CastWindUp> windUp = keeper.moments().casting().windUp();
        if (windUp.isPresent() && windUp.get().family() == CastFamily.REWIND) {
            return windingUp(keeper, turn.get(), (float) Easing.inOut(windUp.get().fill()), at);
        }
        float wind = windShare(keeper);
        if (wind >= 0f && wind < CLOSED) {
            List<BossDraw> draws = turned(fight, 0f, at);
            draws.addAll(woundForward(fight, wind, at, footY));
            return draws;
        }
        float turning = wind >= 0f ? (wind - CLOSED) / (1f - CLOSED) : turning(fight);
        return turning < 0f ? List.of() : turned(fight, turning, at);
    }

    /**
     * {@code wind} of the way through the far turn at its stand, with the board held as time turned it: sand climbs round
     * it where it was; it runs in gold along its lane, its fainter outlines and a thread of sand trailing it, to where it
     * stands; and it lands there in a flash, sand thrown up round it.
     */
    private static List<BossDraw> woundForward(BossFight fight, float wind, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob keeper = fight.mob();
        double wound = standing(keeper).wound().orElse(0);
        EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(keeper, fight.into());
        List<BossDraw> draws = new ArrayList<>(4);
        if (wind < LANDS) {
            draws.add(new SandRiseDraw(at.x(), footY, CLIMB * (footY - at.middle()), Math.min(1f, wind / LANDS), at.seconds(),
                    at.signAlpha()));
            double head = woundLeft(wound, wind);
            float run = Math.max(0f, (wind - RUNS) / (LANDS - RUNS));
            double trail = TRAIL_CELLS * keeper.cellSize() * Math.sin(Math.PI * run);
            List<EnemyBodyDraw> echoes = new ArrayList<>(WIND_ECHOES - 1);
            for (int i = 1; i < WIND_ECHOES && trail > 0; i++) {
                echoes.add(placed(body, keeper.appearance().stoodBack(Math.min(wound, head + i * trail))));
            }
            if (head < wound) {
                draws.add(tailBetween(keeper, head, wound, 1f - run, at));
            }
            float gold = wind < RUNS ? GOLD * wind / RUNS : GOLD;
            draws.add(new TurnedBodyDraw(placed(body, keeper.appearance().stoodBack(head)), echoes, gold * at.signAlpha(), true));
            return draws;
        }
        float landed = (wind - LANDS) / FLASH;
        if (landed < 1f) {
            draws.add(new TurnedBodyDraw(body, List.of(), (1f - landed) * (1f - landed) * at.signAlpha(), true));
        }
        draws.add(new SandBurstDraw(body.x(), body.y(), LANDING_CELLS * keeper.cellSize(), (wind - LANDS) / (CLOSED - LANDS), at.signAlpha()));
        return draws;
    }

    /** A thread of sand along {@code keeper}'s lane from {@code near} back from where it stands to {@code far}. */
    private static TimeTailDraw tailBetween(DefinedEnemyMob keeper, double near, double far, float alpha, EnemyStatusSpot at) {
        double step = TAIL_STEP_CELLS * keeper.cellSize();
        int points = Math.max(2, (int) Math.ceil((far - near) / step) + 1);
        List<Vec2> line = new ArrayList<>(points);
        for (int i = 0; i < points; i++) {
            line.add(keeper.appearance().stoodBack(near + (far - near) * i / (points - 1)));
        }
        return new TimeTailDraw(line, 1.5f * TAIL_WIDTH_CELLS * keeper.cellSize(), 0f, alpha * at.signAlpha());
    }

    /** {@code body} as it is drawn now, standing at {@code at}. */
    private static EnemyBodyDraw placed(EnemyBodyDraw body, Vec2 at) {
        return new EnemyBodyDraw(body.look(), (float) at.x(), (float) at.y(), body.headingRadians(), body.scale(), body.cloakProgress(),
                body.rank(), body.walked(), body.cast(), body.body());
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
        float veil = VEIL * at.signAlpha() * (share < VEIL_FADES ? 1f : (1f - share) / (1f - VEIL_FADES));
        for (int i = 0; i < tails; i++) {
            draws.add(tail(nearest[i], nearest[i].appearance().turnedBackBy() * left, -1, left, at));
            if (!nearest[i].isHidden()) {
                draws.add(smeared(nearest[i], fight.into(), veil));
            }
        }
        int veiled = tails;
        for (DefinedEnemyMob mob : keeper.appearance().allOnBoard()) {
            if (veiled >= MOST_TAILS) {
                break;
            }
            if (fight.since(mob, Moment.ROSE, Integer.MAX_VALUE) == since && !mob.isHidden()) {
                draws.add(new TurnedBodyDraw(EnemyFrameBuilder.bodyOf(mob, fight.into()), List.of(), veil, false));
                veiled++;
            }
        }
        return draws;
    }

    /** {@code mob} veiled grey, smeared ahead along its lane toward where it stood before time turned it back. */
    private static TurnedBodyDraw smeared(DefinedEnemyMob mob, float into, float veil) {
        EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(mob, into);
        double smear = Math.min(SMEAR_CELLS * mob.cellSize(), mob.appearance().turnedBackBy() / 2);
        return new TurnedBodyDraw(body, List.of(placed(body, mob.appearance().stoodBack(-smear)),
                placed(body, mob.appearance().stoodBack(-2 * smear))), veil, false);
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

    /** How far through its last turn of time it is, by the standstill's share, 0 to 1; negative once it is over, or with none. */
    private static float turning(BossFight fight) {
        Optional<AbilityCast> cast = fight.mob().moments().lastAbilityCast();
        if (fight.since(Moment.TURNED_BACK, Integer.MAX_VALUE) < 0f || cast.isEmpty() || cast.get().family() != CastFamily.REWIND) {
            return -1f;
        }
        Optional<Float> still = fight.mob().appearance().phase().stillFor(cast.get().tick());
        return still.isEmpty() || still.get() >= 1f ? -1f : still.get();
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
