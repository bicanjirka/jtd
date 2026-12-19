package td.tower.obelisk;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;

import java.util.Set;

/**
 * Drag: the field slows every enemy inside, the more the more Toll it carries. It names what every Obelisk does from
 * the start; the slow itself is the field's, so the tower holds no check for it.
 */
public final class DragMechanic implements ObeliskMechanic {

    @Override
    public Set<Term> applies() {
        return Set.of(EffectKind.DRAGGED);
    }

    @Override
    public TermText describe() {
        return TermText.of("enemies inside gain ").plus(EffectKind.DRAGGED).plus(", deeper with every stack of ")
                .plus(EffectKind.TOLL).plus(", never past " + TermNumbers.percent(ObeliskSpec.DRAG_CAP)
                        + " from any field: past it, ").plus(EffectKind.TOLL).plus(" still makes the enemy take more damage");
    }
}
