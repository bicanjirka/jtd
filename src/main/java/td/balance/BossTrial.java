package td.balance;

import td.enemy.EnemyCatalog;
import td.level.LevelDefinition;
import td.save.GameSave;
import td.wave.RoundDefinition;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;

/**
 * A boss placed in a level's round (the feature request's "Boss power"): where the lane's wave script writes it, or
 * at the end of that script, with its company, the other lanes and the game as the round begins. The defence is what
 * that game holds with all its credits spent on the spot: of the stored play's own purchases there and many ways drawn by lot, the one that loses the
 * fewest lives at the power written, then stops the boss soonest. Only the power changes between plays.
 */
final class BossTrial {

    /** Where the boss is sent: {@code round} counts from 1 and {@code lane} from 0. */
    record Place(LevelDefinition level, int round, int lane) {

        /** The script its lane sends, as {@code bossId} is tuned in it. */
        BossScript script(String bossId, EnemyCatalog catalog) {
            return new BossScript(this.level.rounds().get(this.round - 1).lane(this.lane), bossId, catalog);
        }
    }

    /**
     * Where the round begins.
     *
     * @param game   the game the best player's stored play had; none for the level's start
     * @param lives  what the rounds before it left of the level's lives
     * @param bought what that play bought for the round and in it
     */
    record Start(Optional<GameSave> game, int lives, List<PlayRecord.TimedAction> bought) {
    }

    /**
     * How the round went at one power, over every seed.
     *
     * @param won   on how many seeds it cost no life
     * @param lost  the most lives one seed lost
     * @param reach how far along the lane the boss got, on average, 0 to 1; above 1 it leaked, with that share of its
     *              health left
     */
    record Outcome(int won, int seeds, int lost, double reach) {

        /** What {@code plays} of the round, one a seed, came to. */
        static Outcome of(List<LevelPlay.Segment> plays) {
            return new Outcome((int) plays.stream().filter(play -> BossTrial.lost(play) == 0).count(), plays.size(),
                    plays.stream().mapToInt(BossTrial::lost).max().orElseThrow(),
                    plays.stream().mapToDouble(play -> BossTrial.reach(play.record().ends())).average().orElseThrow());
        }

        boolean wins() {
            return this.won == this.seeds;
        }
    }

    private static final int SPREES = 40;
    private static final long SEEDS = 4;
    private static final double UNFINISHED = 2;
    /** The verdict a limit is searched by comes first: a defence that fells the boss and lets its company by loses. */
    static final Comparator<LevelPlay.Segment> HOLDS_THEN_STOPS_SOONEST = Comparator.comparingInt(BossTrial::lost)
            .thenComparingInt(play -> play.record().result().leaks())
            .thenComparingDouble(play -> reach(play.record().ends()));

    private final Place place;
    private final Start start;
    private final BossScript script;
    // Only looked up, never walked.
    private final Map<Integer, BoardSurvey> surveys = new ConcurrentHashMap<>();
    private final PlayerSpec defender;

    BossTrial(Place place, String bossId, EnemyCatalog catalog, Start start) {
        this.place = place;
        this.start = start;
        this.script = place.script(bossId, catalog);
        this.defender = this.bestSpender();
    }

    /** The power the lane's script gives the boss; the standard where it is added. */
    int writtenPower() {
        return this.script.power();
    }

    /** The round with the boss at {@code power}, every seed played. */
    Outcome at(int power) {
        BoardSurvey survey = this.survey(power);
        return Outcome.of(LongStream.rangeClosed(1, SEEDS).parallel()
                .mapToObj(seed -> this.play(survey, this.defender, seed)).toList());
    }

    private PlayerSpec bestSpender() {
        BoardSurvey survey = this.survey(this.writtenPower());
        SearchingPlayer.Limits limits = Contestant.field(0).getFirst().limits();
        Stream<PlayerSpec> ways = Stream.concat(Stream.of(ScriptedPlayer.spec("stored", this.start.bought())),
                IntStream.range(0, SPREES).mapToObj(lot -> SearchingPlayer.spender(limits, lot)));
        LevelPlay.Segment best = ways.parallel().map(way -> this.play(survey, way, 1)).toList().stream()
                .min(HOLDS_THEN_STOPS_SOONEST).orElseThrow();
        return ScriptedPlayer.spec("spender", best.record().actions());
    }

    private LevelPlay.Segment play(BoardSurvey survey, PlayerSpec player, long seed) {
        return LevelPlay.playRound(survey, player, seed, LevelPlay.Pacing.standard(), this.start.game(),
                this.place.round());
    }

    /** The lives the round cost; all of them when it was still running as the play ended, for nobody held it. */
    private static int lost(LevelPlay.Segment play) {
        PlayRecord.Result result = play.record().result();
        return play.isFinished() ? result.livesLost() : result.lives();
    }

    /**
     * How far the boss got, by whichever of its bodies got furthest, its company left out; one that leaked got as much
     * further as the share of its health it had left. A fight still running when the play ends counts as a leak at
     * full health.
     */
    static double reach(List<PlayRecord.EnemyEnd> ends) {
        return ends.stream().filter(one -> one.foe().ofTheBoss()).map(PlayRecord.EnemyEnd::spot)
                .mapToDouble(end -> end.progress() + end.healthLeft()).max()
                .orElse(UNFINISHED);
    }

    private BoardSurvey survey(int power) {
        return this.surveys.computeIfAbsent(power, at -> BoardSurvey.of(this.level(at)));
    }

    /** The level with the place's lane sending the boss at {@code power}. */
    private LevelDefinition level(int power) {
        LevelDefinition level = this.place.level();
        RoundDefinition round = level.rounds().get(this.place.round() - 1);
        List<String> lanes = new ArrayList<>(round.lanes());
        lanes.set(this.place.lane(), this.script.at(power));
        List<RoundDefinition> rounds = new ArrayList<>(level.rounds());
        rounds.set(this.place.round() - 1, new RoundDefinition(lanes, round.clearBonus()));
        return level.withRounds(rounds);
    }
}
