package td.fixtures;

import td.enemy.EnemyMob;
import td.term.Term;
import td.term.TermText;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
import td.tower.spell.AimShape;
import td.tower.spell.CooldownLeft;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A player's spell for testing the book apart from any tower: it is ready or not, takes the aims it is cast at,
 * and lands only where an aim is valid, which for a spell that takes one unit means on an enemy it does not refuse.
 */
public final class FakeSpellCaster implements SpellCaster {

    private static final Term SPELL = new FakeTerm("spell.fake", "Fake", TermText.of("does nothing"));

    private final AimShape shape;
    private final List<SpellAim> cast = new ArrayList<>();
    private Optional<SpellAim> ownAim = Optional.empty();
    private Optional<EnemyMob> refused = Optional.empty();
    private Term spell = SPELL;
    private boolean ready;
    private int readySince;
    private CooldownLeft left = CooldownLeft.none();

    private FakeSpellCaster(AimShape shape) {
        this.shape = shape;
    }

    /** A spell aimed as {@code shape}, ready since {@code readySince}. */
    public static FakeSpellCaster readySince(AimShape shape, int readySince) {
        FakeSpellCaster caster = new FakeSpellCaster(shape);
        caster.ready = true;
        caster.readySince = readySince;
        return caster;
    }

    /** A spell aimed as {@code shape}, {@code remainingTicks} of its cooldown of {@code totalTicks} left. */
    public static FakeSpellCaster cooling(AimShape shape, int totalTicks, int remainingTicks) {
        FakeSpellCaster caster = new FakeSpellCaster(shape);
        caster.left = new CooldownLeft(totalTicks, remainingTicks);
        return caster;
    }

    /** It casts at {@code aim} when it chooses for itself. */
    public FakeSpellCaster aimingItselfAt(SpellAim aim) {
        this.ownAim = Optional.of(aim);
        return this;
    }

    /** It cannot take {@code enemy}, as a spell cannot take one it may not touch. */
    public FakeSpellCaster refusing(EnemyMob enemy) {
        this.refused = Optional.of(enemy);
        return this;
    }

    /** It offers {@code offered} as its spell. */
    public FakeSpellCaster offering(Term offered) {
        this.spell = offered;
        return this;
    }

    /** Every aim it was cast at, in order. */
    public List<SpellAim> casts() {
        return List.copyOf(this.cast);
    }

    @Override
    public SpellOffer offer() {
        return new SpellOffer(this.spell, this.shape, this.ready, this.readySince, this.left);
    }

    @Override
    public boolean ready() {
        return this.ready;
    }

    @Override
    public AimPreview preview(SpellAim aim) {
        boolean takes = aim.enemy().filter(enemy -> !this.refused.equals(Optional.of(enemy))).isPresent();
        return AimPreview.of(this.ready && (!this.shape.takesOneUnit() || takes),
                aim.enemy().<AimMark>map(AimMark.Unit::new).stream().toList());
    }

    @Override
    public boolean cast(SpellAim aim) {
        if (!this.preview(aim).valid()) {
            return false;
        }
        this.cast.add(aim);
        this.ready = false;
        return true;
    }

    @Override
    public Optional<SpellAim> ownAim() {
        return this.ready ? this.ownAim : Optional.empty();
    }
}
