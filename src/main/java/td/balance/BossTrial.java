package td.balance;

import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.level.LevelDefinition;
import td.save.GameSave;
import td.wave.PathDefinition;
import td.wave.WaveDefinition;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

/**
 * A boss sent alone down one lane of a level, against the game it finds there with all its credits spent: of many ways
 * to spend them drawn by lot, the one that stops it soonest.
 */
final class BossTrial {

    /** Where the boss is sent: {@code round} counts from 1 and {@code lane} from 0. */
    record Place(LevelDefinition level, int round, int lane) {
    }

    private static final String BOSS_ID = "trialboss";
    private static final int SPREES = 40;
    private static final long SEEDS = 4;
    /** A health is searched for this many times as high or low as the boss's own, to within this much of itself. */
    private static final int WIDEST = 64;
    private static final double PRECISION = 1.01;

    private final Place place;
    private final RankedEnemy boss;
    private final Optional<GameSave> before;
    private final PlayerSpec defender;

    /** @param before the game as the round begins; none for the level's start */
    BossTrial(Place place, RankedEnemy boss, Optional<GameSave> before) {
        this.place = place;
        this.boss = boss;
        this.before = before;
        this.defender = this.bestSpender();
    }

    /** The boss's own health. */
    int authoredHealth() {
        return this.boss.definitionFor(Rank.BOSS).baseHealth();
    }

    /**
     * How far along the lane a boss of {@code health} gets, 0 to 1, whichever body of its fight gets furthest; one that
     * leaks got as much further as the share of its health it had left.
     */
    double progressOf(int health) {
        BoardSurvey survey = this.survey(health);
        return LongStream.rangeClosed(1, SEEDS).parallel()
                .mapToDouble(seed -> this.play(survey, this.defender, seed).progress()).average().orElseThrow();
    }

    /** The health at which the boss gets as far as {@code progress}; as near as was searched if none does. */
    int healthFor(double progress) {
        double low = this.authoredHealth();
        double high = low;
        while (this.progressOf((int) high) < progress && high < (double) this.authoredHealth() * WIDEST) {
            low = high;
            high *= 2;
        }
        while (this.progressOf((int) low) > progress && low > (double) this.authoredHealth() / WIDEST) {
            high = low;
            low /= 2;
        }
        while (high / low > PRECISION) {
            double middle = Math.sqrt(low * high);
            if (this.progressOf((int) middle) < progress) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return (int) Math.round(low);
    }

    private PlayerSpec bestSpender() {
        BoardSurvey survey = this.survey(this.authoredHealth());
        SearchingPlayer.Limits limits = Contestant.field(0).getFirst().limits();
        Fight best = IntStream.range(0, SPREES).parallel()
                .mapToObj(lot -> this.play(survey, SearchingPlayer.spender(limits, lot), 1))
                .toList().stream().min(Comparator.comparingDouble(Fight::progress)).orElseThrow();
        return ScriptedPlayer.spec("spender", best.bought());
    }

    /** How one fight went: how far the boss got, and what was bought before it. */
    private record Fight(double progress, List<PlayRecord.TimedAction> bought) {
    }

    private Fight play(BoardSurvey survey, PlayerSpec player, long seed) {
        PlayRecord played = LevelPlay.playRound(survey, player, seed, LevelPlay.Pacing.standard(), this.before,
                this.place.round()).record();
        double furthest = played.ends().stream().filter(one -> carriesTheFight(one.foe())).map(PlayRecord.EnemyEnd::spot)
                .mapToDouble(end -> end.progress() + end.healthLeft()).max()
                .orElseThrow(() -> new IllegalStateException("The boss neither fell nor leaked"));
        return new Fight(furthest, played.actions());
    }

    /** Whether {@code foe} is the boss, a body it broke into or a Champion it sent, and not a lesser enemy it called. */
    private static boolean carriesTheFight(PlayRecord.Foe foe) {
        return foe.rank() == Rank.BOSS || foe.rank() == Rank.CHAMPION;
    }

    /** The level with this round turned into the boss alone, at {@code health}. */
    private BoardSurvey survey(int health) {
        LevelDefinition level = this.place.level();
        List<RankedEnemy> natives = new ArrayList<>(level.customRankedEnemies());
        natives.add(this.boss.cloneAs(BOSS_ID, one -> one.withHealthAndPrice(health, one.price())));
        List<PathDefinition> lanes = IntStream.range(0, level.paths().size())
                .mapToObj(lane -> this.trialLane(level.paths().get(lane), lane)).toList();
        return BoardSurvey.of(level.withCustomRankedEnemies(natives).withPaths(lanes));
    }

    private PathDefinition trialLane(PathDefinition lane, int index) {
        List<WaveDefinition> waves = new ArrayList<>(lane.waves());
        waves.set(this.place.round() - 1, new WaveDefinition(index == this.place.lane() ? "boss " + BOSS_ID : "e"));
        return lane.withWaves(waves);
    }
}
