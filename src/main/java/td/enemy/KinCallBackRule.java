package td.enemy;

import td.term.TermText;
import td.world.LoadedLevel;

import java.util.List;

/**
 * Calls one of {@code rebornId} back, as it is set off, for the last of its kin {@code kinId} that fell: on the lane
 * that one walked, at that lane's crossing with another nearest where it fell, or where it fell if its lane crosses
 * none. The place is settled as the kin falls, and the fall is a {@link MobMoments.Moment#KIN_FELL} a phase may begin at.
 */
public record KinCallBackRule(String kinId, String rebornId) implements CastMechanic {

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobKinCallBack(this.kinId);
    }

    @Override
    public boolean cast(MobAbilityContext cast) {
        DefinedEnemyMob caster = cast.caster();
        return caster.mechanics().find(MobKinCallBack.class)
                .map(bond -> bond.callBack(caster, this.rebornId, cast.world(), cast.gameTime())).orElse(false);
    }

    @Override
    public List<String> brings() {
        return List.of(this.rebornId);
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
        return TermText.of("calls it back, reborn, on its own lane where the lanes cross nearest the place it fell")
                .plus(AbilityText.brought(this.brings(), words));
    }
}
