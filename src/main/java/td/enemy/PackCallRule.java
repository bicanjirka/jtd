package td.enemy;

import td.term.TermText;
import td.world.LoadedLevel;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Calls, each time it is set off, the next of its {@code packs}, the first again after the last, where the next lane
 * in turn begins as it runs now: the lane after its mob's own first. A pack is one or more squads that come together;
 * they pay nothing.
 */
public record PackCallRule(List<List<SquadAction>> packs) implements CastMechanic {

    public PackCallRule {
        packs = packs.stream().map(List::copyOf).toList();
        if (packs.isEmpty() || packs.stream().anyMatch(List::isEmpty)) {
            throw new IllegalArgumentException("Every pack it calls holds a squad, and it calls at least one: " + packs);
        }
    }

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobPackCalls(this, pathIndex);
    }

    @Override
    public boolean cast(MobAbilityContext cast) {
        cast.caster().mechanics().find(MobPackCalls.class).ifPresent(calls -> calls.callNext(cast));
        return true;
    }

    @Override
    public List<String> brings() {
        return this.packs.stream().flatMap(List::stream).map(SquadAction::definitionId).distinct().toList();
    }

    @Override
    public CastFamily family() {
        return CastFamily.SUMMON;
    }

    @Override
    public boolean appliesEffects() {
        return false;
    }

    @Override
    public TermText says(AbilityText.Words words) {
        return TermText.of("calls the next of its " + this.packs.size() + " packs, the first again after the last, where"
                + " one lane after another begins as it runs now: " + this.packs.stream().map(pack -> worded(pack, words))
                .collect(Collectors.joining("; then ")) + "; they pay nothing");
    }

    private static String worded(List<SquadAction> pack, AbilityText.Words words) {
        return pack.stream().map(squad -> BirthText.squad(squad, words.enemyName().apply(squad.definitionId())))
                .collect(Collectors.joining(" and "));
    }
}
