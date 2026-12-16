package td.effect;

/**
 * An ability's authored {@link Effect}, before a {@link DamageSink} is bound: which sink applies is
 * only known when the ability fires.
 */
public sealed interface EffectTemplate permits ShieldTemplate, InvisibleTemplate, HealTemplate, SprintTemplate, SpellproofTemplate, UnyieldingTemplate,
        ResolveTemplate, EnGardeTemplate, CrackTemplate, WitherTemplate, DazeTemplate, KneelTemplate, SealTemplate,
        AgilityShieldTemplate {

    Effect toEffect(DamageSink sink);

    /** The same from a caster of {@code healthPoints} of full health and {@code agility}, which size what it gives. */
    default EffectTemplate sizedFor(int healthPoints, float agility) {
        return this;
    }

    /** The kind this template produces, without building an {@link Effect}. */
    EffectKind kind();
}
