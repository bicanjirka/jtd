package td.tower.scorcher;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermText;
import td.tower.TowerTerm;

import java.util.Set;

/**
 * Oil: the stream runs on its tank and pours its Flame into Burn. It names what every Scorcher does from the start;
 * the stream itself is the tower's attack, so the tower holds no check for it.
 */
public final class OilMechanic implements ScorcherMechanic {

    @Override
    public Set<Term> applies() {
        return Set.of(EffectKind.BURN);
    }

    @Override
    public TermText describe() {
        return TermText.of("its stream runs on ").plus(TowerTerm.OIL).plus(" and pours ").plus(TowerTerm.FLAME)
                .plus(" into ").plus(EffectKind.BURN);
    }
}
