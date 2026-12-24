package td.spell;

import td.path.Vec2;
import td.term.Term;
import td.tower.Tower;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;

import java.util.List;
import java.util.Optional;

/**
 * What a frame draws of an aim: the spell in hand and the tower that would cast it, where the player points, and what a
 * cast there would do. With no spell there is no aim to show: nothing ready, or nowhere on the board.
 */
public record AimSight(Optional<Term> spell, Optional<Tower> caster, Optional<Vec2> pointer, AimPreview preview) {

    private static final AimSight NONE = new AimSight(Optional.empty(), Optional.empty(), Optional.empty(),
            AimPreview.invalid(List.of()));

    /** No cast to show: nothing ready, or no aim. */
    public static AimSight none() {
        return NONE;
    }

    /** {@code spell} in hand, a level's own unless {@link #withCaster}, showing {@code preview}. */
    public static AimSight of(Term spell, AimPreview preview) {
        return new AimSight(Optional.of(spell), Optional.empty(), Optional.empty(), preview);
    }

    public AimSight withCaster(Optional<Tower> tower) {
        return new AimSight(this.spell, tower, this.pointer, this.preview);
    }

    public AimSight withPointer(Optional<Vec2> at) {
        return new AimSight(this.spell, this.caster, at, this.preview);
    }

    public boolean valid() {
        return this.preview.valid();
    }

    public List<AimMark> marks() {
        return this.preview.marks();
    }
}
