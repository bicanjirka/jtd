package td.effect;

import td.damage.AttackOrigin;

/**
 * One source's part of an effect that keeps a share per source (a heal, a shield): who it comes from, and what a
 * recast from the same source makes of it. {@link SourceShares} combines them.
 *
 * @param <S> the share's own type, so a copy keeps it
 */
interface SourceShare<S extends SourceShare<S>> {

    AttackOrigin source();

    S withSource(AttackOrigin source);

    /** This share as a recast from its own source leaves it. */
    S refreshedBy(S incoming);
}
