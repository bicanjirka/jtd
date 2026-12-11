package td.enemy;

/** Executes what a fired ability does. */
public final class AbilityExecutor {

    private AbilityExecutor() {
    }

    public static void execute(AbilityAction action, AbilityActions context) {
        switch (action) {
            case ApplyEffectAction a -> context.applyEffect(a.template(), a.target());
            case BirthAction a -> context.bringForth(a);
            case FellCalledAction _ -> context.fellCalled();
            case LeaveZoneAction a -> context.leaveZone(a);
            case ShoveAlliesAction a -> context.shoveAllies(a);
            case RestoringAction a -> context.restore(a);
            case FreezeNearAction a -> context.freezeNear(a);
            case MechanicAction a -> context.setOff(a.mechanic());
        }
    }
}
