package td.ui.hud;

import td.wave.RoundDefinition;

import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import javax.swing.text.DocumentFilter;

/** Lets a field hold nothing or a sum of credits a level or a round may be set to: a key that would make it another is not taken. */
final class CreditsFilter extends DocumentFilter {

    @Override
    public void insertString(FilterBypass bypass, int offset, String text, AttributeSet look) throws BadLocationException {
        this.replace(bypass, offset, 0, text, look);
    }

    @Override
    public void replace(FilterBypass bypass, int offset, int length, String text, AttributeSet look) throws BadLocationException {
        Document document = bypass.getDocument();
        String typed = text == null ? "" : text;
        String whole = document.getText(0, offset) + typed + document.getText(offset + length, document.getLength() - offset - length);
        if (isAllowed(whole)) {
            super.replace(bypass, offset, length, typed, look);
        }
    }

    private static boolean isAllowed(String whole) {
        return whole.isEmpty() || (whole.matches("[0-9]{1,7}") && Integer.parseInt(whole) <= RoundDefinition.MOST_PAY);
    }
}
