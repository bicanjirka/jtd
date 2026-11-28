package td.enemy;

import td.util.ThreadConfined;

/** How one mob's body is posed as its movement says: which way it faces, and how large it is drawn. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class BodyPose {

    private final MovementBehavior movement;

    private double rotorRadians;

    BodyPose(MovementBehavior movement) {
        this.movement = movement;
    }

    /** A live tick: a rotor turns by its rate; every other pose follows the clock or the path. */
    void turn() {
        switch (this.movement) {
            case RotorMovement rotor -> this.rotorRadians += rotor.radiansPerTick();
            case FixedMovement _, PathDirectionalMovement _, PulseMovement _, SwingMovement _, StrideMovement _ -> {
            }
        }
    }

    /** Which way it faces {@code ticksLived} live ticks after it spawned, standing where the path faces {@code pathFacing}. */
    double facingRadians(int ticksLived, double pathFacing) {
        return switch (this.movement) {
            case FixedMovement _, PulseMovement _ -> 0.0;
            case SwingMovement swing -> swing.angleAt(ticksLived);
            case PathDirectionalMovement _ -> pathFacing;
            case RotorMovement _ -> this.rotorRadians;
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
