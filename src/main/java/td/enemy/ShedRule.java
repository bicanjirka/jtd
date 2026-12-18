package td.enemy;

import td.term.TermNumbers;
import td.term.TermText;
import td.world.LoadedLevel;

import java.util.List;
import java.util.Optional;

/**
 * Its mob sheds a swarm of {@code members} of {@code kinId} for each of {@code parts} equal parts of its health it loses,
 * laid back along its course behind it, {@code apartCells} apart, none ahead; set off as it dies, it sheds every swarm it
 * still holds, so it sheds {@code parts} in all however it is killed. What it sheds pays nothing.
 */
public record ShedRule(String kinId, int members, float apartCells, int parts) implements CastMechanic {

    public ShedRule {
        if (members < 1 || parts < 1 || apartCells <= 0f) {
            throw new IllegalArgumentException("A shed lays some apart, in some parts: " + members + ", " + apartCells + ", " + parts);
        }
    }

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobShedding(this);
    }

    @Override
    public List<String> brings() {
        return List.of(this.kinId);
    }

    /** What the swarms it sheds are. */
    SpawnEnemiesAction swarm() {
        return new SpawnEnemiesAction(this.kinId, AbilitySpawnShape.brood(this.members, 1f, 0f).atOnce(), false);
    }

    @Override
    public boolean cast(MobAbilityContext cast) {
        cast.caster().mechanics().find(MobShedding.class)
                .ifPresent(shedding -> shedding.shedAll(cast.caster(), cast.world(), cast.gameTime()));
        return false;
    }

    @Override
    public CastFamily family() {
        return CastFamily.SUMMON;
    }

    @Override
    public boolean appliesEffects() {
        return false;
    }

    /** Not on the sheet: its entry says it. */
    @Override
    public TermText says(AbilityText.Words words) {
        return TermText.of("sheds every swarm it still holds").plus(AbilityText.brought(this.brings(), words));
    }

    @Override
    public Optional<AbilityEntry> entry() {
        return Optional.of(new AbilityEntry(AbilityTerm.BLEED, TermText.of("for each " + TermNumbers.ordinal(this.parts)
                + " of its health it loses, and as it dies for each it has not yet shed, sheds " + this.members + " behind it, "
                + TermNumbers.cells(this.apartCells) + " apart and none ahead, who pay nothing: " + this.members * this.parts + " in all")));
    }
}
