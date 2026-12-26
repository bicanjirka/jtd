package td.balance;

import td.GameEngine;
import td.balance.BenchLane.HouseCaster;
import td.balance.BenchLane.Stand;
import td.balance.BenchTeam.Member;
import td.level.LevelDefinition;
import td.path.Point;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.util.RandomSource;
import td.util.TickRate;
import td.wave.RoundDefinition;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * One round of a level on the level's own board, with towers standing on it from before it starts: whether they hold it
 * when every enemy has some percent of the health the level gives it.
 */
final class RoundStage {

    /** The kinds that see least of a path choose their cell first. */
    private static final List<TowerFactory.Type> CHOOSING = List.of(TowerFactory.Type.OBELISK, TowerFactory.Type.SCORCHER,
            TowerFactory.Type.BURST, TowerFactory.Type.SNIPER, TowerFactory.Type.AERIE, TowerFactory.Type.MORTAR,
            TowerFactory.Type.BEACON);
    /** A few leaks end no level, and the first of a round is mostly luck. */
    private static final int LEAKS_HELD = 3;
    private static final int LONGEST_WAIT_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    private static final int TICK_BUDGET = 27_000;
    private static final int LIVES = 1_000;
    private static final long HAND_SEED_SALT = 0x5DEECE66DL;

    private final String name;
    private final LevelDefinition level;
    private final BoardSurvey survey;

    private RoundStage(String name, LevelDefinition level, BoardSurvey survey) {
        this.name = name;
        this.level = level;
        this.survey = survey;
    }

    /** The round {@code words} name: a word of the level's name and the round, {@code hive/14}. */
    static RoundStage named(String words) {
        String[] parts = words.split("/", 2);
        LevelDefinition level = BuiltInLevels.named(parts[0]);
        if (parts.length < 2) {
            throw new IllegalArgumentException("Say which round of " + level.name() + ": " + words + "/3");
        }
        return of(words, level, Integer.parseInt(parts[1]));
    }

    /** Round {@code round} of {@code level}, counted from 1, with another behind it: a level's last round ends the level. */
    static RoundStage of(String name, LevelDefinition level, int round) {
        // A last round may not be set what to pay.
        RoundDefinition behind = new RoundDefinition(level.rounds().getFirst().lanes(), Optional.empty());
        LevelDefinition alone = level.withStartingLives(LIVES).withRounds(List.of(level.rounds().get(round - 1), behind));
        return new RoundStage(name, alone, BoardSurvey.of(alone));
    }

    String name() {
        return this.name;
    }

    /** {@code members}, each on the free cell that sees most path. */
    List<Stand> standing(List<Member> members) {
        List<Stand> stands = new ArrayList<>();
        for (Member member : members.stream().sorted(Comparator.comparingInt(one -> CHOOSING.indexOf(one.type()))).toList()) {
            Point best = this.survey.buildable().stream()
                    .filter(cell -> stands.stream().noneMatch(stand -> stand.cell().equals(cell)))
                    .max(Comparator.comparingDouble(cell -> this.survey.coverage(member.type(), cell)))
                    .orElseThrow(() -> new IllegalArgumentException("No cell left for a " + member.type() + " in " + this.name));
            stands.add(member.build().on(member.type(), best));
        }
        return stands;
    }

    /**
     * Whether {@code stands} let no more than a few enemies through, and no boss, at {@code percent} of the round's health, with the
     * spells of {@code casting} cast.
     */
    boolean holds(List<Stand> stands, Set<TowerFactory.Type> casting, double percent, long seed) {
        GameEngine engine = BenchLane.defended(this.level, stands, seed, HouseCaster.OFF);
        engine.getGameWorld().playtestRules().setEnemyHealthPercent(Math.toIntExact(Math.max(1, Math.round(percent))));
        List<Tower> built = engine.getTowers();
        List<Tower> casters = IntStream.range(0, stands.size()).filter(i -> casting.contains(stands.get(i).type()))
                .mapToObj(built::get).toList();
        CastingHand hand = new CastingHand(casters, LONGEST_WAIT_TICKS, RandomSource.seeded(seed ^ HAND_SEED_SALT));
        engine.requestNextWave();
        int tick = 0;
        do {
            tick++;
            engine.doTick(tick);
            hand.afterTick(tick);
        } while (tick < TICK_BUDGET && !engine.isWaveReady() && !engine.outcome().isOver()
                && engine.getGameWorld().enemies().leaks() <= LEAKS_HELD);
        // A round follows, so the level can only be over by being lost: to a boss, which takes every life.
        return tick < TICK_BUDGET && !engine.outcome().isOver() && engine.getGameWorld().enemies().leaks() <= LEAKS_HELD;
    }
}
