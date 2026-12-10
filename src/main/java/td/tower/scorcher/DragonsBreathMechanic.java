package td.tower.scorcher;

import td.term.TermText;
import td.tower.TowerTerm;

/** Dragon's Breath: a stream that burns little oil, with a short breath between; its numbers are the node's own. */
final class DragonsBreathMechanic implements ScorcherMechanic {

    @Override
    public ScorcherSpec refineSpec(ScorcherSpec spec) {
        return spec.withDragonsBreath();
    }

    @Override
    public TermText describe() {
        return TermText.of("its stream is ").plus(TowerTerm.DRAGONS_BREATH);
    }
}
