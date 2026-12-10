package td.enemy;

/**
 * Freezes the tower that hurt its caster most since it last froze any, and one more for each phase of its fight the
 * caster has reached after the first.
 */
public record FreezeAttackersAction(int ticks) implements FreezeTowersAction {

    @Override
    public boolean answersAttackers() {
        return true;
    }
}
