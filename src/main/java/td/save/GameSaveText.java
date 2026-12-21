package td.save;

import td.damage.DamageCount;
import td.damage.DamageMix;
import td.economy.EconomyState;
import td.path.Breach;
import td.path.Point;
import td.path.Vec2;
import td.result.BossRow;
import td.tower.TowerBests;
import td.tower.TowerFactory;
import td.tower.TowerTally;
import td.tower.TowerTotals;
import td.tower.TowerUse;
import td.tower.ability.AbilityUnits;
import td.tower.mortar.ShellKind;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A {@link GameSave} as plain text, one fact a line, so a save can be read and edited by hand:
 * <pre>
 * format 2
 * level Curly Path
 * wave 17
 * economy 120 3400 5
 * seed -4116902350129335519
 * leaked 3 9
 * bonus 0 40
 * damage 1250000 480000
 * truedamage 0 36000
 * tower SNIPER 6 11 400 123456 40 paid=120 xp+=0.25 best=5400 sniper.head.x.1 sniper.head.x.2
 * tower AERIE 8 4 420 98000 31 paid=20 charge=2.5625 aerie.ruby aerie.moonstone
 * magazine 3 5 fired=TAR NORMAL HEAVY NORMAL NAPALM NORMAL NORMAL
 * spells 0 SNIPER BURST
 * breach 0 1 minotaur 6.5 6.48 1.5707963267948966
 * sold MORTAR 2 61000 12 best=3000 blast=14000x6
 * boss yeti 1320 KILLED 412
 * </pre>
 * The format line names the text's version: a save of another version is refused rather than read wrong, since the
 * upgrades a tower owns are kept by id and ids change between versions. The economy line is credits, score and
 * lives. {@code leaked} lists the 0-based rounds an enemy escaped, and a {@code bonus} line is a round and the clear
 * bonus it paid. {@code damage} is the physical and magic damage landed, {@code truedamage} how much of each was
 * true damage. A tower line is its type, cell, XP, damage dealt, kills, then {@code key=value} facts (what it was
 * bought for, {@code unused=tower} for a tower no wave has run with, the fraction of XP carried, what each ability
 * whose bar is kept holds, in units, in the order bought, its biggest hit and its biggest blast with how many
 * enemies that caught), then the upgrades it owns in the order bought, a {@code +} before each one bought since the
 * last wave ran. A {@code magazine} line is the cell of a Mortar, the shell it fired last when it has fired one, and
 * the shells it had ready, front first. The {@code spells} line is the player's spell bar: a stock of casts kept
 * between waves, then the bar's slots in their order. A {@code breach} line is a wall down: its lane, its number on it, the enemy
 * that brought it down, and where that one was, in cells, and faced. A {@code sold} line is what the towers of one
 * type sold so far did: how many, damage dealt, kills, and the best of them as on a tower line. A {@code boss} line
 * is a Boss fight that ended: the enemy, the game ticks it took, how it ended and what it scored. Every line but
 * format, level, wave and economy may be left out, and none may state again what another line, or a word of its own
 * line, has stated.
 */
public final class GameSaveText {

    /** The version this game writes and reads. */
    static final int FORMAT = 25;
    private static final int TOWER_FIELDS = 7;
    private static final int BREACH_FIELDS = 7;
    private static final int SOLD_FIELDS = 5;
    private static final String BEST_HIT = "best=";
    private static final String BEST_BLAST = "blast=";

    private GameSaveText() {
    }

