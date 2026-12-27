package td.ui.render;

/** What flies off the Haunting as it breaks into a phase, behind it, so that nothing hides the form it breaks into. */
public record HauntingScrapsDraw(BossDebrisDraw scraps) implements HauntingBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return this.scraps.out() < 1f ? DrawHeight.STANDING : DrawHeight.GROUND;
    }
}
