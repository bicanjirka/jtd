package td;

import td.dev.DevControls;
import td.enemy.Affix;
import td.enemy.BodyArchetype;
import td.enemy.EnemyCatalog;
import td.enemy.KindAffix;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.enemy.StatAffix;
import td.enemy.TrickAffix;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Every body an enemy that is no boss is drawn as, at every rank it has short of Boss, a share of them carrying the affixes
 * a body is to show, sent at once on every lane: far more bodies of far more kinds than a round sends, to learn what
 * their pictures cost in a crowd. Each body is sent as the ladder drawn with it that has the most ranks, the first of
 * them where two have as many.
 *
 * @param ladders every ladder of every built-in level, the first of each id, in the order the levels register them; a
 *                level that lacks one is given it, so whatever a sent enemy spawns or turns into can be made
 */
record EnemyCrowd(List<RankedEnemy> ladders) {

    /** The script's pace: each enemy enters this many ticks of a speed-1 walk after the one before it. */
    private static final int SPACING = 6;
    /** Every this many slots one carries an affix. */
    private static final int AFFIXED_EVERY = 3;
    private static final List<Affix> BODY_AFFIXES = Stream.concat(Arrays.stream(KindAffix.values()),
            Stream.of(StatAffix.ARMORED, StatAffix.PLATED, TrickAffix.EXALTED)).map(Affix.class::cast).toList();

    EnemyCrowd {
        ladders = List.copyOf(ladders);
    }

    /** The crowd of the enemies {@code catalogs} hold between them. */
    static EnemyCrowd of(List<EnemyCatalog> catalogs) {
        Map<String, RankedEnemy> first = new LinkedHashMap<>();
        catalogs.forEach(catalog -> catalog.ids().forEach(id -> first.putIfAbsent(id, catalog.ranked(id))));
        return new EnemyCrowd(List.copyOf(first.values()));
    }

    /** Sends the crowd on every lane of {@code engine}'s level, between rounds; the play is over once none is left. */
    HarnessPlay sent(GameEngine engine) {
        EnemyCatalog catalog = engine.getGameWorld().getEnemyCatalog();
        this.ladders.stream().filter(ladder -> !catalog.contains(ladder.id())).forEach(catalog::register);
        DevControls dev = new DevControls(engine.getGameWorld(), engine::cellHighlight, engine::roundsBefore);
        String script = "w" + SPACING + " " + String.join(" ", this.slots(dev));
        List<PathRuntime> lanes = engine.getGameWorld().level().paths();
        IntStream.range(0, lanes.size()).forEach(lane -> dev.spawnWave(script, Rank.GRUNT, lane));
        dev.runPending();
        return new HarnessPlay() {
            @Override
            public void send() {
                // It is out already.
            }

            @Override
            public boolean isOver() {
                return engine.outcome().isOver() || engine.isWaveReady() && engine.getGameWorld().enemies().aliveCount() == 0;
            }
        };
    }

    /** One slot for each body and rank, every {@link #AFFIXED_EVERY}th with the next affix in turn that it may carry. */
    private List<String> slots(DevControls dev) {
        List<String> slots = new ArrayList<>();
        int nextAffix = 0;
        for (RankedEnemy ladder : this.bodies().values()) {
            for (Rank rank : ranksOf(ladder)) {
                String plain = rank.name().toLowerCase(Locale.ROOT) + " " + ladder.id();
                if (slots.size() % AFFIXED_EVERY != AFFIXED_EVERY - 1) {
                    slots.add(plain);
                    continue;
                }
                int from = nextAffix;
                Optional<Integer> taken = IntStream.range(0, BODY_AFFIXES.size()).map(tried -> (from + tried) % BODY_AFFIXES.size())
                        .filter(at -> dev.checkWaveScript(affixed(plain, BODY_AFFIXES.get(at)), Rank.GRUNT, 0).wave().isPresent())
                        .boxed().findFirst();
                slots.add(taken.map(at -> affixed(plain, BODY_AFFIXES.get(at))).orElse(plain));
                nextAffix = taken.map(at -> at + 1).orElse(nextAffix);
            }
        }
        return slots;
    }

    /** Of the ladders that are no boss, for each body the one with the most ranks. */
    private Map<BodyArchetype, RankedEnemy> bodies() {
        Map<BodyArchetype, RankedEnemy> bodies = new EnumMap<>(BodyArchetype.class);
        this.ladders.stream().filter(ladder -> !ladder.isUnique()).forEach(ladder -> bodies.merge(
                ladder.definitionFor(Rank.GRUNT).archetype(), ladder,
                (kept, other) -> ranksOf(other).size() > ranksOf(kept).size() ? other : kept));
        return bodies;
    }

    private static List<Rank> ranksOf(RankedEnemy ladder) {
        return Arrays.stream(Rank.values()).filter(rank -> rank != Rank.BOSS && ladder.effectiveRank(rank) == rank).toList();
    }

    /** {@code slot} with {@code affix} written between its rank and its enemy. */
    private static String affixed(String slot, Affix affix) {
        int enemy = slot.indexOf(' ');
        return slot.substring(0, enemy) + " " + affix.word() + slot.substring(enemy);
    }
}