    public static String write(GameSave save) {
        StringBuilder text = new StringBuilder()
                .append("format ").append(FORMAT).append('\n')
                .append("level ").append(save.level()).append('\n')
                .append("wave ").append(save.nextWave()).append('\n')
                .append("economy ").append(save.economy().credits()).append(' ').append(save.economy().score())
                .append(' ').append(save.economy().lives()).append('\n');
        if (save.seed() != 0L) {
            text.append("seed ").append(save.seed()).append('\n');
        }
        if (!save.history().leaked().isEmpty()) {
            text.append("leaked");
            save.history().leaked().stream().sorted().forEach(round -> text.append(' ').append(round));
            text.append('\n');
        }
        save.history().bonusesPaid().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(paid ->
                text.append("bonus ").append(paid.getKey()).append(' ').append(paid.getValue()).append('\n'));
        appendMix(text, "damage", save.damage().mix());
        appendMix(text, "truedamage", save.damage().pure());
        for (TowerSave tower : save.towers()) {
            TowerTally tally = tower.tally();
            text.append("tower ").append(tower.type().name()).append(' ').append(tower.cell().x()).append(' ')
                    .append(tower.cell().y()).append(' ').append(tally.xp())
                    .append(' ').append(tally.damageDealt()).append(' ').append(tally.kills());
            tower.paid().ifPresent(paid -> text.append(" paid=").append(paid));
            if (!tower.use().towerUsed()) {
                text.append(" unused=tower");
            }
            if (tally.xpCarried() != 0f) {
                text.append(" xp+=").append(tally.xpCarried());
            }
            if (!tally.charges().isEmpty()) {
                text.append(" charge=").append(String.join(",",
                        tally.charges().stream().map(AbilityUnits::inText).toList()));
            }
            appendBests(text, tally.bests());
            tower.nodes().forEach(node -> text.append(' ')
                    .append(tower.use().towerUsed() && tower.use().unusedNodes().contains(node) ? "+" : "")
                    .append(node));
            text.append('\n');
        }
        for (MagazineLoad magazine : save.magazines()) {
            text.append("magazine ").append(magazine.mortar().x()).append(' ').append(magazine.mortar().y());
            magazine.lastFired().ifPresent(fired -> text.append(" fired=").append(fired.name()));
            magazine.shells().forEach(shell -> text.append(' ').append(shell.name()));
            text.append('\n');
        }
        if (!save.spells().isEmpty()) {
            text.append("spells ").append(save.spells().stock());
            save.spells().slots().forEach(slot -> text.append(' ').append(slot));
            text.append('\n');
        }
        for (BreachSave saved : save.breaches()) {
            Breach breach = saved.breach();
            text.append("breach ").append(saved.lane()).append(' ').append(breach.wall()).append(' ').append(breach.by())
                    .append(' ').append(breach.at().x()).append(' ').append(breach.at().y())
                    .append(' ').append(breach.facingRadians()).append('\n');
        }
        save.sold().byType().forEach((type, total) -> {
            text.append("sold ").append(type.name()).append(' ').append(total.count()).append(' ').append(total.damage())
                    .append(' ').append(total.kills());
            appendBests(text, total.bests());
            text.append('\n');
        });
        for (BossRow boss : save.bosses()) {
            text.append("boss ").append(boss.enemy()).append(' ').append(boss.ticks()).append(' ').append(boss.end().name())
                    .append(' ').append(boss.score()).append('\n');
        }
        return text.toString();
    }

    private static void appendMix(StringBuilder text, String key, DamageMix mix) {
        if (!mix.equals(DamageMix.none())) {
            text.append(key).append(' ').append(mix.physical()).append(' ').append(mix.magic()).append('\n');
        }
    }

    private static void appendBests(StringBuilder text, TowerBests bests) {
        if (bests.hit() > 0) {
            text.append(' ').append(BEST_HIT).append(bests.hit());
        }
        if (bests.blast() > 0) {
            text.append(' ').append(BEST_BLAST).append(bests.blast()).append('x').append(bests.blastCaught());
        }
    }

