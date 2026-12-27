package td.ui.render;

/** What the Haunting's fight shows of its own. */
public sealed interface HauntingBossDraw extends BossDraw permits HauntingSeamsDraw, HauntingMistDraw, HauntingTrackDraw, HauntingClothDraw,
        HauntingScrapsDraw, HauntingLeavesDraw, HauntingDraw {
}
