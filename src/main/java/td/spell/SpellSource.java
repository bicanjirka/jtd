package td.spell;

import td.tower.Tower;
import td.tower.TowerFactory;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** Where a spell on the bar comes from: the level itself, or one type of tower, whichever of its towers casts. */
public sealed interface SpellSource {

    /** The key that casts it: {@code 1} and {@code 2} for the level's, {@code 3} and on for the towers, in the toolbar's order. */
    char key();

    /** The word a save names it by. */
    String word();

    /** Whether {@code tower} casts this source's spell, if it owns one. */
    boolean castBy(Tower tower);

    /** The source a save named {@code word}, if it names one. */
    static Optional<SpellSource> ofWord(String word) {
        return Arrays.stream(LevelSpell.values()).map(OfLevel::new).<SpellSource>map(source -> source)
                .filter(source -> source.word().equals(word)).findFirst()
                .or(() -> Arrays.stream(TowerFactory.Type.values()).filter(type -> type.name().equals(word)).findFirst()
                        .map(OfTower::new));
    }

    /** A spell the level gives. */
    record OfLevel(LevelSpell spell) implements SpellSource {

        @Override
        public char key() {
            return this.spell.advanced() ? '2' : '1';
        }

        /** The word a save names it by: the level's spell apart from every term, which a save never names. */
        @Override
        public String word() {
            return "level." + this.spell.name().toLowerCase(Locale.ROOT);
        }

        @Override
        public boolean castBy(Tower tower) {
            return false;
        }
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
