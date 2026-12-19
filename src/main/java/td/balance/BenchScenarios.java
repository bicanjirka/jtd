package td.balance;

import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.level.LevelDefinition;
import td.path.Point;
import td.tower.TowerFactory;
import td.wave.WaveScript;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The tower bench's scenarios, content of the bench: which waves a tower is measured against, and who stands beside
 * it in each. Every scenario is fought alone and again beside its partners.
 */
final class BenchScenarios {

    /** What ends the name of a scenario fought beside the partners. */
    static final String BESIDE_MARK = "+";
    private static final String PLAIN = "walker";
    /** The towers a subject's help is measured on: the two cheapest, one that picks a target and one that hits an area. */
    private static final List<BenchLane.Stand> PARTNERS = List.of(
            new BenchLane.Stand(TowerFactory.Type.SNIPER, BenchLane.THIRD, List.of()),
            new BenchLane.Stand(TowerFactory.Type.BURST, BenchLane.SECOND, List.of()));
    /** The scenarios pairs of towers fight. */
    private static final List<String> PAIRED = List.of("stream", "group", "armored", "hidden");
    /** The scenarios a whole team fights: plain enemies and each defence a tower's marks take away. */
    private static final List<String> TEAMED = List.of("stream", "group", "boss", "armored", "plated", "resist", "hidden",
            "fast");
    /** Five Snipers beside the subject: the focused fire a support's payout is measured on. */
    private static final List<BenchLane.Stand> FOCUS = Stream.of(new Point(2, 3), BenchLane.THIRD, new Point(4, 2),
            BenchLane.SECOND, new Point(6, 3)).map(cell -> new BenchLane.Stand(TowerFactory.Type.SNIPER, cell, List.of()))
            .toList();
    private static final double TANK_SPEED = 0.6;
    /** A Sniper beside towers that slow and freeze, as most boards have: what a hit is worth on enemies held in place. */
    private static final List<BenchLane.Stand> CONTROL = List.of(
            new BenchLane.Stand(TowerFactory.Type.OBELISK, new Point(2, 3), List.of()),
            new BenchLane.Stand(TowerFactory.Type.SNIPER, BenchLane.THIRD, List.of()),
            new BenchLane.Stand(TowerFactory.Type.AERIE, BenchLane.SECOND, List.of()));
    private static final int GROUP = 12;
    private static final int GROUP_SPACING = 7;
    private static final List<Scenario> ALL = table();

    private BenchScenarios() {
    }

    /** The scenarios a full run fights: each one alone, then each beside its partners. */
    static List<Scenario> all() {
        return ALL;
    }

    /** Those of {@code scenarios} that pairs of towers fight. */
    static List<Scenario> paired(List<Scenario> scenarios) {
        return scenarios.stream().filter(scenario -> !scenario.beside() && PAIRED.contains(scenario.name())).toList();
    }

    /** Those of {@code scenarios} that whole teams fight. */
    static List<Scenario> teamed(List<Scenario> scenarios) {
        return scenarios.stream().filter(scenario -> !scenario.beside() && TEAMED.contains(scenario.name())).toList();
    }

    private static List<Scenario> table() {
        List<Scenario> alone = List.of(
                Scenario.lone("single", PLAIN).testing("one plain enemy: damage on a single target over one pass"),
                Scenario.stream("stream", PLAIN).testing("plain enemies one at a time: sustained single-target damage"),
                Scenario.stream("group", PLAIN).ranked(Rank.SOLDIER).sending(GROUP, GROUP_SPACING)
                        .testing("a tight column of plain enemies: area damage"),
                Scenario.lone("boss", PLAIN).ranked(Rank.CHAMPION)
                        .testing("one Champion Walker: a single target at the top of the ladder"),
                Scenario.stream("armored", "knight").testing("armor, magic resist and a little plating; no crits"),
                Scenario.stream("plated", "juggernaut").testing("heavy plating: small hits bounce, and it is slow"),
                Scenario.stream("resist", "templar").testing("magic resist"),
                Scenario.stream("hidden", "ghost").testing("enemies that fade out of sight"),
                Scenario.stream("fast", "runner").testing("enemies that run faster the more they are hurt"),
                Scenario.stream("elusive", PLAIN).with("agile25").testing("plain enemies that dodge aimed hits"),
                Scenario.stream("regen", PLAIN).with("regenerating50")
                        .testing("plain enemies that heal themselves, for what turns a heal against them"),
                Scenario.stream("tank", PLAIN).slowedTo(TANK_SPEED).besideTeam(FOCUS)
                        .testing("slow plain enemies under focused fire, for the damage a hex or a mark adds to what "
                                + "others deal"),
                Scenario.stream("controlled", PLAIN).besideTeam(CONTROL)
                        .testing("plain enemies slowed and frozen by the towers beside it, for what walking or stopping "
                                + "changes: a bleed that runs on cells walked, a stop that adds to one already there"));
        List<Scenario> all = new ArrayList<>(alone);
        alone.stream().map(Scenario::withPartners).forEach(all::add);
        return List.copyOf(all);
    }

