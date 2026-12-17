package td.ui.render;

/**
 * How a shell in flight stands to the eye: {@code heading} is its way on screen, {@code seen} how much of its length
 * shows, none where it flies along the eye's line, and {@code toward} how much it points at the eye there: 1 nose on,
 * -1 tail on.
 */
public record ShellAim(double heading, double seen, double toward) {
}
