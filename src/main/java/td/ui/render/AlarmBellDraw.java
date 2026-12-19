package td.ui.render;

/**
 * The bell by an Aerie whose Alarm sounds, in the colour of the Aerie's {@code look}, {@code height} pixels tall, centred
 * on ({@code x}, {@code y}).
 */
public record AlarmBellDraw(TowerLook look, float x, float y, float height) implements TowerEffectDraw {
}
