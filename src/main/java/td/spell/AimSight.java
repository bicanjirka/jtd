package td.spell;

import td.path.Vec2;
import td.term.Term;
import td.tower.Tower;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
import td.tower.spell.SpellOffer;

import java.util.List;
import java.util.Optional;

/**
 * What a frame draws of an aim: the spell in hand and the tower that would cast it, where the player points, and what a
 * cast there would do. It is {@code blocked} when the player points at what the spell may not be cast on; pointing near
 * nobody is not that. With no spell there is no aim to show: nothing ready, or nowhere on the board.
 */
public record AimSight(Optional<Term> spell, Optional<Tower> caster, Optional<Vec2> pointer, AimPreview preview,
                       boolean blocked) {

    private static final AimSight NONE = new AimSight(Optional.empty(), Optional.empty(), Optional.empty(),
            AimPreview.invalid(List.of()), false);

    /** No cast to show: nothing ready, or no aim. */
    public static AimSight none() {
        return NONE;
    }

    /** The spell of {@code offer} in hand, a level's own unless {@link #withCaster}, showing {@code preview}. */
    public static AimSight of(SpellOffer offer, AimPreview preview) {
        boolean blocked = !preview.valid() && (preview.refusal().isPresent() || !offer.shape().takesOneUnit());
        return new AimSight(Optional.of(offer.spell()), Optional.empty(), Optional.empty(), preview, blocked);
    }

    public AimSight withCaster(Optional<Tower> tower) {
        return new AimSight(this.spell, tower, this.pointer, this.preview, this.blocked);
    }

    public AimSight withPointer(Optional<Vec2> at) {
        return new AimSight(this.spell, this.caster, at, this.preview, this.blocked);
    }

    public boolean valid() {
        return this.preview.valid();
    }

    public List<AimMark> marks() {
        return this.preview.marks();
    }
}