    /** The save {@code text} describes, or what is wrong with it. */
    public static Read read(String text) {
        String level = "";
        int format = 0;
        int wave = 0;
        long seed = 0L;
        Optional<EconomyState> economy = Optional.empty();
        Set<Integer> leaked = new HashSet<>();
        Map<Integer, Integer> bonuses = new HashMap<>();
        DamageMix damage = DamageMix.none();
        DamageMix pure = DamageMix.none();
        Map<TowerFactory.Type, TowerTotals.Total> sold = new EnumMap<>(TowerFactory.Type.class);
        List<BossRow> bosses = new ArrayList<>();
        List<TowerSave> towers = new ArrayList<>();
        List<MagazineLoad> magazines = new ArrayList<>();
        List<BreachSave> breaches = new ArrayList<>();
        SpellsSave spells = SpellsSave.none();
        Set<String> stated = new HashSet<>();
        // A Windows editor may save the text with a byte order mark, which strip() keeps.
        String unmarked = text.startsWith("﻿") ? text.substring(1) : text;
        for (String raw : unmarked.split("\n")) {
            String line = raw.strip();
            if (line.isEmpty()) {
                continue;
            }
            String[] words = line.split("\\s+");
            if (words.length < fieldsOf(words[0])) {
                return Read.problem("Too short: " + line);
            }
            if (words.length > fieldsOf(words[0]) && !takesMore(words[0])) {
                return Read.problem("Too long: " + line);
            }
            try {
                Optional<String> fact = factOf(words);
                if (fact.filter(stated::contains).isPresent()) {
                    return Read.problem("Stated twice: " + line);
                }
                fact.ifPresent(stated::add);
                switch (words[0]) {
                    case "format" -> format = Integer.parseInt(words[1]);
                    case "level" -> level = line.substring("level".length()).strip();
                    case "wave" -> wave = Integer.parseInt(words[1]);
                    case "seed" -> seed = Long.parseLong(words[1]);
                    case "leaked" -> Arrays.stream(words).skip(1).map(Integer::parseInt).forEach(leaked::add);
                    case "bonus" -> bonuses.put(Integer.parseInt(words[1]), Integer.parseInt(words[2]));
                    case "damage" -> damage = new DamageMix(Long.parseLong(words[1]), Long.parseLong(words[2]));
                    case "truedamage" -> pure = new DamageMix(Long.parseLong(words[1]), Long.parseLong(words[2]));
                    case "sold" -> {
                        Optional<TowerFactory.Type> type = type(words[1]);
                        Optional<TowerBests> bests = bests(List.of(words).subList(SOLD_FIELDS, words.length));
                        if (type.isEmpty() || bests.isEmpty()) {
                            return Read.problem("Not towers sold: " + line);
                        }
                        sold.put(type.get(), new TowerTotals.Total(Integer.parseInt(words[2]), Long.parseLong(words[3]),
                                Integer.parseInt(words[4]), bests.get()));
                    }
                    case "boss" -> {
                        Optional<BossRow> boss = boss(words);
                        if (boss.isEmpty()) {
                            return Read.problem("Not a Boss fight: " + line);
                        }
                        bosses.add(boss.get());
                    }
                    case "magazine" -> {
                        Optional<MagazineLoad> magazine = magazine(words);
                        if (magazine.isEmpty()) {
                            return Read.problem("Not a magazine: " + line);
                        }
                        magazines.add(magazine.get());
                    }
                    case "breach" -> {
                        Optional<BreachSave> breach = breach(words);
                        if (breach.isEmpty()) {
                            return Read.problem("Not a breach: " + line);
                        }
                        breaches.add(breach.get());
                    }
                    case "spells" -> {
                        int stock = Integer.parseInt(words[1]);
                        if (stock < 0) {
                            return Read.problem("Not a stock: " + line);
                        }
                        spells = new SpellsSave(stock, Arrays.asList(words).subList(2, words.length));
                    }
                    case "economy" -> economy = Optional.of(new EconomyState(Integer.parseInt(words[1]),
                            Integer.parseInt(words[2]), Integer.parseInt(words[3])));
                    case "tower" -> {
                        Optional<TowerSave> tower = tower(words);
                        if (tower.isEmpty()) {
                            return Read.problem("Not a tower: " + line);
                        }
                        towers.add(tower.get());
                    }
                    default -> {
                        return Read.problem("Unknown line: " + line);
                    }
                }
            } catch (NumberFormatException e) {
                return Read.problem("Can't read: " + line);
            }
        }
        if (format != FORMAT) {
            return Read.problem("A save of another version of the game: format " + format + ", not " + FORMAT);
        }
        if (level.isEmpty() || wave < 1 || economy.isEmpty()) {
            return Read.problem("A save needs a level, a wave and an economy line");
        }
        return Read.of(GameSave.of(level, wave, economy.get(), towers).withSeed(seed)
                .withHistory(new RoundHistory(leaked, bonuses)).withDamage(DamageCount.of(damage, pure)).withMagazines(magazines)
                .withBreaches(breaches).withSold(new TowerTotals(sold)).withBosses(bosses).withSpells(spells));
    }

