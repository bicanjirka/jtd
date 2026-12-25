package td.tower.spell;

import td.term.Term;

/**
 * What a caster offers the player now: its spell, as the tower that would cast it makes it, how it is aimed, whether it
 * is ready to cast, since which tick its cooldown has been over, and how much of that is left.
 *
 * @param readySince 0 while the cooldown runs, and for a spell on none
 */
public record SpellOffer(Term spell, AimShape shape, boolean ready, int readySince, CooldownLeft left) {

    /** The offer of the level's own {@code spell}, which is on no cooldown. */
    public static SpellOffer ofLevel(Term spell, AimShape shape, boolean ready) {
        return new SpellOffer(spell, shape, ready, 0, CooldownLeft.none());
    }

    /** This offer, not ready to cast. */
    public SpellOffer notReady() {
        return new SpellOffer(this.spell, this.shape, false, this.readySince, this.left);
    }
}
