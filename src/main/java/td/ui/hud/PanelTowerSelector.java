package td.ui.hud;

import td.economy.EconomyListener;
import td.economy.EconomyState;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.TowerInspection;
import td.ui.control.BuyTileLook;
import td.ui.control.ControlFace;
import td.ui.control.HudControls;
import td.ui.control.HudToggleButton;
import td.ui.control.SharpImageIcon;
import td.ui.paint.Hud;
import td.ui.paint.TowerLooks;
import td.ui.render.InfoSheet;
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;
import td.ui.render.TowerLook;
import td.ui.sheet.GlyphPainter;
import td.ui.sheet.TooltipLayer;
import td.ui.sheet.TowerSheetText;
import td.ui.tower.TowerSpriteFrameBuilder;
import td.util.ThreadConfined;
import td.world.GameHost;
import td.world.GameWorld;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.image.BufferedImage;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * The tower toolbar: one tile per {@link TowerFactory.Type}, in enum order, bordered in the tower's colour with its
 * price on a tag on its bottom edge. A tower the player can't afford keeps its colours: its border dims and its price turns red. Icons
 * come from {@link GlyphPainter#renderTowerIcon}.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public class PanelTowerSelector extends JPanel implements EconomyListener {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final int ICON_SIZE = 28;

    private final HudToggleButton[] buttons;
    private final TowerInspection[] shopTowers;
    private final float[] towerRanges;
    private final List<TowerFactory.Type> towerTypes;
    private GameWorld context;
    private BiConsumer<TowerFactory.Type, Float> onStartPlacing = (_, _) -> {
    };
    private Consumer<InfoSheet> onShowSheet = _ -> {
    };
    private TooltipLayer tooltips;
    private OptionalInt placing = OptionalInt.empty();

    public PanelTowerSelector() {
        initComponents();
        this.towerTypes = new ArrayList<>();

        TowerFactory.Type[] types = TowerFactory.Type.values();
        for (TowerFactory.Type type : types) {
            this.towerTypes.add(TowerFactory.Type.valueOf(type.toString()));
        }

        this.buttons = new HudToggleButton[this.towerTypes.size()];
        this.shopTowers = new TowerInspection[this.towerTypes.size()];
        this.towerRanges = new float[this.towerTypes.size()];
    }

    /** Each tile as large as an upgrade node, with room under it for its price tag. */
    private void makeButtons() {
        int side = Math.round(BuyTileLook.SIZE);
        Dimension size = new Dimension(side, side + BuyTileLook.tagOverhang());
        for (int i = 0; i < this.towerTypes.size(); i++) {
            HudToggleButton tile = new HudToggleButton();
            this.buttons[i] = tile;
            final int n = i;
            tile.addActionListener(evt -> doPlace(n));
            tile.setPreferredSize(size);
            tile.setMinimumSize(size);
            GridBagConstraints gridBagConstraints = new GridBagConstraints();
            gridBagConstraints.gridx = n;
            gridBagConstraints.gridy = 0;
            gridBagConstraints.insets = new Insets(0, 0, 0, 6);
            add(tile, gridBagConstraints);
        }
    }

    public void doInit(GameWorld c) {
        this.context = c;

        this.makeButtons();

        GameWorld previewWorld = new GameWorld(GameHost.noOp());
        GlyphPainter iconRenderer = new GlyphPainter();

        for (int i = 0; i < this.towerTypes.size(); i++) {
            TowerFactory.Type type = this.towerTypes.get(i);
            Tower tower = TowerFactory.createTower(type, previewWorld, 0, 0, type.price);
            this.shopTowers[i] = tower.inspect();
            this.towerRanges[i] = tower.baseRange();

            TowerLook look = TowerSpriteFrameBuilder.lookFor(type);
            BufferedImage icon = iconRenderer.renderTowerIcon(look, ICON_SIZE);
            this.buttons[i].setIcon(new SharpImageIcon(icon));
            this.buttons[i].setFace(ControlFace.tile(TowerLooks.color(look))
                    .withChip(String.valueOf(Character.toUpperCase(type.placementKey))));
        }

        this.context.economy().addEconomyListener(this);
        this.showPrices();
    }

    /** Once {@link #doInit} made the buttons: each one's hover is a tooltip of the tower it builds, at today's price. */
    public void setTooltips(TooltipLayer layer) {
        this.tooltips = layer;
        for (int i = 0; i < this.buttons.length; i++) {
            int index = i;
            layer.watchButton(this.buttons[i], () -> Optional.of(new SheetTooltip(
                    TooltipKey.of("shop", this.towerTypes.get(index).name()),
                    TowerSheetText.shopTooltip(this.priced(index)))));
        }
    }

    /** What starts placing a tower of a type, with the range its ghost shows. */
    public void onStartPlacing(BiConsumer<TowerFactory.Type, Float> start) {
        this.onStartPlacing = start;
    }

    /** What shows the sheet of the tower being placed in the Info pane. */
    public void onShowSheet(Consumer<InfoSheet> show) {
        this.onShowSheet = show;
    }

    public void stopPlacing() {
        this.untoggleAll();
        this.placing = OptionalInt.empty();
    }

    /** Shows the sheet of the tower being placed again, at today's price. */
    public void showPlacingSheet() {
        this.placing.ifPresent(i -> this.onShowSheet.accept(TowerSheetText.shop(this.priced(i))));
    }

    /** May run on the game-loop thread. */
    public void economyChanged(EconomyState state) {
        SwingUtilities.invokeLater(() -> {
            this.showPrices();
            if (this.tooltips != null) {
                this.tooltips.refreshButtons();
            }
        });
    }

    /** Each tower's price now on its tile's tag, red and the tile dimmed while it costs more than the cash. */
    private void showPrices() {
        for (int i = 0; i < this.buttons.length; i++) {
            int price = this.context.towers().priceOf(this.towerTypes.get(i));
            boolean affordable = this.context.economy().canPay(price);
            this.buttons[i].setFace(this.buttons[i].face().withDimmed(!affordable).withPrice(price));
        }
    }

    private void untoggleAll() {
        for (HudToggleButton button : this.buttons) {
            button.setSelected(false);
        }
    }

    /** Starts placing tower {@code i}, affordable or not: the shop sheet and the hover show it either way. */
    public void doPlace(int i) {
        this.untoggleAll();
        this.placing = OptionalInt.of(i);
        this.buttons[i].setSelected(true);
        this.onShowSheet.accept(TowerSheetText.shop(this.priced(i)));
        this.onStartPlacing.accept(this.towerTypes.get(i), this.towerRanges[i]);
    }

    /** The tower at the price the next copy costs now. */
    private TowerInspection priced(int i) {
        return this.shopTowers[i].withPrice(this.context.towers().priceOf(this.towerTypes.get(i)));
    }

    private void initComponents() {

        setLayout(new GridBagLayout());

        setBackground(Hud.BACKGROUND);
        setBorder(HudControls.panelBorder("Towers"));
        setForeground(Hud.FOREGROUND);
    }


}
