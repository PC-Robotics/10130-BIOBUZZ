package org.firstinspires.ftc.teamcode.util;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

/**
 * A place on the field, and which way the robot faces there.
 *
 * Stand in the crowd: x is inches from the RED (left) wall, y is inches from the crowd's wall,
 * both to the middle of the 4 wheels. Heading 0 = facing the blue wall, 90 = facing away from
 * the crowd.
 */
public class Spot {
    private static final double FIELD = 144;

    public final double x;
    public final double y;
    public final double heading;

    public Spot(double x, double y, double heading) {
        this.x = x;
        this.y = y;
        this.heading = AngleUnit.normalizeDegrees(heading);
    }

    /** The same place for the other alliance. The field is the same when you turn it around. */
    public Spot turnedAround() {
        return new Spot(FIELD - x, FIELD - y, heading + 180);
    }

    /** Without all the decimals. */
    public Spot rounded() {
        return new Spot(Math.round(x * 10) / 10.0, Math.round(y * 10) / 10.0, Math.round(heading));
    }

    public double distanceTo(Spot other) {
        return Math.hypot(other.x - x, other.y - y);
    }

    @Override
    public String toString() {
        return String.format("x %.1f  y %.1f  heading %.0f", x, y, heading);
    }
}
