package td.ui.control;

import javax.swing.text.Element;
import javax.swing.text.IconView;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledEditorKit;
import javax.swing.text.View;
import javax.swing.text.ViewFactory;

import java.io.Serial;

/** Lays out text with icons among its words so that no line ends between an icon and the word after it. */
public final class HeldIconKit extends StyledEditorKit {

    @Serial
    private static final long serialVersionUID = 1L;

    @Override
    public ViewFactory getViewFactory() {
        ViewFactory plain = super.getViewFactory();
        return element -> StyleConstants.IconElementName.equals(element.getName()) ? new HeldIconView(element)
                : plain.create(element);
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
