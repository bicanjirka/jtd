package td.ui.hud;

import td.dev.DevControls;
import td.dev.WaveSheet;
import td.ui.control.HudScroll;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;
import td.world.GameWorld;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.io.Serial;

/**
 * The round opened: its fields or, while it is the one out, how it goes. Both take the same room, so nothing round them
 * moves as a round is sent and as it ends.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class RoundPane extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final int GAP = 6;
    private static final String FIELDS = "fields";
    private static final String LIVE = "live";

    private final CardLayout cards = new CardLayout();
    private final transient RoundEditor editor;
    private final LiveRoundView live = new LiveRoundView();
    private boolean isLive;

    /** @param width how wide a lane is; the bar that scrolls the lanes stands right of that */
    RoundPane(int width, RoundEditor.Acts acts) {
        this.setLayout(this.cards);
        this.setOpaque(false);
        this.editor = new RoundEditor(width, acts);
        JPanel fields = card();
        JPanel head = card();
        head.setBorder(new EmptyBorder(0, 0, GAP, HudScroll.BAR_WIDTH));
        head.add(this.editor.head(), BorderLayout.CENTER);
        fields.add(head, BorderLayout.NORTH);
        fields.add(this.editor.lanes(), BorderLayout.CENTER);
        JPanel round = card();
        round.setBorder(new EmptyBorder(0, 0, 0, HudScroll.BAR_WIDTH));
        round.add(this.live, BorderLayout.CENTER);
        this.add(fields, FIELDS);
        this.add(round, LIVE);
    }

    private static JPanel card() {
        JPanel card = new JPanel(new BorderLayout());
        card.setOpaque(false);
        return card;
    }

    void setGameWorld(GameWorld world, DevControls controls) {
        this.editor.setGameWorld(world, controls);
        this.live.setGameWorld(world);
    }

    void setTooltips(TooltipLayer tooltips) {
        this.editor.setTooltips(tooltips);
        tooltips.watchSpots(this.live, this.live::spotAt);
    }

    /** Another level: whatever its round says is news. */
    void forget() {
        this.editor.forget();
    }

    /** @param locked whether nothing can be edited now */
    void show(WaveSheet sheet, boolean locked) {
        this.editor.show(sheet, locked);
        this.live.show(sheet);
        boolean now = sheet.openLive().isPresent();
        if (now != this.isLive) {
            this.isLive = now;
            this.cards.show(this, now ? LIVE : FIELDS);
        }
    }
}
