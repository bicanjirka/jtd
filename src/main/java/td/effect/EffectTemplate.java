package td.effect;

/**
 * An ability's authored {@link Effect}, before a {@link DamageSink} is bound: which sink applies is
 * only known when the ability fires.
 */
public sealed interface EffectTemplate permits ShieldTemplate, InvisibleTemplate, HealTemplate, SprintTemplate, SpellproofTemplate, UnyieldingTemplate,
        ResolveTemplate, EnGardeTemplate, CrackTemplate, WitherTemplate, DazeTemplate, KneelTemplate {

    Effect toEffect(DamageSink sink);

    /** The same from a caster of {@code healthPoints} of full health, which sizes what it gives as a share of that. */
    default EffectTemplate sizedFor(int healthPoints) {
        return this;
    }

    /** The kind this template produces, without building an {@link Effect}. */
    EffectKind kind();
}
