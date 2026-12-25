package td.ui.hud;

import td.dev.DevControls;
import td.dev.DevEffects;
import td.dev.DevSelection;
import td.effect.EffectKind;
import td.term.Side;
import td.tower.TowerTerm;
import td.ui.control.HudButton;
import td.ui.control.HudTextField;
import td.ui.control.HudToggleButton;
import td.ui.paint.Hud;
import td.ui.render.Palette;
import td.ui.sheet.TermLooks;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.KeyEvent;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static td.ui.hud.DevParts.button;
import static td.ui.hud.DevParts.gap;
import static td.ui.hud.DevParts.label;
import static td.ui.hud.DevParts.parsed;
import static td.ui.hud.DevParts.row;
import static td.ui.hud.DevParts.toggle;
import static td.ui.hud.DevShortcuts.alt;
import static td.ui.hud.DevShortcuts.altShift;

/**
 * The dev panel's Selected row: what can be done to the tower or the enemy selected on the board. It shows the card
 * of what is selected: a tower takes XP, full ability bars, a buff or debuff and a reset, an enemy an effect, a
 * clear, a kill, a heal, a removal and an observer.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DevSelectedSection {

    private static final String CARD_NOTHING = "nothing";
    private static final String CARD_TOWER = "tower";
    private static final String CARD_ENEMY = "enemy";
    private static final Choices<EffectKind> ENEMY_EFFECTS = Choices.ofTerms(DevEffects.enemyKinds(),
            Comparator.comparing(EffectKind::category), kind -> kind.category().label(),
            kind -> TermLooks.frameOf(kind.category()), TermLooks::faceOf, DevEffects::whyUnusable);
    private static final Choices<TowerTerm> TOWER_TERMS = Choices.ofTerms(DevEffects.towerTerms(),
            Comparator.comparing(TowerTerm::side), term -> sideLabel(term.side()), DevSelectedSection::sideFrame,
            TermLooks::faceOf, DevEffects::whyUngrantable);
    /** A selected unit's name has this much room, a longer one ending in an ellipsis, so its row never widens the panel. */
    private static final int SELECTED_NAME_WIDTH = 72;

    private final Supplier<DevControls> dev;
    private final DevShortcuts shortcuts;
    private final Consumer<String> status;
    private final HudTextField xp = new HudTextField("150", 4);
    private final DevFieldSlots<EffectKind> effectFields = new DevFieldSlots<>(DevEffects.enemyKinds(),
            DevEffects::enemyFields, EffectKind.CHILL);
    private final DevFieldSlots<TowerTerm> buffFields = new DevFieldSlots<>(DevEffects.towerTerms(),
            DevEffects::towerFields, TowerTerm.HASTE);
    private final ChoiceButton<EffectKind> effectChoice = new ChoiceButton<>(ENEMY_EFFECTS, EffectKind.CHILL,
            () -> this.choiceClosed(this.effectFields, this.effectChoice));
    private final ChoiceButton<TowerTerm> buffChoice = new ChoiceButton<>(TOWER_TERMS, TowerTerm.HASTE,
            () -> this.choiceClosed(this.buffFields, this.buffChoice));
    private final JLabel towerSelected = label("");
    private final JLabel enemySelected = label("");
    private final CardLayout selectionCards = new CardLayout();
    private final JPanel selectionArea = new JPanel(this.selectionCards);
    private final HudToggleButton observeSelected = toggle("Observe");

    private DevSelection shownSelection = DevSelection.none();
    private Runnable onResetTower = () -> {
    };

    DevSelectedSection(Supplier<DevControls> dev, DevShortcuts shortcuts, Consumer<String> status) {
        this.dev = dev;
        this.shortcuts = shortcuts;
        this.status = status;
        // The selection shows whether it is observed once the game loop has done it, so the toggle waits for that.
        this.observeSelected.addActionListener(_ -> {
            this.observeSelected.setSelected(this.shownSelection.observed());
            status.accept(dev.get().toggleObserveSelected());
        });
        shortcuts.releaseFocusOnEscape(this.xp);
        this.effectFields.textFields().forEach(shortcuts::releaseFocusOnEscape);
        this.buffFields.textFields().forEach(shortcuts::releaseFocusOnEscape);

        for (JLabel name : List.of(this.towerSelected, this.enemySelected)) {
            name.setPreferredSize(new Dimension(SELECTED_NAME_WIDTH, name.getFontMetrics(Hud.LABEL_FONT).getHeight()));
        }
        HudButton grant = button("Grant", this::grantXp);
        HudButton readyAbilities = button("Ready abilities", () -> status.accept(dev.get().readySelectedTowerAbilities()));
        HudButton reset = button("Reset", () -> this.onResetTower.run());
        HudButton applyBuff = button("Apply", this::applyBuff);
        HudButton applyEffect = button("Apply", this::applyEffect);
        HudButton clearEffects = button("Clear", () -> status.accept(dev.get().clearEnemyEffects()));
        HudButton kill = button("Kill", () -> status.accept(dev.get().killSelectedEnemy()));
        HudButton heal = button("Heal", () -> status.accept(dev.get().healSelectedEnemy()));
        HudButton remove = button("Remove", () -> status.accept(dev.get().removeSelectedEnemy()));
        this.selectionArea.setOpaque(false);
        this.selectionArea.add(row(label("Select a tower or an enemy on the board first.")), CARD_NOTHING);
        this.selectionArea.add(row(this.towerSelected, gap(), label("XP"), this.xp, grant, readyAbilities, gap(),
                this.buffChoice.component(), this.buffFields.component(), applyBuff, gap(), reset), CARD_TOWER);
        this.selectionArea.add(row(this.enemySelected, gap(), this.effectChoice.component(),
                this.effectFields.component(), applyEffect, clearEffects, gap(), kill, heal, remove, gap(),
                this.observeSelected), CARD_ENEMY);
        this.selectionCards.show(this.selectionArea, CARD_NOTHING);

        shortcuts.submitOnEnter(this.xp, grant, this::grantXp);
        this.effectFields.textFields().forEach(field -> shortcuts.submitOnEnter(field, applyEffect, this::applyEffect));
        this.buffFields.textFields().forEach(field -> shortcuts.submitOnEnter(field, applyBuff, this::applyBuff));
        shortcuts.bind("Tower", alt(KeyEvent.VK_X), "XP to grant", this.xp);
        shortcuts.bind("Tower", altShift(KeyEvent.VK_X), "reset", reset);
        shortcuts.bind("Tower", altShift(KeyEvent.VK_B), "make its abilities ready", readyAbilities);
        shortcuts.bind("Tower", alt(KeyEvent.VK_Y), "choose the buff or debuff", this.buffChoice);
        shortcuts.bind("Tower", altShift(KeyEvent.VK_Y), "grant the buff or debuff", applyBuff);
        shortcuts.bind("Enemy", alt(KeyEvent.VK_F), "choose the effect", this.effectChoice);
        shortcuts.bind("Enemy", altShift(KeyEvent.VK_F), "apply the effect", applyEffect);
        shortcuts.bind("Enemy", alt(KeyEvent.VK_D), "clear its effects", clearEffects);
        shortcuts.bind("Enemy", alt(KeyEvent.VK_Q), "kill", kill);
        shortcuts.bind("Enemy", alt(KeyEvent.VK_W), "heal to full", heal);
        shortcuts.bind("Enemy", altShift(KeyEvent.VK_Q), "remove", remove);
        shortcuts.bind("Enemy", alt(KeyEvent.VK_M), "observe it", this.observeSelected);
    }

    JComponent component() {
        return this.selectionArea;
    }

    /** The layer the tooltips of the effects and buffs to choose from open on. */
    void setTooltips(TooltipLayer tooltips) {
        this.effectChoice.setTooltips(tooltips);
        this.buffChoice.setTooltips(tooltips);
    }

    void onResetTower(Runnable listener) {
        this.onResetTower = listener;
    }

    /** Whether a list this row opened has the keyboard focus. */
    boolean holdsFocus() {
        return this.effectChoice.holdsFocus() || this.buffChoice.holdsFocus();
    }

    /** Shows the card for what is selected now, and names it; only a change repaints. */
    void refresh() {
        if (this.dev.get() == null) {
            return;
        }
        DevSelection selection = this.dev.get().selection();
        if (selection.equals(this.shownSelection)) {
            return;
        }
        this.shownSelection = selection;
        boolean tower = selection.kind() == DevSelection.Kind.TOWER;
        this.towerSelected.setText(tower ? selection.description() : "");
        this.enemySelected.setText(tower ? "" : selection.description());
        this.observeSelected.setSelected(selection.observed());
        this.selectionCards.show(this.selectionArea, switch (selection.kind()) {
            case NONE -> CARD_NOTHING;
            case TOWER -> CARD_TOWER;
            case ENEMY -> CARD_ENEMY;
        });
    }

    private boolean grantXp() {
        OptionalInt amount = parsed(this.xp, this.status);
        amount.ifPresent(granted -> this.status.accept(this.dev.get().grantXpToSelected(granted)));
        return amount.isPresent();
    }

    private boolean applyEffect() {
        Optional<List<Float>> values = this.effectFields.values(this.status);
        values.ifPresent(typed -> this.status.accept(this.dev.get().applyEffectToEnemy(this.effectChoice.chosen(), typed)));
        return values.isPresent();
    }

    private boolean applyBuff() {
        Optional<List<Float>> values = this.buffFields.values(this.status);
        values.ifPresent(typed -> this.status.accept(this.dev.get().grantToSelectedTower(this.buffChoice.chosen(), typed)));
        return values.isPresent();
    }

    /** The chosen item's own fields take the slots, and the keys go back to the board. */
    private <T> void choiceClosed(DevFieldSlots<T> slots, ChoiceButton<T> choice) {
        slots.show(choice.chosen());
        this.shortcuts.releaseFocus();
    }

    private static String sideLabel(Side side) {
        return side.name().toLowerCase(Locale.ROOT);
    }

    private static Palette sideFrame(TowerTerm term) {
        return switch (term.side()) {
            case BUFF -> Palette.TERM_FRAME_TOWER_BUFF;
            case DEBUFF -> Palette.TERM_FRAME_TOWER_DEBUFF;
        };
    }
}
