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
import td.ui.render.Palette;
import td.ui.sheet.TermLooks;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.event.KeyEvent;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static td.ui.hud.DevShortcuts.alt;
import static td.ui.hud.DevShortcuts.altShift;
import static td.ui.hud.PanelParts.button;
import static td.ui.hud.PanelParts.label;
import static td.ui.hud.PanelParts.name;
import static td.ui.hud.PanelParts.parsed;
import static td.ui.hud.PanelParts.row;
import static td.ui.hud.PanelParts.rows;

/**
 * The dev panel's Selected section: what can be done to the tower or the enemy selected on the board. It shows the card
 * of what is selected: a tower takes XP, full ability bars, a buff or debuff and a reset, an enemy an effect, a
 * clear, a kill, a heal, a removal and an observer. The cards take the same room, so what is under them never moves.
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
    private final JLabel selectedName = name();
    private final CardLayout selectionCards = new CardLayout();
    private final JPanel selectionArea = new JPanel(this.selectionCards);

    private DevSelection shownSelection = DevSelection.none();
    private Runnable onResetTower = () -> {
    };

    DevSelectedSection(Supplier<DevControls> dev, DevShortcuts shortcuts, LiveControls live, Consumer<String> status) {
        this.dev = dev;
        this.shortcuts = shortcuts;
        this.status = status;
        shortcuts.releaseFocusOnEscape(this.xp);
        this.effectFields.textFields().forEach(shortcuts::releaseFocusOnEscape);
        this.buffFields.textFields().forEach(shortcuts::releaseFocusOnEscape);

        HudButton grant = button("Grant", this::grantXp);
        HudButton readyAbilities = button("Ready abilities", () -> status.accept(dev.get().readySelectedTowerAbilities()));
        HudButton reset = button("Reset", () -> this.onResetTower.run());
        HudButton applyBuff = button("Apply", this::applyBuff);
        HudButton applyEffect = button("Apply", this::applyEffect);
        HudButton clearEffects = button("Clear", () -> status.accept(dev.get().clearEnemyEffects()));
        HudButton kill = button("Kill", () -> status.accept(dev.get().killSelectedEnemy()));
        HudButton heal = button("Heal", () -> status.accept(dev.get().healSelectedEnemy()));
        HudButton remove = button("Remove", () -> status.accept(dev.get().removeSelectedEnemy()));
        HudToggleButton observe = live.toggle("Observe", () -> dev.get().selection().observed(),
                _ -> status.accept(dev.get().toggleObserveSelected()));
        this.selectionArea.setOpaque(false);
        JLabel nothing = label("Select a tower or an enemy on the board first.");
        nothing.setForeground(PanelParts.MUTED);
        this.card(CARD_NOTHING, nothing);
        this.card(CARD_TOWER, row(label("XP"), this.xp, grant, readyAbilities, reset),
                row(this.buffChoice.component(), applyBuff), row(this.buffFields.component()));
        this.card(CARD_ENEMY, row(this.effectChoice.component(), applyEffect, clearEffects), row(this.effectFields.component()),
                row(kill, heal, remove, observe));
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
        shortcuts.bind("Enemy", alt(KeyEvent.VK_M), "observe it", observe);
    }

    private void card(String name, JComponent... rows) {
        JPanel card = new JPanel(new BorderLayout());
        card.setOpaque(false);
        card.add(rows(rows), BorderLayout.NORTH);
        this.selectionArea.add(card, name);
    }

    /** What is selected, for the section's caption line. */
    JComponent selectedName() {
        return this.selectedName;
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

    /** Whether a list this section opened has the keyboard focus. */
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
        this.selectedName.setText(selection.description());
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
