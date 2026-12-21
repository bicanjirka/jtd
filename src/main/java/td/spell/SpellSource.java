package td.spell;

import td.tower.Tower;
import td.tower.TowerFactory;

import java.util.Arrays;
import java.util.Optional;

/** Where a spell on the bar comes from: one type of tower, whichever of its towers casts. */
public sealed interface SpellSource {

    /** The key that casts it: {@code 3} and on for the towers, in the toolbar's order. */
    char key();

    /** The word a save names it by. */
    String word();

    /** Whether {@code tower} casts this source's spell, if it owns one. */
    boolean castBy(Tower tower);

    /** The source a save named {@code word}, if it names one. */
    static Optional<SpellSource> ofWord(String word) {
        return Arrays.stream(TowerFactory.Type.values()).filter(type -> type.name().equals(word)).findFirst()
                .map(OfTower::new);
    }

    /** Every tower of {@code type}. */
    record OfTower(TowerFactory.Type type) implements SpellSource {

        /** The key of the first tower type, after the level's two. */
        private static final char FIRST_KEY = '3';

        @Override
        public char key() {
            return (char) (FIRST_KEY + this.type.ordinal());
        }

        @Override
        public String word() {
            return this.type.name();
        }

        @Override
        public boolean castBy(Tower tower) {
            return tower.getType() == this.type;
        }
    }
}
