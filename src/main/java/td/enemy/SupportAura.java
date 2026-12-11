package td.enemy;

import td.effect.EffectKind;

import java.util.Optional;

/** The effect kind and radius, in cells, a definition projects onto allies, for drawing a ring. */
public record SupportAura(EffectKind kind, float radiusCells) {

    /** The one {@code action} projects, if any. */
    static Optional<SupportAura> of(AbilityAction action) {
        return switch (action) {
            case ApplyEffectAction apply -> switch (apply.target()) {
                case RadiusTarget radiusTarget -> Optional.of(new SupportAura(apply.template().kind(), radiusTarget.radiusCells()));
                case SelfTarget _, BoundTarget _ -> Optional.empty();
            };
            case BirthAction _, FellCalledAction _, MechanicAction _ -> Optional.empty();
            case LeaveZoneAction ignored -> Optional.empty();
            case ShoveAlliesAction ignored -> Optional.empty();
            case RewindAction rewind -> switch (rewind.target()) {
                case RadiusTarget radiusTarget -> Optional.of(new SupportAura(EffectKind.HEAL, radiusTarget.radiusCells()));
                case SelfTarget _, BoundTarget _ -> Optional.empty();
            };
            case CleanseAction _, TurnBackTimeAction _ -> Optional.empty();
            case FreezeNearAction ignored -> Optional.empty();
        };
    }
}
