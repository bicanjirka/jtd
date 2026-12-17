package td.ui.render;

import java.util.Optional;

/**
 * A Mortar's shell in flight, position already interpolated: {@code x, y} is its point on the ground, where its shadow
 * lies, and it is drawn {@code lift} pixels above it, as its {@code aim} has it. The shadow shrinks to {@code shadow}
 * of its size as the shell climbs, and is {@code shade} of its strength, 0 over the tower it left. {@code size} is a
 * multiple of the standard shell. A shell that carries a share of a payload shows a hint of the {@code carried} one.
 */
public record ShellDraw(LoadedShell kind, Optional<LoadedShell> carried, float x, float y, float lift, ShellAim aim,
                        float shadow, float shade, float size, FlightTrail trail) implements ProjectileDraw {
}
