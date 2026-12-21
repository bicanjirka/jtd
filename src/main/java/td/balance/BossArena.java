package td.balance;

import td.GameEngine;
import td.enemy.BossPower;
import td.enemy.RankedEnemy;
import td.level.LevelDefinition;
import td.tower.Tower;
import td.tower.mortar.MortarTower;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.util.RandomSource;
import td.util.ThreadConfined;
import td.wave.RoundDefinition;
import td.world.GameHost;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.stream.LongStream;
import java.util.stream.Stream;

/**
 * The boss benchmark's board (the feature request's "Boss power"): one lane, empty, a purse to spend before
 * one round that sends the boss alone, and every tower standing with the XP that opens its last tier, so it holds every
 * tier's own bonus and may buy any node. A seed is won only if no life is lost, whatever leaks, the boss or its company,
 * and a defence wins where it wins nearly every seed. A search tries defences on a few seeds; they are judged on others,
 * so a defence fitted to the rolls it was found on gains nothing.
 * <p>
 * The verdict is a share of seeds, and not a place on the Walker scale the rest of the pipeline measures on, because a
 * boss's 100 is the owner's definition: the most health at which a general team still wins, losing no life. It holds for
 * bosses alone (docs/features/shipped/FEATURE-champion-rank-and-type-bosses.md, "Boss power").
 */
final class BossArena {

    /** The purse unless a run asks for another. */
    static final int CREDITS = 1600;
    private static final long SEEDS = 4;
    /** The first of the seeds a defence is judged on unless a run asks for others; none is one a search tries it on. */
    static final long JUDGED_FROM = 101;
    private static final long JUDGED = 12;
    /** The share of its seeds, in percent, a defence must win to win. */
    private static final int WINS_PERCENT = 85;
    private static final String LEVEL = "hive";

    private final LevelDefinition lane;
    private final String bossId;
    private final int credits;
    private final List<RankedEnemy> natives;
    private final long judgedFrom;
    // Only looked up, never walked.
    private final Map<Integer, BoardSurvey> surveys = new ConcurrentHashMap<>();

    /**
     * The boss on the empty board of {@code lane}, whose level also knows {@code natives}, such as a boss changed to be
     * weighed, judging on the seeds from {@code judgedFrom}: another run on others is another sample of the same verdict.
     */
    BossArena(LevelDefinition lane, String bossId, int credits, List<RankedEnemy> natives, long judgedFrom) {
        this.lane = lane;
        this.bossId = bossId;
        this.credits = credits;
        this.natives = List.copyOf(natives);
        this.judgedFrom = judgedFrom;
    }

    /** One on the lane every type boss is levelled on. */
    static BossArena onTheBenchmark(String bossId, int credits, List<RankedEnemy> natives, long judgedFrom) {
        return new BossArena(BuiltInLevels.named(LEVEL), bossId, credits, natives, judgedFrom);
    }

    /**
     * How one defence did against the boss at one power.
     *
     * @param won   on how many seeds it lost no life
     * @param seeds how many were played
     * @param reach how far along the lane the boss got, on average, 0 to 1; above 1 it leaked, with that share of its
     *              health left
     */
    record Trial(int won, int seeds, double reach) {

        private static final Comparator<Trial> BETTER_FIRST = Comparator.comparingInt(Trial::won).reversed()
                .thenComparingDouble(Trial::reach);

        boolean wins() {
            return this.won * 100 >= this.seeds * WINS_PERCENT;
        }

        boolean beats(Trial other) {
            return BETTER_FIRST.compare(this, other) < 0;
        }
    }

    /** What a defence may spend. */
    int credits() {
        return this.credits;
    }

    /** The board as a player surveys it with the boss at {@code power}; its cells are the same at every power. */
    BoardSurvey survey(int power) {
        return this.surveys.computeIfAbsent(power, at -> BoardSurvey.of(this.level(at)));
    }

