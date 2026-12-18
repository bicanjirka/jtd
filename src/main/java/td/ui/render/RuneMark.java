package td.ui.render;

/**
 * How far an enemy's Toll has gone toward a rune's next strike: {@code filled} of the strike's {@code parts}.
 */
public record RuneMark(int parts, int filled) {
}
