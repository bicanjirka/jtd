package td.ui.hud;

import td.damage.DamageUnits;
import td.enemy.EnemyCatalog;
import td.enemy.Rank;
import td.path.Vec2;
import td.result.BestTower;
import td.result.BossRow;
import td.result.DamageShares;
import td.result.Headline;
import td.result.HitRecords;
import td.result.LevelResult;
import td.result.TypeTotals;
import td.term.TermNumbers;
import td.tower.TowerFactory;
import td.tower.upgrade.UpgradeTier;
import td.ui.render.Palette;
import td.ui.tower.TowerBodyLooks;
import td.util.TickRate;
import td.world.LoadedLevel;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Stream;

/** What the results sheet says of a level that is over, in words and numbers; {@link ResultsCard} lays it out. */
record ResultsSheetText(Heading heading, Towers towers, List<BossLine> bosses, List<DamageLine> damage,
                        List<RecordLine> records) {

    private static final String NOTHING = "–";
    private static final int SECONDS_PER_MINUTE = 60;

    /** @param playAgain what its first button says; empty when no wave can be put back */
    record Heading(String title, String level, Optional<String> playAgain, List<Figure> figures) {
    }

    record Figure(String value, String label) {
    }

    /** @param most the tower that dealt the most; empty when none standing dealt any */
    record Towers(List<TowerLine> lines, Optional<MostDamage> most) {
    }

    record TowerLine(Palette tone, String name, String count, Dealt dealt) {
    }

    /**
     * What the towers of one type did together.
     *
     * @param share of all the towers' damage, 0 to 1
     */
    record Dealt(String damage, String kills, double share) {

        private static final Dealt NONE = new Dealt(NOTHING, NOTHING, 0);

        String shareText() {
            return this.share > 0 ? percent(this.share) : "";
        }
    }

    record MostDamage(Palette tone, String name, String deeds, Place place) {
    }

    /** Where a tower stands among the lanes as they run now, every point in cells. */
    record Place(int widthCells, int heightCells, List<List<Vec2>> lanes, Vec2 tower) {
    }

    /** @param score what its kill scored; empty for a Boss that was not killed, whose {@code outcome} says so in words */
    record BossLine(String name, String outcome, Optional<String> score, boolean gotThrough) {
    }

    /** The Bosses there is room for, and how many more there were. */
    record FoldedBosses(List<BossLine> shown, int more) {
    }

    /**
     * @param tone  its kind's; empty for true damage, which has none
     * @param share of all the damage, 0 to 1 and never 0
     */
    record DamageLine(Optional<Palette> tone, String name, double share) {

        String text() {
            return this.name + " " + percent(this.share);
        }
    }

    record RecordLine(String name, String value, String by) {
    }

    /** {@code result} of the level called {@code name}, which runs as {@code level}, {@code lastWaveSent} its retry. */
    static ResultsSheetText of(LevelResult result, String name, LoadedLevel level, OptionalInt lastWaveSent) {
        return new ResultsSheetText(heading(result, name, lastWaveSent),
                new Towers(towerLines(result.towers()), result.mvp().map(best -> mostDamage(best, level))),
                result.bosses().stream().map(boss -> bossLine(boss, level.catalog())).toList(),
                damageLines(result.damage()), recordLines(result.records()));
    }

    /** The Bosses in {@code lines} lines, the last of which says how many more there were when they are too many. */
    FoldedBosses bossesIn(int lines) {
        if (this.bosses.size() <= lines) {
            return new FoldedBosses(this.bosses, 0);
        }
        return new FoldedBosses(this.bosses.subList(0, lines - 1), this.bosses.size() - (lines - 1));
    }

    private static Heading heading(LevelResult result, String name, OptionalInt lastWaveSent) {
        Headline headline = result.headline();
        String again = result.won() ? "Replay wave " : "Retry wave ";
        return new Heading(result.won() ? "Congratulations!" : "Game Over!", name,
                lastWaveSent.stream().mapToObj(wave -> again + wave).findFirst(),
                List.of(new Figure(Integer.toString(headline.left().score()), "Score"),
                        new Figure(headline.left().lives() + " / " + headline.startingLives(), "Lives"),
                        new Figure(Integer.toString(headline.left().credits()), "Credits"),
                        new Figure(headline.wavesHeld() + " / " + headline.waves(), "Waves held"),
                        new Figure(Integer.toString(headline.cleanRounds()), "Rounds with no leak")));
    }

    private static List<TowerLine> towerLines(List<TypeTotals> towers) {
        long whole = towers.stream().mapToLong(TypeTotals::damage).sum();
        return towers.stream().map(type -> towerLine(type, whole)).toList();
    }

    private static TowerLine towerLine(TypeTotals type, long whole) {
        return new TowerLine(TowerBodyLooks.bodyPaletteFor(type.type()), type.type().displayName(),
                "×" + type.built() + (type.sold() > 0 ? " (" + type.sold() + " sold)" : ""),
                type.damage() == 0 ? Dealt.NONE : new Dealt(points(type.damage()), TermNumbers.number(type.kills()),
                        (double) type.damage() / whole));
    }

    private static MostDamage mostDamage(BestTower best, LoadedLevel level) {
        return new MostDamage(TowerBodyLooks.bodyPaletteFor(best.type()), best.type().displayName(),
                UpgradeTier.nameOf(best.tier()) + " · " + points(best.damage()) + " dmg · "
                        + TermNumbers.number(best.kills()) + (best.kills() == 1 ? " kill" : " kills"),
                place(best, level));
    }

    private static Place place(BestTower best, LoadedLevel level) {
        double scale = level.board().scale();
        return new Place(level.board().widthCells(), level.board().heightCells(),
                level.paths().stream().map(lane -> lane.path().points().stream()
                        .map(at -> new Vec2(at.x() / scale, at.y() / scale)).toList()).toList(),
                new Vec2(best.cellX() + 0.5, best.cellY() + 0.5));
    }

    /** A Boss the level's catalogue does not know, such as one of a save of another version, goes by its id. */
    private static BossLine bossLine(BossRow boss, EnemyCatalog catalog) {
        String name = catalog.contains(boss.enemy()) ? catalog.get(boss.enemy(), Rank.BOSS).displayName() : boss.enemy();
        return switch (boss.end()) {
            case KILLED -> new BossLine(name, clock(boss.ticks()), Optional.of("+" + boss.score()), false);
            case GOT_THROUGH -> new BossLine(name, "got through", Optional.empty(), true);
            case STANDING -> new BossLine(name, "still standing", Optional.empty(), false);
        };
    }

    private static List<DamageLine> damageLines(DamageShares damage) {
        double whole = (double) damage.physical() + damage.magic() + damage.pure();
        if (whole == 0) {
            return List.of();
        }
        return Stream.of(new DamageLine(Optional.of(Palette.DAMAGE_PHYSICAL), "Physical", damage.physical() / whole),
                        new DamageLine(Optional.of(Palette.DAMAGE_MAGIC), "Magic", damage.magic() / whole),
                        new DamageLine(Optional.empty(), "True", damage.pure() / whole))
                .filter(line -> line.share() > 0).toList();
    }

    private static List<RecordLine> recordLines(HitRecords records) {
        return List.of(
                records.hit().map(hit -> record("Biggest hit", points(hit.damage()), hit.by()))
                        .orElse(new RecordLine("Biggest hit", NOTHING, "")),
                records.blast().map(blast -> record("Biggest blast", points(blast.damage()) + " across " + blast.caught(),
                        blast.by())).orElse(new RecordLine("Biggest blast", NOTHING, "")));
    }

    private static RecordLine record(String name, String value, TowerFactory.Type by) {
        return new RecordLine(name, value, by.displayName());
    }

    /** {@code units} of damage as the Info pane writes a tower's. */
    private static String points(long units) {
        return TermNumbers.number(DamageUnits.inPoints(units));
    }

    /** Whole percents; what is there but rounds to none reads as under one. */
    private static String percent(double share) {
        long rounded = Math.round(share * 100);
        return rounded == 0 ? "<1%" : rounded + "%";
    }

    private static String clock(int ticks) {
        int seconds = Math.round(ticks / TickRate.TICKS_PER_SECOND);
        return String.format(Locale.ROOT, "%d:%02d", seconds / SECONDS_PER_MINUTE, seconds % SECONDS_PER_MINUTE);
    }
}
