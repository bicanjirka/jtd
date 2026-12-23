package td.tower;

import td.tower.spell.SpellCaster;

import java.util.Optional;

/** A tower's spell, as the player casts it. */
public interface SpellHolder {

    /**
     * The spell the player may cast through it, while it owns one: while it is frozen or dark the spell offers no
     * charge and casts nothing.
     */
    Optional<SpellCaster> spellCaster();

    /** Whether it owns a spell with a charge ready to cast now: asked before its caster, it builds nothing. */
    boolean spellReady();

    /**
     * The last spell the player cast through it, once its charge was paid, while a moment is kept at {@code gameTime}: it
     * outlasts the wave it was cast in and what it sent out.
     */
    Optional<CastMark> lastPlayerCast(int gameTime);
}
