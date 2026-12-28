package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.hardware.Gamepad;

/**
 * All the buttons on both PS5 controllers. If you move something to a different button, change
 * the list below too, since that's what the Driver Hub shows before the match.
 *
 * hold...  = true the whole time it's held.
 * press... = true once for every press. Ask each of them only once per loop.
 */
public class Controls {

    public static final String[] LIST = {
            "DRIVER",
            "sticks: drive, turn.   L1: slow",
            "R2: intake.   L2: spit out.   R1: sweeper",
            "TRIANGLE (hold): drive to the shooting spot.   SQUARE: save this as the spot",
            "D-PAD DOWN (hold): go park.   D-PAD LEFT / RIGHT: turn to the next side",
            "CIRCLE (hold): face the goal.   CROSS: flower bar",
            "OPTIONS: field / robot-centric.   SHARE: \"I'm facing away from us\"",
            "SHARE + D-PAD UP: \"I'm at the start spot\"",
            "",
            "OPERATOR",
            "R2 (hold): shoot.   L2: unjam.   L1: feed anyway",
            "R1: pollen / nectar.   SQUARE: auto-aim.   TOUCHPAD: other CELL",
            "D-PAD: up / down = speed, left / right = aim.   SHARE: keep those",
            "right stick: aim by hand.   CIRCLE: turret to the middle",
            "TRIANGLE: hand aim by field / robot directions",
            "CROSS: flywheel stays on.   OPTIONS: idle spin on / off",
    };

    private final Gamepad driver;
    private final Gamepad operator;

    public Controls(Gamepad driver, Gamepad operator) {
        this.driver = driver;
        this.operator = operator;
    }

    // ======================================== DRIVER: moving

    public double forward()            { return -driver.left_stick_y * softness(leftStickPush()); }
    public double right()              { return driver.left_stick_x * softness(leftStickPush()); }
    public double turn()               { return driver.right_stick_x * softness(turnStickPush()); }
    public boolean holdSlow()          { return driver.left_bumper; }
    public boolean pressFieldCentric() { return driver.optionsWasPressed(); }

    /** Nobody is touching the driver's sticks. */
    public boolean sticksLetGo() {
        return leftStickPush() < 0.05 && turnStickPush() < 0.05;
    }

    // ======================================== DRIVER: the robot drives itself

    public boolean holdGoToSpot()      { return driver.triangle; }
    public boolean holdGoPark()        { return driver.dpad_down; }
    public boolean holdFaceGoal()      { return driver.circle; }
    public boolean pressTurnLeft()     { return driver.dpadLeftWasPressed(); }
    public boolean pressTurnRight()    { return driver.dpadRightWasPressed(); }
    public boolean pressSaveSpot()     { return driver.squareWasPressed(); }

    // ======================================== DRIVER: telling the robot where it is

    /** "The robot is facing straight away from us." */
    public boolean pressResetHeading() { return driver.shareWasPressed(); }

    /** "The robot is exactly at the start spot." */
    public boolean pressAtStart()      { return driver.dpadUpWasPressed() && driver.share; }

    // ======================================== DRIVER: balls

    public boolean holdIntake()        { return driver.right_trigger > 0.2; }
    public boolean holdOuttake()       { return driver.left_trigger > 0.2; }
    public boolean holdSweeper()       { return driver.right_bumper; }
    public boolean pressFlowerBar()    { return driver.crossWasPressed(); }

    // ======================================== OPERATOR: shooting

    public boolean holdShoot()         { return operator.right_trigger > 0.5; }
    public boolean holdFeedAnyway()    { return operator.left_bumper; }
    public boolean holdUnjam()         { return operator.left_trigger > 0.2; }
    public boolean pressSizer()        { return operator.rightBumperWasPressed(); }
    public boolean pressFlywheel()     { return operator.crossWasPressed(); }
    public boolean pressIdleSpin()     { return operator.optionsWasPressed(); }

    // ======================================== OPERATOR: aiming

    public boolean pressAutoAim()      { return operator.squareWasPressed(); }
    public boolean pressOtherCell()    { return operator.touchpadWasPressed(); }
    public boolean pressAimMode()      { return operator.triangleWasPressed(); }
    public boolean holdTurretMiddle()  { return operator.circle; }

    public boolean aimStickPushed() {
        return Math.hypot(operator.right_stick_x, operator.right_stick_y) > 0.5;
    }

    /** Where the aim stick points: 0 = up, + = left. */
    public double aimStickAngle() {
        return Math.toDegrees(Math.atan2(-operator.right_stick_x, -operator.right_stick_y));
    }

    // ======================================== OPERATOR: small corrections

    public boolean pressFaster()       { return operator.dpadUpWasPressed(); }
    public boolean pressSlower()       { return operator.dpadDownWasPressed(); }
    public boolean pressAimLeft()      { return operator.dpadLeftWasPressed(); }
    public boolean pressAimRight()     { return operator.dpadRightWasPressed(); }
    public boolean pressKeepTrims()    { return operator.shareWasPressed(); }

    // ======================================== BEFORE START

    public boolean holdRed()           { return driver.circle; }
    public boolean holdBlue()          { return driver.cross; }

    /** Forgets anything that was pressed before START. */
    public void forgetPresses() {
        driver.resetEdgeDetection();
        operator.resetEdgeDetection();
    }

    // ======================================== BUZZES AND LIGHTS

    public void buzzDriver(int ms)       { driver.rumble(ms); }
    public void buzzOperator(int ms)     { operator.rumble(ms); }
    public void buzzDriverTimes(int n)   { driver.rumbleBlips(n); }
    public void buzzOperatorTimes(int n) { operator.rumbleBlips(n); }

    public void light(double red, double green, double blue) {
        driver.setLedColor(red, green, blue, Gamepad.LED_DURATION_CONTINUOUS);
        operator.setLedColor(red, green, blue, Gamepad.LED_DURATION_CONTINUOUS);
    }

    // ======================================== helpers

    private double leftStickPush() {
        return Math.hypot(driver.left_stick_x, driver.left_stick_y);
    }

    private double turnStickPush() {
        return Math.abs(driver.right_stick_x);
    }

    /** Softens small pushes so it's easier to be precise. A full push is still full speed. */
    private static double softness(double push) {
        double p = Math.min(1, push);
        return 1 - Config.STICK_SOFTNESS * (1 - p * p);
    }
}