    private LevelDefinition level(int power) {
        return this.lane.withStartingCredits(this.credits)
                .withCustomRankedEnemies(Stream.concat(this.lane.customRankedEnemies().stream(), this.natives.stream())
                        .toList())
                .withRounds(List.of(RoundDefinition.of("boss" + power + " " + this.bossId)));
    }

    /** What {@code defence} leaves of the purse once built and bought in its order; none if the purse does not cover it. */
    OptionalInt left(BossDefence defence) {
        GameEngine engine = GameEngine.housePlayed(GameHost.noOp(), RandomSource.seeded(0));
        engine.loadLevel(this.level(BossPower.standard().percent()));
        for (BossDefence.Post post : defence.posts()) {
            if (Turn.place(engine, post.type(), post.cell())
                    .filter(tower -> stand(tower, post.loadout(), tower::buyUpgrade)).isEmpty()) {
                return OptionalInt.empty();
            }
        }
        return OptionalInt.of(engine.getGameWorld().economy().getCredits());
    }

    /** How {@code defence} does against the boss at {@code power} on the seeds a search tries it on. */
    Trial trial(BossDefence defence, int power) {
        return this.played(defence, power, LongStream.rangeClosed(1, SEEDS));
    }

    /** How {@code defence} does against the boss at {@code power} on the seeds it is judged on. */
    Trial judge(BossDefence defence, int power) {
        return this.played(defence, power, LongStream.range(this.judgedFrom, this.judgedFrom + JUDGED));
    }

    /** The most power at which {@code defence} wins. */
    OptionalInt limit(BossDefence defence) {
        return PowerLimit.of(power -> this.judge(defence, power).wins());
    }

    private Trial played(BossDefence defence, int power, LongStream seeds) {
        if (this.left(defence).isEmpty()) {
            throw new IllegalArgumentException(this.credits + " credits do not build " + defence.kinds()
                    + " with their nodes: its trial would say nothing of it");
        }
        BoardSurvey survey = this.survey(power);
        List<PlayRecord> plays = seeds.parallel()
                .mapToObj(seed -> LevelPlay.play(survey, DefencePlayer.spec(defence), seed, LevelPlay.Pacing.standard()))
                .toList();
        int won = (int) plays.stream().filter(play -> play.actions().size() == defence.actionCount()
                && play.result().leaks() == 0 && play.result().roundsCleared() == play.result().roundCount()).count();
        double reach = plays.stream().mapToDouble(play -> BossTrial.reach(play.ends())).average().orElseThrow();
        return new Trial(won, plays.size(), reach);
    }

    /**
     * Gives a tower just built the XP of its last tier and buys its loadout with {@code buy}; whether every node went
     * through.
     */
    static boolean stand(Tower tower, BossDefence.Loadout loadout, Predicate<UpgradeNode> buy) {
        UpgradeTree tree = tower.upgradeTree();
        tower.earnXp(tree.tiers().getLast().xp());
        for (String id : loadout.owned()) {
            if (tree.node(id).filter(buy).isEmpty()) {
                return false;
            }
        }
        MortarTower.drawMagazineAfresh(tower);
        return true;
    }

    /** Builds a whole defence before the round, then only watches. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class DefencePlayer implements Player {

        private final BossDefence defence;
        private boolean built;

        private DefencePlayer(BossDefence defence) {
            this.defence = defence;
        }

        static PlayerSpec spec(BossDefence defence) {
            return new PlayerSpec("boss bench", (_, _) -> new DefencePlayer(defence));
        }

        @Override
        public void act(Turn turn) {
            if (this.built) {
                return;
            }
            this.built = true;
            for (BossDefence.Post post : this.defence.posts()) {
                if (turn.build(post.type(), post.cell())
                        .filter(tower -> stand(tower, post.loadout(), node -> turn.upgrade(tower, node))).isEmpty()) {
                    return;
                }
            }
        }
    }
}
