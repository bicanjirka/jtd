package td;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import td.fixtures.FakeTerm;
import td.path.Vec2;
import td.spell.AimInput;
import td.spell.CastRequest;
import td.spell.SpellBar;
import td.spell.SpellSource;
import td.term.Term;
import td.term.TermText;
import td.tower.TowerFactory;
import td.tower.spell.AimShape;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class SpellAimMachineTest {

    private static final Term SPELL = new FakeTerm("spell.aimed", "Aimed", TermText.of("is aimed"));
    private static final SpellSource ONE = new SpellSource.OfTower(TowerFactory.Type.SNIPER);
    private static final SpellSource OTHER = new SpellSource.OfTower(TowerFactory.Type.BURST);
    private static final Vec2 CURSOR = new Vec2(120, 80);
    private static final Vec2 ELSEWHERE = new Vec2(300, 200);
    private static final long LATE = SpellAimMachine.TAP_MILLIS + 1;
    private static final SpellBar ENEMY_READY = bar(ready(ONE, AimShape.ENEMY), ready(OTHER, AimShape.CIRCLE));

    private static SpellBar.Slot ready(SpellSource source, AimShape shape) {
        return SpellBar.Slot.offering(source, SPELL, shape).withReady(1);
    }

    private static SpellBar bar(SpellBar.Slot... slots) {
        return new SpellBar(List.of(slots));
    }

    private static Vec2 right(Vec2 of, double pixels) {
        return new Vec2(of.x() + pixels, of.y());
    }

    private static AimInput lineRightFrom(Vec2 at) {
        return new AimInput.Drawn(at, right(at, PointerTrail.LENGTH));
    }

    private static SpellAimMachine atCursor() {
        return SpellAimMachine.idle().moved(CURSOR);
    }

    /** {@code source}'s key tapped: down, and up before a tap's time is out. */
    private static SpellAimMachine.Step tapped(SpellAimMachine machine, SpellSource source, SpellBar bar) {
        return machine.keyDown(source, bar, 0).next().keyUp(source, bar, SpellAimMachine.TAP_MILLIS);
    }

    @Test
    void aTapOfASpellTakingOneUnitCastsOnTheSelectionWhereItCan() {
        SpellBar onSelection = bar(ready(ONE, AimShape.ENEMY).withCastsOnSelection(true));

        SpellAimMachine.Step step = tapped(atCursor(), ONE, onSelection);

        assertThat(step.cast()).contains(new CastRequest(ONE, 0, new AimInput.AtSelection()));
        assertThat(step.next().aiming()).isFalse();
    }

    @Test
    void aTapThatCannotCastOnTheSelectionLeavesTheSpellWaitingForAClick() {
        SpellAimMachine.Step onNothingSelected = tapped(atCursor(), ONE, ENEMY_READY);
        SpellAimMachine.Step ofACircle = tapped(atCursor(), OTHER, ENEMY_READY);

        assertThat(onNothingSelected.cast()).isEmpty();
        assertThat(onNothingSelected.next().aiming()).isTrue();
        assertThat(ofACircle.cast()).isEmpty();
        assertThat(ofACircle.next().aiming()).isTrue();
    }

    @Test
    void aKeyLetGoAfterATapsTimeCastsWhereThePointerIsThen() {
        SpellAimMachine held = atCursor().keyDown(OTHER, ENEMY_READY, 0).next().moved(ELSEWHERE);

        SpellAimMachine.Step step = held.keyUp(OTHER, ENEMY_READY, LATE);

        assertThat(step.cast()).contains(new CastRequest(OTHER, 0, new AimInput.AtPoint(ELSEWHERE)));
        assertThat(step.next().aiming()).isFalse();
    }

    @Test
    void aKeyLetGoWithThePointerOffTheBoardCastsNothing() {
        SpellAimMachine held = atCursor().keyDown(OTHER, ENEMY_READY, 0).next().left();

        SpellAimMachine.Step step = held.keyUp(OTHER, ENEMY_READY, LATE);

        assertThat(step.cast()).isEmpty();
        assertThat(step.next().aiming()).isFalse();
    }

    @Test
    void aFreeLineHeldOnAKeyIsCastAtThePointerTheWayItWasMoving() {
        SpellBar line = bar(ready(ONE, AimShape.LINE_FREE));
        SpellAimMachine held = atCursor().keyDown(ONE, line, 0).next().moved(right(CURSOR, 100));

        SpellAimMachine.Step step = held.keyUp(ONE, line, LATE);

        assertThat(step.cast()).map(CastRequest::aim).contains(lineRightFrom(right(CURSOR, 100)));
    }

    @Test
    void aClickedFreeLineKeepsTheWayThePointerCameThoughTheHandShakesDuringTheClick() {
        Vec2 pressed = right(CURSOR, 100);
        SpellAimMachine clicking = atCursor().button(ONE, bar(ready(ONE, AimShape.LINE_FREE))).next().moved(pressed)
                .pressed(pressed);
        Vec2 shaken = new Vec2(pressed.x(), pressed.y() + PointerTrail.LENGTH / 2);

        SpellAimMachine.Step step = clicking.moved(shaken).released(shaken, true);

        assertThat(step.cast()).map(CastRequest::aim).contains(lineRightFrom(pressed));
    }

    @Test
    void aFreeLineDraggedFromItsPressGoesTheWayItWasDragged() {
        Vec2 pressed = right(CURSOR, 100);
        Vec2 below = new Vec2(pressed.x(), pressed.y() + 100);
        SpellAimMachine dragged = atCursor().button(ONE, bar(ready(ONE, AimShape.LINE_FREE))).next().moved(pressed)
                .pressed(pressed).moved(below);

        SpellAimMachine.Step step = dragged.released(below, true);

        assertThat(step.cast()).map(CastRequest::aim).contains(new AimInput.Drawn(pressed, below));
    }

    @Test
    void theSameKeyWhileTheSpellWaitsPassesItToTheNextReadyTower() {
        SpellAimMachine waiting = tapped(atCursor(), OTHER, ENEMY_READY).next();

        SpellAimMachine again = waiting.keyDown(OTHER, ENEMY_READY, 1000).next();

        assertThat(again.shown()).map(CastRequest::skip).contains(1);
        assertThat(again.aiming()).isTrue();
    }

    @Test
    void aPressTheSystemRepeatsWhileTheKeyIsHeldChangesNothing() {
        SpellAimMachine held = atCursor().keyDown(OTHER, ENEMY_READY, 0).next();

        SpellAimMachine.Step repeated = held.keyDown(OTHER, ENEMY_READY, LATE);
        SpellAimMachine.Step letGo = repeated.next().keyUp(OTHER, ENEMY_READY, LATE);

        assertThat(repeated.next()).isEqualTo(held);
        assertThat(repeated.cast()).isEmpty();
        assertThat(letGo.cast()).map(CastRequest::aim).contains(new AimInput.AtPoint(CURSOR));
    }

    @Test
    void aSpellNoTowerHasReadyOnlyFlashes() {
        SpellBar waiting = bar(SpellBar.Slot.offering(ONE, SPELL, AimShape.ENEMY));

        SpellAimMachine.Step key = atCursor().keyDown(ONE, waiting, 0);
        SpellAimMachine.Step tile = atCursor().button(ONE, waiting);

        assertThat(List.of(key, tile)).allSatisfy(step -> {
            assertThat(step.cast()).isEmpty();
            assertThat(step.flash()).contains(ONE);
            assertThat(step.next().aiming()).isFalse();
            assertThat(step.endsPlacing()).isFalse();
        });
    }

    @Test
    void aSpellThatTakesNoAimCastsAsItsKeyGoesDown() {
        SpellBar global = bar(ready(ONE, AimShape.GLOBAL));

        SpellAimMachine.Step step = atCursor().keyDown(ONE, global, 0);

        assertThat(step.cast()).contains(new CastRequest(ONE, 0, new AimInput.None()));
        assertThat(step.next().aiming()).isFalse();
    }

    @Test
    void aSpellTakenInHandEndsThePlacingOfATowerAndPuttingItDownLeavesNothingInHand() {
        SpellAimMachine.Step taken = atCursor().keyDown(OTHER, ENEMY_READY, 0);
        SpellAimMachine.Step clicked = atCursor().button(OTHER, ENEMY_READY);

        SpellAimMachine down = clicked.next().cancelled();

        assertThat(taken.endsPlacing()).isTrue();
        assertThat(clicked.endsPlacing()).isTrue();
        assertThat(down.aiming()).isFalse();
        assertThat(down.shown()).isEmpty();
    }

    @Test
    void aClickOnASpotWhereTheCastWouldNotLandFlashesAndKeepsTheSpellWaiting() {
        SpellAimMachine waiting = atCursor().button(OTHER, ENEMY_READY).next();

        SpellAimMachine.Step missed = waiting.pressed(ELSEWHERE).released(ELSEWHERE, false);
        SpellAimMachine.Step landed = missed.next().pressed(CURSOR).released(CURSOR, true);

        assertThat(missed.cast()).isEmpty();
        assertThat(missed.flash()).contains(OTHER);
        assertThat(missed.next().aiming()).isTrue();
        assertThat(landed.cast()).contains(new CastRequest(OTHER, 0, new AimInput.AtPoint(CURSOR)));
        assertThat(landed.next().aiming()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = AimShape.class, mode = EnumSource.Mode.EXCLUDE, names = "GLOBAL")
    void aDraggedClickCastsWhatTheAimShowedJustBeforeItWasLetGo(AimShape shape) {
        SpellAimMachine dragged = atCursor().button(ONE, bar(ready(ONE, shape))).next().pressed(CURSOR).moved(ELSEWHERE);

        SpellAimMachine.Step step = dragged.released(ELSEWHERE, true);

        assertThat(step.cast()).isPresent().isEqualTo(dragged.shown());
    }

    @Test
    void aDraggedClickCastsWhereThePressWas() {
        SpellAimMachine dragged = atCursor().button(OTHER, ENEMY_READY).next().pressed(CURSOR).moved(ELSEWHERE);

        SpellAimMachine.Step step = dragged.released(ELSEWHERE, true);

        assertThat(step.cast()).contains(new CastRequest(OTHER, 0, new AimInput.AtPoint(CURSOR)));
    }

    @Test
    void anotherSpellsKeyWhileOneWaitsTakesThatOneInHand() {
        SpellAimMachine waiting = atCursor().button(OTHER, ENEMY_READY).next();

        SpellAimMachine other = waiting.keyDown(ONE, ENEMY_READY, 0).next();

        assertThat(other.shown()).map(CastRequest::source).isEqualTo(Optional.of(ONE));
    }
}
