package org.firstinspires.ftc.teamcode;

import org.firstinspires.ftc.teamcode.util.Spot;

/**
 * The numbers the tuners find. They get saved on the robot, so you don't have to type them in.
 *
 * What's written here is just what the robot starts with before it's been tuned.
 * If you do change one by hand, yours gets used and the saved one is thrown out.
 */
public class Tuned {

    // ======================================== CJ Drive Tuner

    public static boolean FL_REVERSED = false;
    public static boolean FR_REVERSED = false;
    public static boolean BL_REVERSED = false;
    public static boolean BR_REVERSED = false;
    public static boolean FORWARD_POD_REVERSED = false;
    public static boolean SIDE_POD_REVERSED = false;

    // Where the odometry pods are, from the middle of the 4 wheels (these are from the CAD)
    public static double FORWARD_POD_LEFT = 1.89;
    public static double SIDE_POD_FRONT = -7.22;

    // ======================================== CJ Test

    public static boolean INTAKE_REVERSED = false;
    public static boolean SWEEPER_REVERSED = false;
    public static boolean FLYWHEEL_REVERSED = false;

    // Added to each turret servo's position, so that 0 degrees is straight ahead
    public static double SERVO_A_OFFSET = 0;
    public static double SERVO_B_OFFSET = 0;

    public static double SIZER_POLLEN = 0.30;
    public static double SIZER_NECTAR = 0.70;

    // Flower bar: winch positions when it's folded, and the turns of cord that let it down
    public static double WINCH_L_UP = 0.25;
    public static double WINCH_R_UP = 0.75;
    public static double WINCH_TURNS = 2.33;

    // Places for Auto, for red. Blue is worked out
    public static Spot SHOOT = new Spot(24, 60, 0);
    public static Spot PICKUP = new Spot(24, 20, 180);        // in front of the balls, facing them
    public static Spot PICKUP_END = new Spot(12, 20, 180);    // after driving through them
    public static Spot PARK = new Spot(10, 36, 0);

    // ======================================== CJ Flywheel Tuner

    public static double FLY_MAX_RPM = 6000;    // at full power with a 12.5 V battery
    public static double FLY_P = 0.001;         // extra power for every rpm it's too slow

    // ======================================== CJ Aim Tuner

    public static double CAM_TURN = 0;          // the camera points this far left of the turret
    public static double CAM_PITCH = 35;        // and looks up this much
    public static double TURRET_LAG = 0.08;     // the turret is this many seconds late
    public static double SERVO_RANGE = 300;     // how far the turret servos really turn
    public static double GOAL_HEIGHT = 0;       // inches from the lens up to the goal. 0 = unknown

    // ======================================== CJ Shot Tuner, and the D-pad in TeleOp

    // Flywheel speed for each distance: {inches to the goal, rpm}
    public static double[][] SHOTS_POLLEN = {{30, 3700}, {60, 3700}, {90, 3700}};
    public static double[][] SHOTS_NECTAR = {{30, 4600}, {60, 4600}, {90, 4600}};

    // Aim this much left (+) or right (-) of the goal
    public static double AIM_TRIM_RED = 0;
    public static double AIM_TRIM_BLUE = 0;

    // ======================================== CJ Auto Maker and CJ Pit Check

    public static double[][] ROUTE = {};        // the Auto you recorded (see Step). Empty = none

    // Of each motor. 0 = not learned yet
    public static double[] NORMAL_AMPS = {0, 0, 0, 0, 0, 0, 0};

    // ======================================== Pedro's Foresight tuner

    // Until this is true the robot only drives itself at half speed
    public static boolean PEDRO_TUNED = false;

    // "SQ" numbers are multiplied by the speed squared
    public static double FORWARD_TOP_SPEED = 69.6;
    public static double SIDE_TOP_SPEED = 58.0;
    public static double FORWARD_COAST = 34.7;
    public static double SIDE_COAST = 32.9;
    public static double TURN_P = 3.4;
    public static double TURN_BRAKE = 0.117;
    public static double TURN_BRAKE_SQ = 0.0037;
    public static double FORWARD_BRAKE = 0.116;
    public static double FORWARD_BRAKE_SQ = 0.00038;
    public static double SIDE_BRAKE = 0.120;
    public static double SIDE_BRAKE_SQ = 0.00036;
    public static double FORWARD_P_FAR = 0.25;
    public static double FORWARD_P_CLOSE = 0.092;
    public static double SIDE_P_FAR = 0.30;
    public static double SIDE_P_CLOSE = 0.11;
    public static double COAST_POWER = 0.0149;
    public static double BRAKE_POWER = 0.0127;

    // Worked out from the numbers above, for driving with the sticks
    public static double HEADING_P = 0.012;     // turn power for every degree it's off
    public static double HEADING_D = 0.001;     // less power the faster it already turns
    public static double STRAFE_FIX = 1.1;      // mecanum wheels are slower sideways
}
