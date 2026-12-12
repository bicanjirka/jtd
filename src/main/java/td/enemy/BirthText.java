package td.enemy;

import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;

import java.util.List;

/** What an ability that brings other enemies onto the board says. */
final class BirthText {

    private BirthText() {
    }

    /** {@code name} is what the player calls the enemies it brings; {@code squadsCome} says where a squad of them comes in. */
    static TermText of(BirthAction birth, String name, String squadsCome) {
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
            case MarchAction march -> TermText.of("calls one " + name + " to where its lane begins, " + march.ofEach()
                    + " each of " + ranks(march) + ", and no more than " + march.most() + " alive at once; they pay nothing");
            case HauntAction haunt -> TermText.of("leaves the board, and a " + haunt.rank().title() + " " + name
                    + " rises on every cell of the stretches it left in mist, " + haunt.most() + " at most, and one where it"
                    + " stands, each with " + TermNumbers.percent(haunt.healthShare()) + " of its full health; they pay nothing,"
                    + " and it is back only once all of them are gone, healed "
                    + TermNumbers.percent(haunt.healPerLeak()) + " for each that got through");
            case SquadAction squad -> TermText.of("calls " + squad.members() + " " + name + " of " + squad.rank().title()
                    + " " + squadsCome + squad.healthShare().map(share -> ", each with " + TermNumbers.percent(share)
                    + " of its full health").orElse("") + "; they pay nothing");
            case SendInPlaceAction sending -> TermText.of("leaves the board and sends " + sending.sent().shape().members()
                    + " " + name + " in its place, each with " + TermNumbers.percent(sending.sent().shape().healthMultiplier())
                    + " of its full health; it comes back where the last of them falls, with a ").plus(EffectKind.SHIELD)
                    .plus(" until broken against the damage type that hurt them more: "
                            + TermNumbers.percent(sending.shieldShare()) + " of its full health, none if both did as much");
        };
    }

    /** The ranks of a march, the last of which never ends. */
    private static String ranks(MarchAction march) {
        List<String> titles = march.ranks().stream().map(Rank::title).toList();
        return String.join(", ", titles.subList(0, titles.size() - 1)) + " and from then on " + titles.getLast();
    }
}
