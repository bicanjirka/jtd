package td.enemy;

import td.effect.EffectKind;
import td.effect.SealTemplate;
import td.term.TermNumbers;
import td.term.TermText;
import td.world.LoadedLevel;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Its enemy lies sealed as its fight comes to each phase of {@code sealsIn}: it comes with the phase, not as a cast, so
 * nothing that holds or silences it keeps the seal off. While the shell is whole it lets only part of each hit through,
 * grows back a share of its full health over the seal, and its kin that come near are tied to it and feed it for what is
 * left of the seal (those of its retinue further off fly in as it seals: {@link MobAttendance#callIn}); once enough of its
 * full health is lost in it, the shell breaks and gives it nothing more, and it lies sealed and bare to the end all the same.
 *
 * @param sealsIn the phases, the first being 0, as each of which begins it seals itself
 */
public record SealRule(SealTemplate seal, List<Integer> sealsIn, Shell shell, Feeding feeding) implements EnemyMechanic {

    public SealRule {
        sealsIn = List.copyOf(sealsIn);
        if (seal.durationTicks() < 1 || sealsIn.isEmpty() || sealsIn.stream().anyMatch(phase -> phase < 1)) {
            throw new IllegalArgumentException("A seal lasts, and comes with a later phase: " + seal + ", " + sealsIn);
        }
    }

    /**
     * The shell it lies in while whole.
     *
     * @param worth   how much of its full health it loses in the seal before the shell breaks
     * @param taken   how much of each hit gets through the shell, of damage over time and true damage as much as of a hit
     * @param regrows how much of its full health it grows back over a whole seal, evenly
     */
    public record Shell(float worth, float taken, float regrows) {

        public Shell {
            if (worth <= 0f || taken <= 0f || taken > 1f || regrows < 0f) {
                throw new IllegalArgumentException("A shell can be broken and lets something through: " + worth + ", " + taken);
            }
        }
    }

    /**
     * Who feeds a seal, and by how much: each of {@code kin} within {@code reachCells} of it while the shell is whole is
     * tied to it, up to {@code most} of them a seal, and heals it by {@code share} of its full health over the whole seal,
     * evenly, for as long as it lives and stays within reach.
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
     * @param name  what the sheet calls one of them
     * @param flies how fast one of its retinue called in flies, in pixels a tick
     */
    public record Kin(String id, String name, float flies) {
    }

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobSeal(this);
    }

    @Override
    public Optional<AbilityEntry> entry() {
        String phases = this.sealsIn.stream().map(phase -> TermNumbers.number(phase + 1L)).collect(Collectors.joining(" and "));
        return Optional.of(new AbilityEntry(AbilityTerm.AMBER_SEAL, TermText.of("as phase" + (this.sealsIn.size() > 1 ? "s " : " ")
                        + phases + " begin" + (this.sealsIn.size() > 1 ? "" : "s") + ", gains ").plus(GivenEffectText.of(this.seal))
                .plus(", and nothing holds it off; while its shell is whole it lets only " + TermNumbers.percent(this.shell.taken())
                        + " of each hit through, grows back " + TermNumbers.percent(this.shell.regrows()) + " of its full health as a ")
                .plus(EffectKind.HEAL).plus(", and each " + this.feeding.kin().name() + " within " + TermNumbers.cells(this.feeding.reachCells())
                        + " of it is tied to it and feeds it " + TermNumbers.percent(this.feeding.share()) + " more as a ").plus(EffectKind.HEAL)
                .plus(" over the seal, " + TermNumbers.number(this.feeding.most()) + " at most, until it is killed or walks off; as it seals,"
                        + " each of its retinue further off flies straight to its place behind it, ").plus(TraitTerm.AIRBORNE)
                .plus(" until it lands; once it has lost "
                        + TermNumbers.percent(this.shell.worth()) + " of its full health sealed, the shell breaks, and it is given nothing more"
                        + " and takes every hit whole")));
    }
}
