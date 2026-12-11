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
            case FreezeTowersAction a -> context.freezeTowers(a);
            case BlackoutAction a -> context.turnLights(a);
            case SignalAction a -> context.signal(a);
        }
    }
}
