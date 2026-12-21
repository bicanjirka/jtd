package td.tower.spell;

import td.term.Term;

/**
 * What a tower offers the player now: its spell, as the tower that would cast it makes it, how it is aimed, whether a
 * charge is ready to cast, and since which tick it has been.
 *
 * @param readySince the tick its charge became ready; a bar that starts a wave ready counts from the wave's start
 */
public record SpellOffer(Term spell, AimShape shape, boolean ready, int readySince) {

    /** This offer with no charge ready to cast. */
    public SpellOffer notReady() {
        return new SpellOffer(this.spell, this.shape, false, this.readySince);
    }
}
