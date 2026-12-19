package td.balance;

import td.balance.EnemyMeter.Baseline;
import td.balance.EnemyMeter.EnemyPower;
import td.enemy.Ability;
import td.enemy.ApplyEffectAction;
import td.enemy.BirthAction;
import td.enemy.BlackoutRule;
import td.enemy.EnemyDefinition;
import td.enemy.FellCalledAction;
import td.enemy.FreezeNearAction;
import td.enemy.LeaveZoneAction;
import td.enemy.MechanicAction;
import td.enemy.Rank;
import td.enemy.RestoringAction;
import td.enemy.ShoveAlliesAction;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The enemy stage's tables: each enemy's figures in columns with the judge's verdict, and the Walker every figure is
 * a multiple of.
 */
final class EnemyPage {

    static final String TITLE = "Enemy power";
    static final String INTRO = """
            Stage 1 of the balance pipeline: every enemy weighed against a rig of probes, with no tower. No
            enemy but the Courier and the Mite may weigh less than the Walker of its rank blind; there is no
            ceiling. Click a
            column to sort.""";
    static final List<String> HEADER = List.of("rank", "kind", "health", "speed", "shot", "bolt", "blast", "burn",
            "seen", "blind", "hardness", "countered", "company", "unheld", "oneType", "bounty", "fair", "verdict",
            "notes");
    private static final List<String> UNIT_HEADER = List.of("rank", "group", "shot", "bolt", "blast", "burn", "mix");

    private final EnemyJudge judge;

    EnemyPage(EnemyJudge judge) {
        this.judge = judge;
    }

    /** The line the console heads {@code rank}'s rows with: the group and what the Walker takes of each probe. */
    static String heading(Rank rank, Baseline baseline) {
        return String.format(Locale.ROOT, "== %s  (group of %d; the Walker takes shot %.0f, bolt %.0f, blast %.0f, burn %.0f"
                        + " damage a second, and %.2f of the mix)", rank, EnemyMeter.groupAt(rank),
                baseline.pure().get(PowerProbe.SHOT), baseline.pure().get(PowerProbe.BOLT),
                baseline.pure().get(PowerProbe.BLAST), baseline.pure().get(PowerProbe.BURN), baseline.mix());
    }

    /** The Walker's row of the unit table at {@code rank}. */
    static List<String> unitRow(Rank rank, Baseline baseline) {
        return List.of(rank.name().toLowerCase(Locale.ROOT), String.valueOf(EnemyMeter.groupAt(rank)),
                ReportPage.number(baseline.pure().get(PowerProbe.SHOT)),
                ReportPage.number(baseline.pure().get(PowerProbe.BOLT)),
                ReportPage.number(baseline.pure().get(PowerProbe.BLAST)),
                ReportPage.number(baseline.pure().get(PowerProbe.BURN)), ReportPage.number(baseline.mix()));
    }

    /** {@code power}'s row, in {@link #HEADER}'s order. */
    List<String> cells(EnemyPower power) {
        EnemyDefinition definition = power.subject().definition();
        return List.of(
                power.subject().rank().name().toLowerCase(Locale.ROOT),
                power.subject().kind(),
                String.valueOf(definition.baseHealth()),
                ReportPage.number(definition.baseSpeed()),
                ReportPage.number(power.axes().get(PowerProbe.SHOT)),
                ReportPage.number(power.axes().get(PowerProbe.BOLT)),
                ReportPage.number(power.axes().get(PowerProbe.BLAST)),
                ReportPage.number(power.axes().get(PowerProbe.BURN)),
                ReportPage.number(power.seen()),
                ReportPage.number(power.blind()),
                ReportPage.number(power.hardness()),
                ReportPage.number(power.countered()),
                ReportPage.number(power.company()),
                ReportPage.number(power.unheld()),
                ReportPage.number(power.oneType()),
                String.valueOf(definition.price()),
                ReportPage.number(EnemyJudge.fairBounty(power.walkerBounty(), power.blind(), power.spawnPay())),
                this.judge.verdict(power.subject(), power.blind()),
                notes(power));
    }

    private static String notes(EnemyPower power) {
        List<String> notes = new ArrayList<>();
        EnemyDefinition definition = power.subject().definition();
        if (power.subject().supports()) {
            notes.add("supports: weighed among Walkers too");
        }
        if (definition.disruption().isPresent()) {
            notes.add("weakens towers");
        }
        Set<String> does = new LinkedHashSet<>(notes);
        if (definition.fight().mechanics().stream().anyMatch(BlackoutRule.class::isInstance)) {
            does.add("puts out Beacons");
        }
        for (Ability ability : definition.abilities()) {
            switch (ability.action()) {
                case LeaveZoneAction ignored -> does.add("leaves ground");
                case BirthAction _ -> does.add("spawns");
                case FreezeNearAction ignored -> does.add("freezes towers");
                case MechanicAction set -> {
                    switch (set.mechanic().family()) {
                        case FROST, HEX -> does.add("freezes towers");
                        case HEAL, WARD, BOON, SUMMON, SHOVE, REWIND -> {
                        }
                    }
                }
                case ApplyEffectAction ignored -> {
                }
                case ShoveAlliesAction ignored -> {
                }
                case RestoringAction ignored -> {
                }
                case FellCalledAction ignored -> {
                }
            }
        }
        return String.join(", ", does);
    }

    /** The table of every enemy at every rank, over {@code rows}. */
    static ReportPage.Table matrix(List<List<String>> rows) {
        return ReportPage.Table.of("Every enemy at every rank", HEADER, rows).noted("""
                Each number is a multiple of the Walker of the same rank (the Champion Walker for a Boss). shot, bolt, blast, burn: what it takes of one
                answer alone (a heavy physical hit, a heavy magic hit, small area hits, damage over time). seen: the shot
                while it is kept revealed. blind: what it takes of a balanced mix, its power when the player has not
                prepared. countered: its best answer. hardness: blind per health and walking time. company: what it adds
                among Walkers. unheld: how much less a chill holds it. oneType: how much more a one-type defence takes.
                fair: the bounty its power asks for.""")
                .heating("shot", "bolt", "blast", "burn", "seen", "blind", "hardness", "countered", "company", "unheld",
                        "oneType");
    }

    /** The table of the Walker at each rank, over {@code rows}. */
    static ReportPage.Table unit(List<List<String>> rows) {
        return ReportPage.Table.of("The Walker, the unit", UNIT_HEADER, rows).noted("""
                What a group of Walkers of each rank takes of each probe alone, in damage a second, and the share of the
                balanced mix that just holds it. An enemy's axis times this is its absolute figure.""");
    }
}
