package org.firstinspires.ftc.teamcode;

import org.firstinspires.ftc.teamcode.util.Spot;

/**
 * The settings we change by hand. The ones the tuners find are in Tuned.
 *
 * Distances are inches, angles are degrees with + = left, times are seconds, power is 0 to 1.
 */
public class Config {

    // ======================================== NAMES in the Driver Hub configuration

    public static final String FL = "FL";
    public static final String FR = "FR";
    public static final String BL = "BL";
    public static final String BR = "BR";
    public static final String INTAKE = "intake";
    public static final String SWEEPER = "transfer";
    public static final String FLYWHEEL = "shooter";
    public static final String SIZER = "sizer";
    public static final String TURRET_A = "turretServoA";
    public static final String TURRET_B = "turretServoB";
    public static final String WINCH_L = "winchL";
    public static final String WINCH_R = "winchR";
    public static final String PINPOINT = "odo";
    public static final String WEBCAM = "Webcam 1";

    // ======================================== CHECK THESE ON YOUR ROBOT

    // If pushing the stick right turns the turret left, flip this.
    public static final boolean TURRET_REVERSED = false;

    // If the two turret servos fight each other, flip ONE of these.
    public static final boolean SERVO_A_REVERSED = false;
    public static final boolean SERVO_B_REVERSED = false;

    // You can run the turret on just one servo by turning the other one off here.
    public static final boolean USE_SERVO_A = true;
    public static final boolean USE_SERVO_B = true;

    // true once the flower bar is built and both winches are in the configuration.
    public static final boolean USE_FLOWER_BAR = false;
    public static final boolean WINCH_L_REVERSED = false;
    public static final boolean WINCH_R_REVERSED = true;

    // Where the robot starts (for red): its back against our wall. See Spot for x, y and heading.
    public static final Spot START = new Spot(9, 60, 0);

    // How far out the CELL that's up has its opening: inches along the floor, from under the
    // middle of the HIVE to under the middle of the opening. 20 is a guess, measure a real one.
    public static final double CELL_OUT = 20;

    // The intake is jammed when its motor pulls more amps than this. 0 = don't check.
    public static final double INTAKE_JAM_AMPS = 8;

    // How long one ball takes to go through the shooter (for Auto).
    public static final double FEED_TIME_PER_BALL = 0.6;

    // Without an encoder wire on the flywheel: how long it needs to get up to speed.
    public static final double SPINUP_TIME = 1.0;

    // How steep the ball leaves, and how many inches the open CELL is above the shooter.
    // These don't have to be perfect, they only affect speeds in between the shots you tuned.
    public static final double SHOT_ANGLE = 60;
    public static final double GOAL_ABOVE_SHOOTER = 47;

    // ======================================== FINE THE WAY THEY ARE

    // ---------- Driving
    public static final double SLOW_SPEED = 0.4;         // holding L1, or flower bar down
    public static final double STICK_SOFTNESS = 0.6;     // 0 = plain, 1 = very gentle in the middle
    public static final boolean HEADING_HOLD = true;     // keeps facing the same way by itself
    public static final boolean HOLD_WHILE_SHOOTING = true;    // pushes back if someone bumps us

    // ---------- Intake and sweeper
    public static final double INTAKE_POWER = 1.0;
    public static final double INTAKE_KICK = 0.15;       // backwards at the end: spits out a 5th
    public static final double FEED_POWER = 0.6;
    public static final double UNJAM_POWER = -0.5;

    // ---------- Flywheel
    public static final double RPM_POLLEN = 3700;        // when we can't tell how far the goal is
    public static final double RPM_NECTAR = 4600;
    public static final double RPM_IDLE = 1800;          // between shots, so it's ready sooner
    public static final double RPM_TOLERANCE = 0.04;     // ready when it's within 4 %

    // ---------- Turret and aiming
    public static final double TURRET_LIMIT = 150;       // each way. These servos can't do more
    public static final double TURRET_SPEED = 150;       // fastest swing, degrees per second
    public static final double TURRET_ACCEL = 900;       // lower = softer start and stop
    public static final double TURRET_BACK = 1.64;       // this far behind the middle of the wheels
    public static final double AIM_OK = 2.0;             // within this of the goal's middle = shoot
    public static final double AIM_TRIM_STEP = 0.5;      // one D-pad press with auto-aim on
    public static final double HAND_AIM_STEP = 5;        // one D-pad press when aiming by hand
    public static final double EASY_REACH = 60;          // "face the goal" stops at this angle
    public static final double LEAD = 0;                 // 1 = can shoot while driving. 0 = off

    // ---------- Camera: where its lens is, from the turret axis
    public static final double CAM_FORWARD = 5.54;
    public static final double CAM_LEFT = -0.65;         // - = to the right

    // ---------- Flower bar
    public static final double WINCH_TIME = 1.0;         // up to down. Too fast = slack cord

    // ---------- Field
    public static final Spot HIVE = new Spot(60, 72, 0);    // about the middle of the red HIVE

    // ---------- Auto
    public static final int PRELOADS = 4;                // everyone starts with 4 pollen
    public static final int AUTO_TRIPS = 0;              // stays 0 until PICKUP is measured
    public static final double AUTO_SPEED = 0.8;         // 1 = as fast as it can
    public static final double PICKUP_SPEED = 0.35;      // while driving through balls
    public static final double BACKUP_POWER = 0.5;       // no odometry: just drive forward
    public static final double BACKUP_TIME = 0.6;
}
