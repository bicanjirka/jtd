package td.ui.control;

import td.ui.paint.Hud;
import td.util.ThreadConfined;

import javax.swing.JTextPane;
import javax.swing.text.DefaultCaret;
import javax.swing.text.Element;
import javax.swing.text.IconView;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledEditorKit;
import javax.swing.text.View;
import javax.swing.text.ViewFactory;

import java.io.Serial;

/** Text to read in the HUD look, with icons among its words: a line never ends between an icon and the word after it. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public class IconTextPane extends JTextPane {

    @Serial
    private static final long serialVersionUID = 1L;

    protected IconTextPane() {
        this.setEditorKit(new HeldIconKit());
        this.setEditable(false);
        this.setBackground(Hud.BACKGROUND);
        this.setForeground(Hud.FOREGROUND);
        this.setFont(Hud.BODY_FONT);
        this.setBorder(null);
        this.setFocusable(false);
        // Nothing types here, and a caret that followed text written over in place would scroll the pane to it.
        ((DefaultCaret) this.getCaret()).setUpdatePolicy(DefaultCaret.NEVER_UPDATE);
    }

    private static final class HeldIconKit extends StyledEditorKit {

        @Serial
        private static final long serialVersionUID = 1L;

        @Override
        public ViewFactory getViewFactory() {
            ViewFactory plain = super.getViewFactory();
            return element -> StyleConstants.IconElementName.equals(element.getName()) ? new HeldIconView(element)
                    : plain.create(element);
        }
    }

    private static final class HeldIconView extends IconView {

        private HeldIconView(Element element) {
            super(element);
        }

        @Override
        public int getBreakWeight(int axis, float at, float length) {
            return axis == View.X_AXIS ? View.BadBreakWeight : super.getBreakWeight(axis, at, length);
        }
    }
}
