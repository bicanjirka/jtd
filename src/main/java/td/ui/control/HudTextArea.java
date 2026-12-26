package td.ui.control;

import td.ui.paint.Hud;
import td.util.ThreadConfined;

import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.plaf.basic.BasicTextAreaUI;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.PlainDocument;

import java.awt.Graphics;
import java.awt.KeyboardFocusManager;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.Rectangle2D;
import java.io.Serial;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A {@link HudTextField} for one long line: it wraps on words and grows with them, and its text never holds a line break.
 * Enter does nothing until it is bound, and a break or a tab pasted in becomes a space.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class HudTextArea extends JTextArea implements GhostText {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final Pattern BREAKS = Pattern.compile("[\\r\\n\\t]+");
    /** How wide the mark of a fault at the very end of the text is. */
    private static final int END_MARK = 5;

    private String ghost = "";
    private transient Optional<Mark> mark = Optional.empty();

    /** The characters that are at fault. */
    private record Mark(int start, int end) {
    }

    public HudTextArea() {
        super(oneLine(), "", 0, 0);
        setUI(new BasicTextAreaUI());
        FieldLook.style(this);
        setLineWrap(true);
        setWrapStyleWord(true);
        // The basic delegate takes both keys from an area, to type tabs.
        setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, Set.of(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, 0)));
        setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS,
                Set.of(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, InputEvent.SHIFT_DOWN_MASK)));
        KeyBinder.bind(this, WHEN_FOCUSED, KeyEvent.VK_ENTER, () -> { });
    }

    private static PlainDocument oneLine() {
        PlainDocument document = new PlainDocument();
        document.setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass bypass, int offset, String text, AttributeSet look) throws BadLocationException {
                super.insertString(bypass, offset, unbroken(text), look);
            }

            @Override
            public void replace(FilterBypass bypass, int offset, int length, String text, AttributeSet look) throws BadLocationException {
                super.replace(bypass, offset, length, unbroken(text), look);
            }
        });
        return document;
    }

    private static String unbroken(String text) {
        return text == null ? "" : BREAKS.matcher(text).replaceAll(" ");
    }

    /** How tall it is at {@code width}, all its lines in view. */
    public int heightAt(int width) {
        // The look-and-feel wraps the text anew only where there is room for a line of it inside the border.
        int least = getInsets().top + getInsets().bottom + 1;
        if (getWidth() != width || getHeight() < least) {
            setSize(width, Math.max(least, getHeight()));
        }
        return getPreferredSize().height;
    }

    /** Underlines the characters from {@code start} to {@code end} as a problem; none of them marks the text's end. */
    public void markProblem(int start, int end) {
        this.mark = Optional.of(new Mark(start, end));
        repaint();
    }

    public void clearProblem() {
        this.mark = Optional.empty();
        repaint();
    }

    @Override
    public void setGhostText(String ghost) {
        if (!ghost.equals(this.ghost)) {
            this.ghost = ghost;
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        FieldLook.paintGround(g, this);
        super.paintComponent(g);
        FieldLook.paintGhost(g, this, this.ghost);
        this.mark.ifPresent(at -> this.paintMark(g, at));
    }

    private void paintMark(Graphics g, Mark at) {
        int length = getDocument().getLength();
        Rectangle2D from = FieldLook.placeOf(this, Math.min(at.start(), length));
        Rectangle2D to = FieldLook.placeOf(this, Math.min(at.end(), length));
        // A word too long for one line ends on another: its first line is marked to the edge.
        int right = to.getY() == from.getY() ? (int) to.getX() : getWidth() - getInsets().right;
        int left = (int) from.getX();
        g.setColor(Hud.SHORT);
        g.fillRect(left, (int) from.getMaxY() - 1, Math.max(END_MARK, right - left), 1);
    }
}