    /**
     * One wave on the test lane: enemies of one kind and rank, one after another. Their health differs, from half
     * the health searched to half as much again, so that how many hits one takes is not the same for all of them and
     * a small gain in a tower shows as a small gain in what it holds.
     *
     * @param kind    the enemy it is made of
     * @param spacing the ticks between two of them
     * @param count   how many it sends
     * @param beside  whether the partners stand beside the subject
     * @param tests   what it is there to show
     * @param affix   the affix word each of its enemies carries, as a script writes it, if any
     * @param speed   how fast they walk, a share of their kind's speed
     * @param team    who stands beside the subject when {@code beside}, the two partners if empty
     */
    record Scenario(String name, String kind, Rank rank, int spacing, int count, boolean beside, String tests,
                    Optional<String> affix, double speed, List<BenchLane.Stand> team) {

        private static final int STREAM = 8;
        private static final int STREAM_SPACING = 100;
        private static final double LEAST_SHARE = 0.5;
        private static final String MOB = "benchmob";
        private static final Map<String, RankedEnemy> LADDERS = new ConcurrentHashMap<>();

        /** One Veteran. */
        static Scenario lone(String name, String kind) {
            return new Scenario(name, kind, Rank.VETERAN, STREAM_SPACING, 1, false, "", Optional.empty(), 1, List.of());
        }

        /** Veterans far enough apart that an area hit takes one. */
        static Scenario stream(String name, String kind) {
            return new Scenario(name, kind, Rank.VETERAN, STREAM_SPACING, STREAM, false, "", Optional.empty(), 1, List.of());
        }

        Scenario ranked(Rank next) {
            return new Scenario(this.name, this.kind, next, this.spacing, this.count, this.beside, this.tests, this.affix,
                    this.speed, this.team);
        }

        /** {@code enemies} of them, {@code ticks} apart. */
        Scenario sending(int enemies, int ticks) {
            return new Scenario(this.name, this.kind, this.rank, ticks, enemies, this.beside, this.tests, this.affix,
                    this.speed, this.team);
        }

        Scenario testing(String what) {
            return new Scenario(this.name, this.kind, this.rank, this.spacing, this.count, this.beside, what, this.affix,
                    this.speed, this.team);
        }

        /** Each of its enemies carrying {@code added}. */
        Scenario with(String added) {
            return new Scenario(this.name, this.kind, this.rank, this.spacing, this.count, this.beside, this.tests,
                    Optional.of(added), this.speed, this.team);
        }

        /** Walking at {@code share} of their kind's speed, so a tower has longer to work on each. */
        Scenario slowedTo(double share) {
            return new Scenario(this.name, this.kind, this.rank, this.spacing, this.count, this.beside, this.tests,
                    this.affix, share, this.team);
        }

        /** Fought beside {@code stands} instead of the two partners. */
        Scenario besideTeam(List<BenchLane.Stand> stands) {
            return new Scenario(this.name, this.kind, this.rank, this.spacing, this.count, this.beside, this.tests,
                    this.affix, this.speed, stands);
        }

        /** Who stands beside the subject here. */
        List<BenchLane.Stand> partners() {
            return this.team.isEmpty() ? PARTNERS : this.team;
        }

        /** What tells its wave from another's, whatever it is called and whoever meets it. */
        List<Object> wave() {
            return List.of(this.kind, this.rank, this.spacing, this.count, this.affix, this.speed);
        }

        Scenario withPartners() {
            return new Scenario(this.name + BESIDE_MARK, this.kind, this.rank, this.spacing, this.count, true,
                    this.tests + this.besideWords(), this.affix, this.speed, this.team);
        }

        private String besideWords() {
            return this.team.isEmpty() ? ", beside a bare Sniper and a bare Burst"
                    : ", beside a bare " + this.team.stream().map(stand -> stand.type().displayName())
                            .collect(Collectors.joining(", "));
        }

        /** The wave as a script of {@code id}, numbered when its enemies differ. */
        String script(String id) {
            String carried = this.affix.map(added -> added + " ").orElse("");
            String slots = this.count == 1 ? carried + id
                    : IntStream.range(0, this.count).mapToObj(i -> carried + id + i).collect(Collectors.joining(" "));
            return "w" + this.spacing + " " + WaveScript.underRank(this.rank, slots);
        }

        /**
         * The share of the health searched the enemy in slot {@code slot} has: evenly spread around one, and
         * shuffled so the wave neither grows nor shrinks as it goes.
         */
        double share(int slot) {
            if (this.count == 1) {
                return 1;
            }
            int stride = IntStream.iterate(this.count / 2 + 1, step -> step + 1)
                    .filter(step -> gcd(step, this.count) == 1).findFirst().orElse(1);
            return LEAST_SHARE + (double) (slot * stride % this.count) / (this.count - 1);
        }

        private static int gcd(int a, int b) {
            return b == 0 ? a : gcd(b, a % b);
        }

        /** The points of health an enemy of its kind and rank has in the game. */
        double realHealth() {
            EnemyDefinition real = this.ladder().definitionFor(this.rank);
            return real.baseHealth() / (double) real.healthDivisor();
        }

        private RankedEnemy ladder() {
            return LADDERS.computeIfAbsent(this.kind, id -> EnemyCatalog.builtIn().ranked(id));
        }

        /** The lane with this wave, its enemies at their shares of {@code health} points. */
        LevelDefinition lane(double health) {
            RankedEnemy ladder = this.ladder();
            List<RankedEnemy> mobs = new ArrayList<>();
            for (int slot = 0; slot < this.count; slot++) {
                double points = health * this.share(slot);
                mobs.add(ladder.cloneAs(this.count == 1 ? MOB : MOB + slot, definition -> definition.withHealthAndPrice(
                        Math.max(1, (int) Math.round(points * definition.healthDivisor())), 0)
                        .withBaseSpeed((float) (definition.baseSpeed() * this.speed))));
            }
            return BenchLane.sending(mobs, this.script(MOB));
        }
    }
}
