package td.ui.render;

/** A term as a group of a sheet shows it: its face, its title beside it (dimmed while the face is faded), and the tooltip both open. */
public record TitledIcon(SheetIcon icon, String title) {
}
