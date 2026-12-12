package td.enemy;

import td.effect.EffectKind;
import td.effect.SealTemplate;
import td.term.TermNumbers;
import td.term.TermText;
import td.world.LoadedLevel;

/**
 * Its enemy lies sealed as it is set off. While the shell is whole it grows back {@code regrows} of its full health over
 * the seal, and its kin that come near feed it; once a share {@code shell} of its full health is lost in it, the shell
 * breaks and gives it nothing more, but it lies sealed to the end all the same.
 *
 * @param shell   how much of its full health it loses in the seal before the shell breaks
 * @param regrows how much of its full health it grows back over a whole seal, evenly
 */
public record SealRule(SealTemplate seal, float shell, float regrows, Feeding feeding) implements CastMechanic {

    public SealRule {
        if (seal.durationTicks() < 1 || shell <= 0f || regrows < 0f) {
            throw new IllegalArgumentException("A seal lasts, and its shell can be broken: " + seal + ", " + shell);
        }
    }

    /**
     * Who feeds a seal, and by how much: each of {@code kin} that comes within {@code reachCells} of it while the shell
     * is whole, once a seal, heals it by {@code share} of its full health, up to {@code most} of them.
     */
    public record Feeding(Kin kin, float reachCells, int most, float share) {

        public Feeding {
            if (reachCells <= 0f || most < 0 || share < 0f) {
                throw new IllegalArgumentException("A feed comes from somewhere and gives something: " + reachCells);
            }
        }
    }

    /**
     * The enemies that feed it, by their definition's id.
     *
     * @param name what the sheet calls one of them
     */
    public record Kin(String id, String name) {
    }

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobSeal(this);
    }

    /** The seal shows as released for itself; one already sealed is not sealed again. */
    @Override
    public boolean cast(MobAbilityContext cast) {
        DefinedEnemyMob caster = cast.caster();
        if (caster.hasEffect(EffectKind.SEALED)) {
            return false;
        }
        cast.applyEffect(this.seal, new SelfTarget());
        if (caster.hasEffect(EffectKind.SEALED)) {
            caster.mechanics().find(MobSeal.class).ifPresent(seals -> seals.sealed(caster, cast.gameTime()));
        }
        return false;
    }

    @Override
    public CastFamily family() {
        return CastFamily.HEAL;
    }

    @Override
    public boolean appliesEffects() {
        return true;
    }

    @Override
    public TermText says() {
        return TermText.of("gains ").plus(GivenEffectText.of(this.seal)).plus(", in which it grows back "
                + TermNumbers.percent(this.regrows) + " of its full health as a ").plus(EffectKind.HEAL).plus(", and each "
                + this.feeding.kin().name() + " that comes within " + TermNumbers.cells(this.feeding.reachCells())
                + " of it feeds it " + TermNumbers.percent(this.feeding.share()) + " more as a ").plus(EffectKind.HEAL).plus(", "
                + TermNumbers.number(this.feeding.most()) + " at most; once it has lost " + TermNumbers.percent(this.shell)
                + " of its full health sealed, the shell breaks, and it is given nothing more");
    }
}
