package td.ui.render;

/**
 * The Haunting's cloth going after it as it leaves a stretch.
 *
 * @param body the boss as it stood there
 * @param gone how far it is gone, 0 to 1
 */
public record HauntingLeavesDraw(EnemyBodyDraw body, float gone) implements HauntingBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.STANDING;
    }
}
