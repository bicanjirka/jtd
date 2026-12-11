package td.enemy;

import td.damage.DamageMix;
import td.damage.DamageUnits;
import td.term.TermNumbers;
import td.term.TermText;
import td.world.LoadedLevel;

import java.util.Optional;

/** What others its enemy sends in its place ({@link SendInPlaceAction}) have been through, which its sheet tells. */
public record StandInRule() implements EnemyMechanic {

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new StandIns();
    }

    private static final class StandIns implements MobMechanic {

        @Override
        public Optional<TraitEntry> traitEntry(DefinedEnemyMob mob) {
            MobErrand errand = mob.life().errand();
            TermText rule = TermText.of("while those it sent in its place fight, nothing reaches it and nothing on it runs");
            if (!errand.isAway()) {
                return Optional.of(TraitEntry.of(TraitTerm.STEPPED_BACK, rule).asDormant());
            }
            DamageMix taken = errand.taken();
            return Optional.of(TraitEntry.of(TraitTerm.STEPPED_BACK, rule.plus("; they have taken " + points(taken.physical())
                    + " physical and " + points(taken.magic()) + " magic damage")));
        }

        private static String points(long units) {
            return TermNumbers.number((float) (units / DamageUnits.PER_POINT));
        }
    }
}
