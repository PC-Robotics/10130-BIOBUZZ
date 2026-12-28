package org.firstinspires.ftc.teamcode.subsystems;

import org.firstinspires.ftc.teamcode.Config;

import java.util.Arrays;
import java.util.TreeMap;

/** Flywheel speeds for every distance. Each row is {inches to the goal, rpm}, nearest first. */
public class ShotTable {
    private static final double GRAVITY = 386;    // inches per second, per second

    /** The speed for this distance. In between two rows it blends, past the ends it stays flat. */
    public static double lookUp(double[][] table, double inches) {
        double[] before = table[0];
        for (double[] row : table) {
            if (inches <= row[0]) {
                double gap = Math.max(row[0] - before[0], 0.001);
                double part = Math.max(0, inches - before[0]) / gap;
                return before[1] + part * (row[1] - before[1]);
            }
            before = row;
        }
        return before[1];
    }//

    /**
     * Builds the whole table from a few shots that went in. Even one is enough to start.
     * It fills the gaps with the path of a thrown ball, scaled to match your shots exactly.
     */
    public static double[][] fromShots(double[][] shots) {
        double[][] sorted = shots.clone();
        Arrays.sort(sorted, (a, b) -> Double.compare(a[0], b[0]));

        // How much rpm each shot needed, compared to the formula
        double[][] scale = new double[sorted.length][];
        for (int i = 0; i < sorted.length; i++) {
            double inches = sorted[i][0];
            scale[i] = new double[]{inches, sorted[i][1] / throwSpeed(inches)};
        }

        TreeMap<Double, double[]> table = new TreeMap<>();    // keeps itself sorted by distance
        for (double inches = 30; inches <= 120; inches += 10) {
            double rpm = lookUp(scale, inches) * throwSpeed(inches);
            table.put(inches, new double[]{inches, Math.round(rpm)});
        }
        for (double[] shot : sorted) table.put(shot[0], shot);    // your own shots always win
        return table.values().toArray(new double[0][]);
    }

    /**
     * How fast you have to throw a ball so it comes down in a goal this far away.
     * We only use its shape, so gravity and units don't matter.
     */
    private static double throwSpeed(double inches) {
        double angle = Math.toRadians(Config.SHOT_ANGLE);
        // Any closer than this and more speed won't help
        double closest = 1.4 * Config.GOAL_ABOVE_SHOOTER / Math.tan(angle);
        double d = Math.max(inches, closest);
        return d / Math.cos(angle) / Math.sqrt(d * Math.tan(angle) - Config.GOAL_ABOVE_SHOOTER);
    }

    /** How many seconds the ball is in the air. */
    public static double flightTime(double inches) {
        // How far gravity pulls it down, away from a straight line
        double straight = inches * Math.tan(Math.toRadians(Config.SHOT_ANGLE));
        double drop = Math.max(0, straight - Config.GOAL_ABOVE_SHOOTER);
        return Math.sqrt(2 * drop / GRAVITY);
    }
}