    /** How many words a line starting with {@code key} has at least, the key included. */
    private static int fieldsOf(String key) {
        return switch (key) {
            case "format", "wave", "seed", "spells" -> 2;
            case "bonus", "damage", "truedamage" -> 3;
            case "economy" -> 4;
            case "magazine" -> 4;
            case "tower" -> TOWER_FIELDS;
            case "breach" -> BREACH_FIELDS;
            case "sold", "boss" -> SOLD_FIELDS;
            default -> 1;
        };
    }

    /** Whether a line starting with {@code key} may hold more words than {@link #fieldsOf} it. */
    private static boolean takesMore(String key) {
        return switch (key) {
            case "format", "wave", "seed", "bonus", "damage", "truedamage", "economy", "breach", "boss" -> false;
            default -> true;
        };
    }

    /**
     * What a line states that no other line of the save may state as well, or nothing for a line a save holds many of.
     * A second statement of a fact is refused rather than let one of the two win.
     */
    private static Optional<String> factOf(String[] words) {
        return switch (words[0]) {
            case "bonus" -> Optional.of("bonus " + Integer.parseInt(words[1]));
            case "magazine" -> Optional.of("magazine " + Integer.parseInt(words[1]) + " " + Integer.parseInt(words[2]));
            case "breach" -> Optional.of("breach " + Integer.parseInt(words[1]) + " " + Integer.parseInt(words[2]));
            case "sold" -> Optional.of("sold " + words[1].toUpperCase(Locale.ROOT));
            case "tower", "boss" -> Optional.empty();
            default -> Optional.of(words[0]);
        };
    }

    private static Optional<MagazineLoad> magazine(String[] words) {
        List<ShellKind> shells = new ArrayList<>();
        Optional<ShellKind> lastFired = Optional.empty();
        for (String word : List.of(words).subList(3, words.length)) {
            boolean fired = word.startsWith("fired=");
            String name = fired ? word.substring("fired=".length()) : word;
            Optional<ShellKind> kind = Arrays.stream(ShellKind.values()).filter(each -> each.name().equals(name))
                    .findFirst();
            if (kind.isEmpty()) {
                return Optional.empty();
            }
            if (fired && lastFired.isPresent()) {
                return Optional.empty();
            }
            if (fired) {
                lastFired = kind;
            } else {
                shells.add(kind.get());
            }
        }
        return Optional.of(new MagazineLoad(new Point(Integer.parseInt(words[1]), Integer.parseInt(words[2])), shells,
                lastFired));
    }

    private static Optional<BreachSave> breach(String[] words) {
        int lane = Integer.parseInt(words[1]);
        int wall = Integer.parseInt(words[2]);
        Vec2 at = new Vec2(Double.parseDouble(words[4]), Double.parseDouble(words[5]));
        double facing = Double.parseDouble(words[6]);
        boolean known = lane >= 0 && wall >= 0 && Double.isFinite(at.x()) && Double.isFinite(at.y()) && Double.isFinite(facing);
        return known ? Optional.of(new BreachSave(lane, new Breach(wall, words[3], at, facing))) : Optional.empty();
    }

    private static Optional<TowerFactory.Type> type(String name) {
        return Arrays.stream(TowerFactory.Type.values())
                .filter(candidate -> candidate.name().equals(name.toUpperCase(Locale.ROOT))).findFirst();
    }

    private static Optional<BossRow> boss(String[] words) {
        int ticks = Integer.parseInt(words[2]);
        int score = Integer.parseInt(words[4]);
        return Arrays.stream(BossRow.End.values()).filter(end -> end.name().equals(words[3])).findFirst()
                .map(end -> new BossRow(words[1], end, ticks, score));
    }

    private static boolean isBest(String word) {
        return word.startsWith(BEST_HIT) || word.startsWith(BEST_BLAST);
    }

