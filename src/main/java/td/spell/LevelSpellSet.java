package td.spell;

import java.util.Optional;
import java.util.stream.Stream;

/**
 * The spells a level gives the player: a basic one from the start, and an advanced one once enough rounds are won.
 *
 * @param advancedAfterWave how many rounds must be won before the advanced spell may be cast
 */
public record LevelSpellSet(Optional<LevelSpell> basic, Optional<LevelSpell> advanced, int advancedAfterWave) {

    private static final LevelSpellSet NONE = new LevelSpellSet(Optional.empty(), Optional.empty(), 0);

    /** A level that gives no spell. */
    public static LevelSpellSet none() {
        return NONE;
    }

    /** A level whose basic spell is {@code spell}. */
    public static LevelSpellSet basic(LevelSpell spell) {
        return new LevelSpellSet(Optional.of(spell), Optional.empty(), 0);
    }

    /** Whether it gives any spell at all. */
    public boolean offersAny() {
        return this.basic.isPresent() || this.advanced.isPresent();
    }

    /** Whether {@code spell} is one of its two. */
    public boolean offers(LevelSpell spell) {
        return Stream.of(this.basic, this.advanced).flatMap(Optional::stream).anyMatch(spell::equals);
    }

    /** This set with {@code spell} as its advanced spell, cast once {@code afterWave} rounds are won. */
    public LevelSpellSet withAdvanced(LevelSpell spell, int afterWave) {
        return new LevelSpellSet(this.basic, Optional.of(spell), afterWave);
    }
}
