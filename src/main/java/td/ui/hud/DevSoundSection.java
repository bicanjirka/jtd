package td.ui.hud;

import td.ui.control.HudButton;
import td.ui.control.HudControls;
import td.ui.control.PaintedIcon;
import td.ui.paint.Hud;
import td.util.ThreadConfined;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyEvent;
import java.io.Serial;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

import static td.ui.hud.DevParts.button;
import static td.ui.hud.DevParts.gap;
import static td.ui.hud.DevParts.label;
import static td.ui.hud.DevParts.row;
import static td.ui.hud.DevShortcuts.altShift;

/**
 * The dev panel's Sound row: any sound asked for by its name, the sounds' files read again, and what was heard last or
 * held back, and why.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DevSoundSection {

    /** Names say enough, so a choice's icon is nothing. */
    private static final RowLook PLAIN = new RowLook(new PaintedIcon(0, 0, _ -> {
    }), Hud.FOREGROUND, Hud.FOREGROUND);
    private static final String LATE = "Late blocks ";

    private final ChoiceButton<String> name;
    private final JLabel late = label(LATE + "00000");
    private final HeardList heard = new HeardList();
    private final JComponent component = new JPanel(new BorderLayout());

    private HeardSound.Source heardSource = DevSoundSection::nothingHeard;
    private IntSupplier lateSource = () -> 0;
    private Consumer<String> onPlay = _ -> {
    };
    private Runnable onReload = () -> {
    };
    private Consumer<Boolean> onWatch = _ -> {
    };

    /** {@code show} has the row show, which each of its keys does first: a control is pressed only in sight. */
    DevSoundSection(DevShortcuts shortcuts, Consumer<String> status, Runnable show) {
        this.name = new ChoiceButton<>(choices(List.of("")), "", shortcuts::releaseFocus);
        HudButton play = button("Play", () -> this.onPlay.accept(this.name.chosen()));
        HudButton reload = button("Reload", () -> {
            this.onReload.run();
            status.accept("Reading every sound loaded so far from its files again");
        });
        // Sized for more than will come, so the row stays put as the digits change.
        this.late.setPreferredSize(this.late.getPreferredSize());
        this.component.setOpaque(false);
        this.component.add(row(this.name.component(), play, gap(), reload, gap(), this.late), BorderLayout.NORTH);
        this.component.add(this.heard, BorderLayout.CENTER);
        this.component.addHierarchyListener(evt -> {
            if ((evt.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                this.onWatch.accept(this.component.isShowing());
            }
        });

        shortcuts.openFirst("Sound", show);
        shortcuts.bind("Sound", altShift(KeyEvent.VK_V), "choose a sound", this.name);
        shortcuts.bind("Sound", altShift(KeyEvent.VK_P), "play it", play);
        shortcuts.bind("Sound", altShift(KeyEvent.VK_L), "read the sounds' files again", reload);
    }

    private static Choices<String> choices(List<String> names) {
        return new Choices<>(names, Comparator.naturalOrder(), name -> name, _ -> "", _ -> PLAIN);
    }

    JComponent component() {
        return this.component;
    }

    /**
     * What the row offers and shows.
     *
     * @param names the sounds to choose from
     * @param last  who knows the last sounds
     * @param late  how many blocks of sound came too late
     */
    void setSounds(List<String> names, HeardSound.Source last, IntSupplier late) {
        this.name.offer(choices(names), names.getFirst());
        this.heardSource = last;
        this.lateSource = late;
    }

    /** Called with the name of a sound to play. */
    void onPlay(Consumer<String> listener) {
        this.onPlay = listener;
    }

    void onReload(Runnable listener) {
        this.onReload = listener;
    }

    /** Called with whether the row shows, as it comes and goes. */
    void onWatch(Consumer<Boolean> listener) {
        this.onWatch = listener;
    }

    /** Whether the list this row opened has the keyboard focus. */
    boolean holdsFocus() {
        return this.name.holdsFocus();
    }

    /** What is known where nobody has said who knows. */
    private static <T> List<T> nothingHeard(int most, BiFunction<String, String, T> as) {
        return List.of();
    }

    /** Shows what was heard since the last render pulse, while the row itself shows. */
    void refresh() {
        if (!this.component.isShowing()) {
            return;
        }
        this.late.setText(LATE + this.lateSource.getAsInt());
        this.heard.show(this.heardSource.last(HeardList.SHOWN, HeardSound::new));
    }

    /** The last sounds, down one column after the other. Painted, since labels would lay the window out at each sound. */
    private static final class HeardList extends JComponent {

        @Serial
        private static final long serialVersionUID = 1L;

        private static final int COLUMNS = 3;
        private static final int LINES = 4;
        private static final int SHOWN = COLUMNS * LINES;
        private static final int INSET = 4;
        private static final int NAME_GAP = 6;
        private static final int COLUMN_GAP = 12;

        private List<HeardSound> sounds = List.of();

        private HeardList() {
            this.setFont(Hud.CAPTION_FONT);
            this.setPreferredSize(new Dimension(1, LINES * this.lineHeight() + INSET));
            this.setMinimumSize(this.getPreferredSize());
        }

        private int lineHeight() {
            return this.getFontMetrics(this.getFont()).getHeight();
        }

        private void show(List<HeardSound> latest) {
            if (!latest.equals(this.sounds)) {
                this.sounds = latest;
                this.repaint();
            }
        }

        /** What came of a sound is written whole; a long name gives way to it. */
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(this.getFont());
            FontMetrics metrics = g2.getFontMetrics();
            int width = (this.getWidth() - INSET) / COLUMNS;
            for (int i = 0; i < this.sounds.size(); i++) {
                HeardSound sound = this.sounds.get(i);
                int x = INSET + i / LINES * width;
                int baseline = i % LINES * this.lineHeight() + metrics.getAscent();
                int room = width - metrics.stringWidth(sound.outcome()) - NAME_GAP - COLUMN_GAP;
                String name = HudControls.fitted(sound.name(), room, metrics);
                g2.setColor(Hud.FOREGROUND);
                g2.drawString(name, x, baseline);
                g2.setColor(DevParts.MUTED);
                g2.drawString(sound.outcome(), x + metrics.stringWidth(name) + NAME_GAP, baseline);
            }
            g2.dispose();
        }
    }
}
