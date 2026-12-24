package td.spell;

import td.tower.TowerFactory;
import td.tower.TowerIdentity;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** Where a spell on the bar comes from: the level itself, or one type of tower, whichever of its towers casts. */
public sealed interface SpellSource {

    /** The key that casts it: {@code 1} and {@code 2} for the level's, {@code 3} and on for the towers, in the toolbar's order. */
    char key();

    /** The word a save names it by. */
    String word();

    /** Whether {@code tower} casts this source's spell, if it owns one. */
    boolean castBy(TowerIdentity tower);

    /** Whether a level that gives {@code level} has this source: a tower's always, a level's spell only if it gives it. */
    boolean offeredBy(LevelSpellSet level);

    /** The source a save named {@code word}, if it names one. */
    static Optional<SpellSource> ofWord(String word) {
        return Arrays.stream(LevelSpell.values()).map(OfLevel::new).<SpellSource>map(source -> source)
                .filter(source -> source.word().equals(word)).findFirst()
                .or(() -> Arrays.stream(TowerFactory.Type.values()).filter(type -> type.name().equals(word)).findFirst()
                        .map(OfTower::of));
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
        public boolean castBy(TowerIdentity tower) {
            return false;
        }

        @Override
        public boolean offeredBy(LevelSpellSet level) {
            return level.offers(this.spell);
        }
    }

    /** Every tower of {@code type}. */
    record OfTower(TowerFactory.Type type) implements SpellSource {

        /** The key of the first tower type, after the level's two. */
        private static final char FIRST_KEY = '3';
        private static final Map<TowerFactory.Type, OfTower> EVERY = Arrays.stream(TowerFactory.Type.values())
                .collect(Collectors.toMap(type -> type, OfTower::new, (first, _) -> first,
                        () -> new EnumMap<>(TowerFactory.Type.class)));

        /** The source of every tower of {@code type}, one kept for each type: asked for on every tick. */
        public static OfTower of(TowerFactory.Type type) {
            return EVERY.get(type);
        }

        @Override
        public char key() {
            return (char) (FIRST_KEY + this.type.ordinal());
        }

        @Override
        public String word() {
            return this.type.name();
        }

        @Override
        public boolean castBy(TowerIdentity tower) {
            return tower.getType() == this.type;
        }

        @Override
        public boolean offeredBy(LevelSpellSet level) {
            return true;
        }
    }
}
