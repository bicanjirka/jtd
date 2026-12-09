package td.enemy;

import td.zone.ZoneKind;

import java.util.Set;

/** The ground zones of {@code kinds} reach this enemy only as far as {@code reach} says. */
public record GroundTrait(TraitTerm term, GroundReach reach, Set<ZoneKind> kinds) implements Trait {

    public GroundTrait {
        kinds = Set.copyOf(kinds);
    }

    /** Floats over the ground that burns, poisons, chills or drains what stands on it. */
    public static GroundTrait airborne() {
        return new GroundTrait(TraitTerm.AIRBORNE, GroundReach.NONE,
                Set.of(ZoneKind.BURNING_GROUND, ZoneKind.TAR, ZoneKind.FROST_GROUND, ZoneKind.FALLOUT));
    }

    /** Tar and frost ground hurt it but can't hold it. */
    public static GroundTrait sureFooted() {
        return new GroundTrait(TraitTerm.SURE_FOOTED, GroundReach.DAMAGE_ONLY, Set.of(ZoneKind.TAR, ZoneKind.FROST_GROUND));
    }

    @Override
    public GroundReach groundReach(ZoneKind kind) {
        return this.kinds.contains(kind) ? this.reach : GroundReach.FULL;
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(this.term, this.term.describe());
    }
}
