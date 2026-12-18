package td.enemy;

import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** What an ability that brings other enemies onto the board says. */
final class BirthText {

    private static final String LANE_START = " to where its lane begins";

    private BirthText() {
    }

    /** {@code name} is what the player calls the enemies it brings. */
    static TermText of(BirthAction birth, String name) {
        return switch (birth) {
            case SplitAction split -> TermText.of("breaks in two: " + name + " twice over, each with "
                    + TermNumbers.percent(split.healthShare()) + " of its health; only the last body of the fight to be killed"
                    + " pays and scores");
            case SpawnEnemiesAction spawn -> spawn.consumesSelf() ? TermText.of("turns into " + name)
                    : TermText.of("calls " + spawn.shape().members() + " " + name
                            + spawn.rank().map(rank -> " of " + rank.title()).orElse("")
                            + (spawn.aheadCells() == 0f ? "" : ", " + TermNumbers.cells(Math.abs(spawn.aheadCells()))
                            + (spawn.aheadCells() > 0f ? " ahead" : " behind"))
                            + (spawn.shape().bountyMultiplier() == 0f ? "; they pay nothing" : ""));
            case MarchAction march -> TermText.of((march.perCall() > 1 ? "calls as many " + name + " as bring those alive to "
                    + march.most() + ", all at once," : "calls one " + name) + LANE_START + ", " + ranks(march) + ", and no more than " + march.most() + " alive at once; they pay nothing");
            case HauntAction haunt -> TermText.of("leaves the board, and a " + haunt.rank().title() + " " + name
                    + " rises on every cell of the stretches it left in mist, " + haunt.most() + " at most, and one where it"
                    + " stands, each with " + TermNumbers.percent(haunt.healthShare()) + " of its full health; they pay nothing,"
                    + " and it is back only once all of them are gone, healed "
                    + TermNumbers.percent(haunt.healPerLeak()) + " for each that got through");
            case SquadAction squad -> TermText.of("calls " + squad.members() + " " + name + " of " + squad.rank().title()
                    + LANE_START + healthOf(squad) + "; they pay nothing");
            case SendInPlaceAction sending -> TermText.of("leaves the board and sends " + sending.sent().shape().members()
                    + " " + name + " in its place" + (sending.behindCells() == 0f ? ""
                    : ", from " + TermNumbers.cells(sending.behindCells()) + " behind where it stands") + ", each with " + TermNumbers.percent(sending.sent().shape().healthMultiplier())
                    + (sending.sent().shape().sizing() == AbilitySpawnShape.Sizing.CASTERS_LEFT ? " of what it has left"
                    : " of its full health") + hardened(sending.hardening()) + "; it comes back where the last of them falls, with a ").plus(EffectKind.SHIELD)
                    .plus(" until broken against the damage type that hurt them more: "
                            + TermNumbers.percent(sending.shieldShare()) + " of its full health, none if both did as much");
        };
    }

    /** How many {@code name} a squad brings, at which rank and how healthy. */
    static String squad(SquadAction squad, String name) {
        return squad.members() + " " + name + " of " + squad.rank().title() + healthOf(squad);
    }

    private static String healthOf(SquadAction squad) {
        return squad.healthShare().map(share -> ", each with " + TermNumbers.percent(share) + " of its full health").orElse("");
    }

    /** What each earlier sending adds to those sent, if anything. */
    private static String hardened(SentHardening hardening) {
        if (hardening.equals(SentHardening.none())) {
            return "";
        }
        List<String> more = Stream.of(more(hardening.plating(), "plating"), more(hardening.tenacity(), "tenacity"),
                more(hardening.spirit(), "spirit")).flatMap(Optional::stream).toList();
        return ", and " + String.join(", ", more) + " for each time it sent them before, up to " + hardening.mostTimes()
                + " times";
    }

    private static Optional<String> more(float points, String stat) {
        return points == 0f ? Optional.empty() : Optional.of(TermNumbers.number(points) + " more " + stat);
    }

    /** The ranks of a march, the last of which never ends. */
    private static String ranks(MarchAction march) {
        List<String> titles = march.ranks().stream().map(Rank::title).toList();
        if (titles.size() == 1) {
            return "each of " + titles.getFirst();
        }
        return march.ofEach() + " each of " + String.join(", ", titles.subList(0, titles.size() - 1)) + " and from then on "
                + titles.getLast();
    }
}
