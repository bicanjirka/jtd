package td;

import td.enemy.Affix;
import td.enemy.EnemyCatalog;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;
import td.util.GameStartupException;
import td.wave.RoundDefinition;
import td.wave.WaveScript;
import td.world.GameHost;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What one play of the hunt starts from, all of it drawn from its seed: the level, the waves it sends, the purse and
 * the playtest rules.
 *
 * @param waves  0 for the level's own waves, else how many made-up ones take their place
 * @param dev    whether the dev panel's cheats are used in play
 * @param frames how many ticks pass between two frames, 0 for none
 */
record HuntSetup(long seed, int level, int waves, int credits, int lives, boolean gatesIgnored, int health, boolean dev,
                 int frames, double rate) {

    private static final Map<HuntSetup, LevelDefinition> DEFINITIONS = new ConcurrentHashMap<>();
    private static final String[] SHAPES = {"", "", "", "", "swarm", "line", "column", "drip", "flank"};

    static HuntSetup of(long seed, Profile profile) {
        Random random = new Random(seed * 7919 + 13);
        int level = random.nextInt(new BuiltInLevelCatalog().levels().size());
        boolean madeUp = profile != Profile.BOSS ? random.nextDouble() < 0.75 : true;
        boolean rich = random.nextDouble() < 0.7;
        double lives = random.nextDouble();
        return new HuntSetup(seed, level, madeUp ? 3 + random.nextInt(5) : 0,
                rich ? 200_000 : 0, lives < 0.45 ? 5000 : lives < 0.75 ? 1 + random.nextInt(4) : 0, rich && random.nextDouble() < 0.8,
                random.nextDouble() < 0.7 ? 100 : 20 + random.nextInt(400), profile == Profile.DEV,
                1 + random.nextInt(3), 0.02 + random.nextDouble() * 0.2);
    }

    enum Profile { PLAYER, BOSS, DEV }

    HuntSetup withoutFrames() {
        return new HuntSetup(this.seed, this.level, this.waves, this.credits, this.lives, this.gatesIgnored, this.health,
                this.dev, 0, this.rate);
    }

    /** The level it plays, drawn again until it loads: a boss that makes a stand needs a lane that passes there. */
    LevelDefinition definition() {
        return DEFINITIONS.computeIfAbsent(this.withoutFrames(), HuntSetup::drawn);
    }

    private static LevelDefinition drawn(HuntSetup setup) {
        for (int attempt = 0; ; attempt++) {
            LevelDefinition level = setup.drawnBy(setup.seed() + 1_000_003L * attempt);
            try {
                new GameEngine(GameHost.noOp()).loadLevel(level);
                return level;
            } catch (GameStartupException e) {
                if (attempt > 50) {
                    throw e;
                }
            }
        }
    }

    private LevelDefinition drawnBy(long seed) {
        LevelDefinition whole = new BuiltInLevelCatalog().levels().get(this.level);
        // From a later round half the time: few plays last until a level's second act or its last lanes.
        Random start = new Random(seed * 104_729 + 5);
        LevelDefinition built = start.nextBoolean() ? whole.fromRound(1 + start.nextInt(whole.rounds().size())) : whole;
        if (this.credits > 0) {
            built = built.withStartingCredits(this.credits);
        }
        if (this.lives > 0) {
            built = built.withStartingLives(this.lives);
        }
        return this.waves > 0 ? built.withRounds(this.madeUpRounds(built, seed)) : built;
    }

    static EnemyCatalog catalogOf(LevelDefinition level) {
        EnemyCatalog catalog = EnemyCatalog.builtIn();
        level.customEnemies().forEach(catalog::register);
        level.customRankedEnemies().forEach(catalog::register);
        return catalog;
    }

    private List<RoundDefinition> madeUpRounds(LevelDefinition level, long seed) {
        Random random = new Random(seed);
        EnemyCatalog catalog = catalogOf(level);
        List<RoundDefinition> rounds = new ArrayList<>();
        for (int round = 0; round < this.waves; round++) {
            List<String> lanes = new ArrayList<>();
            for (int lane = 0; lane < level.lanesIn(round + 1).size(); lane++) {
                lanes.add(script(random, catalog, 1 + random.nextInt(7)));
            }
            int pay = random.nextInt(30);
            // The last round is set no pay, and a third of the others none either.
            rounds.add(new RoundDefinition(lanes, round + 1 < this.waves && pay % 3 != 0 ? Optional.of(pay * 20) : Optional.empty()));
        }
        return rounds;
    }

    /** A wave script of up to {@code slots} slots that loads. */
    static String script(Random random, EnemyCatalog catalog, int slots) {
        StringBuilder script = new StringBuilder(random.nextInt(4) == 0 ? "w" + (3 + random.nextInt(40)) + " " : "");
        int bosses = 0;
        for (int slot = 0; slot < slots; slot++) {
            for (int attempt = 0; attempt < 60; attempt++) {
                String word = slot(random, catalog);
                boolean boss = word.contains("boss");
                if (boss && bosses >= 2) {
                    continue;
                }
                try {
                    WaveScript.parse(word, catalog);
                    script.append(word).append(random.nextInt(3) == 0 ? " e " : " ");
                    bosses += boss ? 1 : 0;
                    break;
                } catch (GameStartupException e) {
                    // Not a slot the grammar takes: draw another.
                }
            }
        }
        return script.toString().isBlank() ? "walker" : script.toString().trim();
    }

    private static String slot(Random random, EnemyCatalog catalog) {
        List<String> ids = catalog.ids();
        RankedEnemy enemy = catalog.ranked(ids.get(random.nextInt(ids.size())));
        Rank rank = random.nextInt(9) == 0 ? Rank.BOSS : Rank.values()[random.nextInt(5)];
        StringBuilder word = new StringBuilder();
        if (rank == Rank.BOSS) {
            return "boss" + (random.nextBoolean() ? "" : 10 + random.nextInt(200)) + " " + enemy.id();
        }
        if (random.nextInt(3) == 0) {
            word.append(1 + random.nextInt(4)).append(' ');
        }
        word.append(rank.name().toLowerCase()).append(' ');
        String shape = SHAPES[random.nextInt(SHAPES.length)];
        if (!shape.isEmpty()) {
            word.append(shape).append(' ');
            if (!shape.equals("flank")) {
                word.append(2 + random.nextInt(6)).append(' ');
            }
        }
        List<Affix> affixes = Affix.all();
        for (int i = random.nextInt(5) < 2 ? 1 + random.nextInt(3) : 0; i > 0; i--) {
            Affix affix = affixes.get(random.nextInt(affixes.size()));
            word.append(affix.word()).append(' ');
        }
        return word.append(enemy.id()).toString();
    }
}
