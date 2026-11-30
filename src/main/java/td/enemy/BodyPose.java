package td.enemy;

/** How a body is posed as its movement says: which way it faces, and how large it is drawn. */
final class BodyPose {

    private final MovementBehavior movement;

    BodyPose(MovementBehavior movement) {
        this.movement = movement;
    }

    /** Which way it faces {@code ticksLived} live ticks after it spawned, standing where the path faces {@code pathFacing}. */
    double facingRadians(int ticksLived, double pathFacing) {
        return switch (this.movement) {
            case FixedMovement _, PulseMovement _ -> 0.0;
            case SwingMovement swing -> swing.angleAt(ticksLived);
            case PathDirectionalMovement _ -> pathFacing;
            case RotorMovement rotor -> (double) rotor.radiansPerTick() * ticksLived;
            case StrideMovement stride -> pathFacing + stride.angleAt(ticksLived);
        };
    }

    /** The size a body of {@code bodyScale} is drawn at: swollen if its movement pulses. */
    float drawScale(float bodyScale, int ticksLived) {
        return switch (this.movement) {
            case PulseMovement pulse -> bodyScale * pulse.scaleAt(ticksLived);
            case SwingMovement _, FixedMovement _, PathDirectionalMovement _, RotorMovement _, StrideMovement _ -> bodyScale;
        };
    }
}
