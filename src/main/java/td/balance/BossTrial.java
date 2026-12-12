package td.balance;

import td.enemy.BossPower;
import td.level.LevelDefinition;
import td.save.GameSave;
import td.wave.RoundDefinition;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

/**
 * A type boss placed in a level's round (the feature request's "Boss power"): where the lane's wave script writes it, or
 * at the end of that script, with its company, the other lanes and the game as the round begins. The defence is what
 * that game holds with all its credits spent on the spot: of many ways to spend them drawn by lot, the one that stops the
 * boss soonest at the power written. Only the power changes between plays.
 */
final class BossTrial {

    /** Where the boss is sent: {@code round} counts from 1 and {@code lane} from 0. */
    record Place(LevelDefinition level, int round, int lane) {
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

        boolean wins() {
            return this.won == this.seeds;
        }
    }

    private static final int SPREES = 40;
    private static final long SEEDS = 4;

    private final Place place;
    private final String bossId;
    private final Optional<GameSave> before;
    private final Pattern written;
    // Only looked up, never walked.
    private final Map<Integer, BoardSurvey> surveys = new ConcurrentHashMap<>();
    private final PlayerSpec defender;

    /** @param before the game as the round begins; none for the level's start */
    BossTrial(Place place, String bossId, Optional<GameSave> before) {
        this.place = place;
        this.bossId = bossId;
        this.before = before;
        this.written = Pattern.compile("\\bboss(\\d*)( +" + Pattern.quote(bossId) + ")(?=[ )]|$)");
        this.defender = this.bestSpender();
    }

    /** The power the lane's script gives the boss; the standard where it is added. */
    int writtenPower() {
        Matcher boss = this.written.matcher(this.script());
        return boss.find() && !boss.group(1).isEmpty() ? Integer.parseInt(boss.group(1))
                : BossPower.standard().percent();
    }

    /** The round with the boss at {@code power}, every seed played. */
    Outcome at(int power) {
        BoardSurvey survey = this.survey(power);
        List<PlayRecord> plays = LongStream.rangeClosed(1, SEEDS).parallel()
                .mapToObj(seed -> this.play(survey, this.defender, seed)).toList();
        int won = (int) plays.stream().filter(play -> play.result().leaks() == 0).count();
        int lost = plays.stream().mapToInt(play -> play.result().livesLost()).max().orElseThrow();
        double reach = plays.stream().mapToDouble(play -> reach(play.ends())).average().orElseThrow();
        return new Outcome(won, (int) SEEDS, lost, reach);
    }

    private PlayerSpec bestSpender() {
        BoardSurvey survey = this.survey(this.writtenPower());
        SearchingPlayer.Limits limits = Contestant.field(0).getFirst().limits();
        PlayRecord best = IntStream.range(0, SPREES).parallel()
                .mapToObj(lot -> this.play(survey, SearchingPlayer.spender(limits, lot), 1)).toList().stream()
                .min(Comparator.comparingDouble((PlayRecord play) -> reach(play.ends()))).orElseThrow();
        return ScriptedPlayer.spec("spender", best.actions());
    }

    private PlayRecord play(BoardSurvey survey, PlayerSpec player, long seed) {
        return LevelPlay.playRound(survey, player, seed, LevelPlay.Pacing.standard(), this.before, this.place.round())
                .record();
    }

    /**
     * How far the boss got, by whichever of its bodies got furthest, its company left out; one that leaked got as much
     * further as the share of its health it had left.
     */
    static double reach(List<PlayRecord.EnemyEnd> ends) {
        return ends.stream().filter(one -> one.foe().ofTheBoss()).map(PlayRecord.EnemyEnd::spot)
                .mapToDouble(end -> end.progress() + end.healthLeft()).max()
                .orElseThrow(() -> new IllegalStateException("The boss neither fell nor leaked"));
    }

    private String script() {
        return this.place.level().rounds().get(this.place.round() - 1).lane(this.place.lane());
    }

    private BoardSurvey survey(int power) {
        return this.surveys.computeIfAbsent(power, at -> BoardSurvey.of(this.level(at)));
    }

    /** The level with the place's lane sending the boss at {@code power}. */
    private LevelDefinition level(int power) {
        LevelDefinition level = this.place.level();
        Matcher boss = this.written.matcher(this.script());
        String powered = boss.find() ? boss.replaceFirst("boss" + power + "$2")
                : this.script() + " boss" + power + " " + this.bossId;
        RoundDefinition round = level.rounds().get(this.place.round() - 1);
        List<String> lanes = new ArrayList<>(round.lanes());
        lanes.set(this.place.lane(), powered);
        List<RoundDefinition> rounds = new ArrayList<>(level.rounds());
        rounds.set(this.place.round() - 1, new RoundDefinition(lanes, round.clearBonus()));
        return level.withRounds(rounds);
    }
}
