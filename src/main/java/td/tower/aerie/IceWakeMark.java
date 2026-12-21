package td.tower.aerie;

import td.effect.IceKind;
import td.path.Vec2;

/** An Ice Wake round an enemy the Aerie holds frozen at {@code at}, in the {@code ice} that enemy wears. */
public record IceWakeMark(Vec2 at, IceKind ice) {
}
