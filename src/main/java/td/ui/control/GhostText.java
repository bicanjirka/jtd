package td.ui.control;

/** A text field that can show what the word being typed might become. */
public interface GhostText {

    /** Muted text drawn after the caret, which Tab can accept; empty for none. */
    void setGhostText(String ghost);
}
