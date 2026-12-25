package td.tower.spell;

import java.util.Optional;

/**
 * A tower's spell as the player casts it: what it offers, what an aim would do, and the cast itself. Only the game loop
 * calls it. A cast checks again what the preview showed, since the board moved since.
 */
public interface SpellCaster {

    /** What it offers now: its spell, its shape, whether it is ready, and what is left of its cooldown. */
    SpellOffer offer();

    /**
     * Whether it is ready to cast now, as {@link #offer} says: asked every tick, it builds nothing, so a caster that isn't
     * ready costs nothing.
     */
    boolean ready();

    /** What a cast at {@code aim} would do, without casting. */
    AimPreview preview(SpellAim aim);

    /**
     * Casts at {@code aim} if the aim is valid and the spell is ready; whether it did. The cooldown starts again only for a cast
     * that took: at once, or for a spell that takes aim first, as its shot fires.
     */
    boolean cast(SpellAim aim);

    /** Where the tower's own targeting would cast now, if anywhere: the balance tools' caster alone uses it. */
    Optional<SpellAim> ownAim();
}
