package td.enemy;

import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;

/** What an ability that brings other enemies onto the board says. */
final class BirthText {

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
                            + (spawn.aheadCells() > 0f ? ", " + TermNumbers.cells(spawn.aheadCells()) + " ahead" : ""));
            case SendInPlaceAction sending -> TermText.of("leaves the board and sends " + sending.sent().shape().members()
                    + " " + name + " in its place, each with " + TermNumbers.percent(sending.sent().shape().healthMultiplier())
                    + " of its full health; it comes back where the last of them falls, with a ").plus(EffectKind.SHIELD)
                    .plus(" until broken against the damage type that hurt them more: "
                            + TermNumbers.percent(sending.shieldShare()) + " of its full health if one type did all of it,"
                            + " none if both did as much");
        };
    }
}