    /** The bests {@code words} state; empty when one states anything else, or a best again. */
    private static Optional<TowerBests> bests(List<String> words) {
        TowerBests bests = TowerBests.none();
        Set<String> stated = new HashSet<>();
        for (String word : words) {
            if (!isBest(word) || !stated.add(word.startsWith(BEST_HIT) ? BEST_HIT : BEST_BLAST)) {
                return Optional.empty();
            }
            if (word.startsWith(BEST_HIT)) {
                bests = bests.afterHit(Long.parseLong(word.substring(BEST_HIT.length())));
            } else {
                String[] blast = word.substring(BEST_BLAST.length()).split("x", -1);
                if (blast.length != 2) {
                    return Optional.empty();
                }
                bests = bests.afterBlast(Long.parseLong(blast[0]), Integer.parseInt(blast[1]));
            }
        }
        return Optional.of(bests);
    }

    private static Optional<TowerSave> tower(String[] words) {
        Optional<TowerFactory.Type> type = type(words[1]);
        List<String> facts = List.of(words).subList(TOWER_FIELDS, words.length);
        Optional<TowerBests> bests = bests(facts.stream().filter(GameSaveText::isBest).toList());
        if (type.isEmpty() || bests.isEmpty()) {
            return Optional.empty();
        }
        Optional<Integer> paid = Optional.empty();
        Optional<Float> carried = Optional.empty();
        Optional<List<AbilityUnits>> charges = Optional.empty();
        boolean towerUsed = true;
        List<String> nodes = new ArrayList<>();
        Set<String> unused = new HashSet<>();
        for (String word : facts.stream().filter(word -> !isBest(word)).toList()) {
            if (word.startsWith("paid=")) {
                if (paid.isPresent()) {
                    return Optional.empty();
                }
                paid = Optional.of(Integer.parseInt(word.substring("paid=".length())));
            } else if (word.startsWith("xp+=")) {
                float xp = Float.parseFloat(word.substring("xp+=".length()));
                if (carried.isPresent() || !Float.isFinite(xp)) {
                    return Optional.empty();
                }
                carried = Optional.of(xp);
            } else if (word.startsWith("charge=")) {
                Optional<List<AbilityUnits>> kept = charges(word.substring("charge=".length()));
                if (charges.isPresent() || kept.isEmpty()) {
                    return Optional.empty();
                }
                charges = kept;
            } else if (word.equals("unused=tower")) {
                if (!towerUsed) {
                    return Optional.empty();
                }
                towerUsed = false;
            } else if (word.startsWith("+")) {
                nodes.add(word.substring(1));
                unused.add(word.substring(1));
            } else {
                nodes.add(word);
            }
        }
        TowerTally tally = TowerTally.of(Integer.parseInt(words[4]), Long.parseLong(words[5]),
                Integer.parseInt(words[6])).withXpCarried(carried.orElse(0f)).withCharges(charges.orElse(List.of()))
                .withBests(bests.get());
        TowerSave tower = TowerSave.of(type.get(),
                new Point(Integer.parseInt(words[2]), Integer.parseInt(words[3])), nodes, tally)
                .withUse(new TowerUse(towerUsed, unused));
        return Optional.of(paid.map(tower::withPaid).orElse(tower));
    }

    /** The kept charges a tower's {@code charge=} word lists, comma between; empty when one is no amount. */
    private static Optional<List<AbilityUnits>> charges(String list) {
        List<AbilityUnits> charges = new ArrayList<>();
        for (String each : list.split(",", -1)) {
            Optional<AbilityUnits> charge = AbilityUnits.fromText(each);
            if (charge.isEmpty()) {
                return Optional.empty();
            }
            charges.add(charge.get());
        }
        return Optional.of(charges);
    }

    /** A save's text read: the save, or the problem that stops it. */
    public record Read(Optional<GameSave> save, String problem) {

        static Read of(GameSave save) {
            return new Read(Optional.of(save), "");
        }

        static Read problem(String problem) {
            return new Read(Optional.empty(), problem);
        }
    }
}
