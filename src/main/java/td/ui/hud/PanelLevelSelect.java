package td.ui.hud;

import td.board.LivingGround;
import td.level.LevelDefinition;
import td.ui.control.HudButton;
import td.ui.menu.MenuBackdrop;
import td.ui.menu.MenuLeave;
import td.ui.menu.MenuScenes;
import td.ui.menu.TitleArt;
import td.ui.paint.Hud;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;

import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.Serial;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/**
 * The level-select screen: one card per level with a path preview and its waves, credits and lives, the first nine
 * with a digit key on a chip, each a window on the level's place, which moves and spreads over the screen while the
 * pointer is on the card. Clicking a card or pressing its digit only calls the callback; loading the level is the
 * caller's job.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public class PanelLevelSelect extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String NAME = "TOWER DEFENSE";
    private static final int MARGIN = 36;
    private static final int GAP = 28;
    private static final int HEADER_HEIGHT = 138;
    /** Round the strip a problem stands on, and between its edge and the words. */
    private static final int STRIP_GAP = 10;
    private static final int STRIP_INSET = 8;
    private static final int TITLE_TOP = 40;
    private static final int TITLE_TALL = 50;
    private static final int KEYED_CARDS = 9;
    private static final int CARDS_PER_ROW = 3;
    private static final int FRAME_MILLIS = 16;
    /** A frame that comes later than this moves the scene no further, so a hitch never shows as a jump. */
    private static final double LONGEST_STEP = 0.15;

    private final List<LevelDefinition> levels;
    private final transient Consumer<LevelDefinition> onLevelSelected;
    private final transient MenuBackdrop backdrop;
    private final transient TitleArt title = new TitleArt(NAME);
    /** The title is painted behind it. */
    private final JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, MARGIN));
    private final JPanel cards;
    private final HudButton gear = new HudButton("");
    private final JTextArea problem = LevelCard.wrappingText("", Hud.BODY_FONT, Hud.SHORT);
    private final Timer frames = new Timer(FRAME_MILLIS, _ -> this.showNextFrame());
    private transient Runnable onSettings = () -> {
    };
    private transient Consumer<List<LivingGround>> onPlacesMoved = _ -> {
    };
    private long frameAt;

    public PanelLevelSelect(List<LevelDefinition> levels, Consumer<LevelDefinition> onLevelSelected) {
        this.levels = List.copyOf(levels);
        this.onLevelSelected = onLevelSelected;
        this.backdrop = MenuScenes.backdropOf(levels.stream().map(level -> level.ground().motif()).toList());
        this.setLayout(new BorderLayout(0, STRIP_GAP));
        this.setBackground(Hud.BACKGROUND);

        this.header.setOpaque(false);
        this.header.setPreferredSize(new Dimension(0, HEADER_HEIGHT - STRIP_GAP));
        SideIcons.put(this.gear, this.gear.face(), SideIcons::paintGear);
        this.gear.setPreferredSize(SideBar.BUTTON);
        this.gear.addActionListener(_ -> this.onSettings.run());
        this.header.add(this.gear);
        this.add(this.header, BorderLayout.NORTH);

        this.cards = new JPanel(new GridLayout(0, Math.clamp(levels.size(), 1, CARDS_PER_ROW), GAP, GAP));
        this.cards.setOpaque(false);
        for (int i = 0; i < levels.size(); i++) {
            this.cards.add(this.buildCard(levels.get(i), i));
        }
        this.add(this.cards, BorderLayout.CENTER);

        this.problem.setBorder(new EmptyBorder(STRIP_INSET, STRIP_INSET, STRIP_INSET, STRIP_INSET));
        this.problem.setCursor(Cursor.getDefaultCursor());
        this.problem.setBackground(Hud.BACKGROUND);
        this.problem.setOpaque(true);
        this.add(this.problem, BorderLayout.SOUTH);
        this.showProblem("");

        this.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                PanelLevelSelect.this.tellPlaces();
            }

            @Override
            public void componentHidden(ComponentEvent e) {
                PanelLevelSelect.this.frames.stop();
                PanelLevelSelect.this.backdrop.clear();
            }
        });
    }

    /** Where the settings open: under the gear. */
    PopupPanel.Spot settingsSpot() {
        return new PopupPanel.Spot(this.gear, new Point(0, this.gear.getHeight() + STRIP_GAP));
    }

    /** Called when the settings are to open, or to close. */
    void onSettings(Runnable listener) {
        this.onSettings = listener;
    }

    /** @param settingsOpen whether the settings are open: the gear then needs no word on what it opens */
    void setTooltips(TooltipLayer tooltips, BooleanSupplier settingsOpen) {
        tooltips.watchButton(this.gear, () -> settingsOpen.getAsBoolean() ? Optional.empty()
                : Optional.of(NamedTooltip.of("Settings", "The sound, and what the board shows.")));
    }

    /**
     * Shows {@code text}, why a level could not start or what of it was lost, on a dark strip below the cards; nothing if it is
     * empty. The strip takes the margin there first, so the cards give up little.
     */
    public void showProblem(String text) {
        this.problem.setText(text);
        this.problem.setVisible(!text.isEmpty());
        this.setBorder(new EmptyBorder(0, MARGIN, text.isEmpty() ? MARGIN : STRIP_GAP, MARGIN));
        this.revalidate();
    }

    @Override
    protected void paintComponent(Graphics g) {
        List<Rectangle> places = Arrays.stream(this.cards.getComponents())
                .map(card -> SwingUtilities.convertRectangle(this.cards, card.getBounds(), this)).toList();
        this.backdrop.paint((Graphics2D) g, this.getWidth(), this.getHeight(), places);
        this.paintTitle((Graphics2D) g);
    }

    /** The colour of the cards the pointer lights, each by how far it is lit, so one gives way to the next smoothly. */
    private Color light() {
        double all = Math.max(1e-6, this.litShares());
        double red = 0;
        double green = 0;
        double blue = 0;
        for (int i = 0; i < this.levels.size(); i++) {
            Color accent = Hud.colorOf(this.levels.get(i).cardColor());
            double share = this.backdrop.litShare(i) / all;
            red += accent.getRed() * share;
            green += accent.getGreen() * share;
            blue += accent.getBlue() * share;
        }
        return new Color(Math.min(255, (int) red), Math.min(255, (int) green), Math.min(255, (int) blue));
    }

    private double litShares() {
        return IntStream.range(0, this.levels.size()).mapToDouble(this.backdrop::litShare).sum();
    }

    /** Handed the places of all cards at once, and after each frame in which one of them moved. */
    public void onPlacesMoved(Consumer<List<LivingGround>> listener) {
        this.onPlacesMoved = listener;
        this.tellPlaces();
    }

    private void tellPlaces() {
        this.onPlacesMoved.accept(IntStream.range(0, this.levels.size()).mapToObj(i -> new LivingGround(this.levels.get(i).ground().motif(),
                this.backdrop.isAwake(i), this.backdrop.beatsOf(i))).toList());
    }

    /** The way out of this menu into {@code level}, from how it looks now; none where it shows no cards. */
    Optional<MenuLeave> leaveFor(LevelDefinition level) {
        if (!this.isShowing()) {
            return Optional.empty();
        }
        return this.backdrop.leaveInto(this.levels.indexOf(level), (g, card) -> this.cards.getComponent(card).paint(g), this::paintAboveCards);
    }

    private void paintAboveCards(Graphics2D g) {
        this.paintTitle(g);
        g.translate(this.header.getX(), this.header.getY());
        this.header.paint(g);
    }

    private void paintTitle(Graphics2D g) {
        this.title.paint(g, this.getWidth() / 2.0, TITLE_TOP, TITLE_TALL, this.light(), Math.min(1, this.litShares()));
    }

    /** The pointer is on card {@code card}, or on none: its scene spreads over the menu and moves. */
    void point(OptionalInt card) {
        this.backdrop.point(card);
        if (!this.frames.isRunning()) {
            this.frameAt = System.nanoTime();
            this.frames.start();
        }
    }

    private void showNextFrame() {
        if (!this.isShowing()) {
            // One frame may still be due after the menu went, and the level is to be heard by then.
            return;
        }
        long now = System.nanoTime();
        this.backdrop.advance(Math.min(LONGEST_STEP, (now - this.frameAt) / 1e9));
        this.frameAt = now;
        this.repaint();
        this.tellPlaces();
        if (this.backdrop.isStill()) {
            this.frames.stop();
        }
    }

    /**
     * Starts the level whose card shows {@code key}, as a click on it would.
     *
     * @return whether a card has that key
     */
    public boolean startByKey(char key) {
        int index = key - '1';
        if (index < 0 || index >= Math.min(KEYED_CARDS, this.levels.size())) {
            return false;
        }
        this.onLevelSelected.accept(this.levels.get(index));
        return true;
    }

    private LevelCard buildCard(LevelDefinition level, int index) {
        return new LevelCard(level, index < KEYED_CARDS ? String.valueOf(index + 1) : "", () -> this.backdrop.litShare(index),
                on -> this.point(on ? OptionalInt.of(index) : OptionalInt.empty()), () -> this.onLevelSelected.accept(level));
    }
}
