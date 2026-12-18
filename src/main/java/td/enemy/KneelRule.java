package td.enemy;

import td.effect.EffectKind;
import td.effect.KneelTemplate;
import td.term.TermNumbers;
import td.term.TermText;
import td.world.GameWorld;
import td.world.LoadedLevel;

/** Its enemy kneels as it is set off, and one that lives to the end of that is healed up to {@code share} of its full health. */
public record KneelRule(KneelTemplate kneel, float share) implements CastMechanic, MobMechanic {

    /** It remembers nothing of its own. */
    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return this;
    }

    /** The kneel shows as released for itself. */
    @Override
    public boolean cast(MobAbilityContext cast) {
        cast.applyEffect(this.kneel, new SelfTarget());
        return false;
    }

    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        if (mob.moments().effectLostWithin(EffectKind.KNEELING, gameTime, 0).isPresent()) {
            mob.recovery().riseTo(this.share, mob.trace().observer());
        }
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
    public TermText says(AbilityText.Words words) {
        return TermText.of("gains ").plus(GivenEffectText.of(this.kneel)).plus(", and as that ends is restored to "
                + TermNumbers.percent(this.share) + " of its full health");
    }
}
