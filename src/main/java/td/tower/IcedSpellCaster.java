package td.tower;

import td.tower.spell.AimPreview;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;

import java.util.Optional;

/** The spell of a tower that is frozen or dark: it shows its aim, but offers no charge and casts nothing. */
record IcedSpellCaster(SpellCaster held) implements SpellCaster {

    @Override
    public SpellOffer offer() {
        return this.held.offer().notReady();
    }

    @Override
    public boolean ready() {
        return false;
    }

    @Override
    public AimPreview preview(SpellAim aim) {
        return AimPreview.invalid(this.held.preview(aim).marks());
    }

    @Override
    public boolean cast(SpellAim aim) {
        return false;
    }

    @Override
    public Optional<SpellAim> ownAim() {
        return Optional.empty();
    }
}
