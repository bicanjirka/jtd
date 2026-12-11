package td.enemy;

/** An action that gives the caster or the allies near it something back: health, or freedom from what ails them. */
public sealed interface RestoringAction extends AbilityAction permits RewindAction, CleanseAction, PurgeAction, AbsorbShadowAction, MistAction {

    /** Whom it reaches. */
    EffectTarget target();
}
