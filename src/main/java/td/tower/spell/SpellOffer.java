package td.tower.spell;

import td.term.Term;

/**
 * What a tower offers the player now: its spell, as the tower that would cast it makes it, how it is aimed, whether a
 * charge is ready to cast, and since which tick it has been.
 *
 * @param readySince the tick its charge last filled by what the tower earned; 0 while nothing earned has filled it, as for a
 *                   kept bar that starts a wave ready
 */
public record SpellOffer(Term spell, AimShape shape, boolean ready, int readySince) {

    /** This offer with no charge ready to cast. */
    public SpellOffer notReady() {
        return new SpellOffer(this.spell, this.shape, false, this.readySince);
    }
}
