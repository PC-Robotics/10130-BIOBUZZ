package org.firstinspires.ftc.teamcode.tuning;

import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Tuned;
import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.util.Motors;

/**
 * Finds out everything about the wheels and the odometry, in about 40 seconds:
 * which motors run backwards, which pods count backwards, and exactly where the pods are.
 *
 * Robot on the FLOOR, 4 ft of space all round, hands off. START, then hold R1 until it's done.
 * The Pinpoint has to lie flat with its sticker up. Run it again if you move a pod or a wire.
 */
@TeleOp(name = "CJ Drive Tuner", group = "CJ Tune")
public class CJDriveTuner extends HoldToRunTuner {
    private static final double TICKS_PER_INCH = 19.89436789 * 25.4;    // goBILDA 4-bar pod
    private static final double SPIN_POWER = 0.35;

    private DcMotorEx fl, fr, bl, br;
    private GoBildaPinpointDriver pinpoint;

    private double turned = 0;    // degrees since the start, + = left. Keeps counting past 360
    private double lastHeading = 0;

    @Override
    protected String setUp() {
        fl = Motors.get(hardwareMap, Config.FL, false);
        fr = Motors.get(hardwareMap, Config.FR, false);
        bl = Motors.get(hardwareMap, Config.BL, false);
        br = Motors.get(hardwareMap, Config.BR, false);

        pinpoint = hardwareMap.get(GoBildaPinpointDriver.class, Config.PINPOINT);
        pinpoint.setEncoderDirections(Constants.podDirection(false), Constants.podDirection(false));
        pinpoint.recalibrateIMU();    // the robot has to stand still for this
        return "DRIVE TUNER: the robot moves by itself, up to 3 ft.\n"
                + "On the floor, 4 ft of space all round, hands off.";
    }

    @Override
    protected void tune() {
        lastHeading = pinpoint.getHeading(AngleUnit.DEGREES);
        findWheelDirections();
        findPodDirections();
        findPodPlaces();
        checkIt();
    }

    // ======================================== 1. the wheels

    /**
     * Runs one wheel at a time. We can trust the gyro's direction, so whichever way the robot
     * turns tells us which way that wheel really pushed.
     */
    private void findWheelDirections() {
        setZeroPower(DcMotor.ZeroPowerBehavior.FLOAT);    // the other three roll along
        Tuned.FL_REVERSED = isBackwards(fl, Config.FL, true);
        Tuned.FR_REVERSED = isBackwards(fr, Config.FR, false);
        Tuned.BL_REVERSED = isBackwards(bl, Config.BL, true);
        Tuned.BR_REVERSED = isBackwards(br, Config.BR, false);
        setZeroPower(DcMotor.ZeroPowerBehavior.BRAKE);
    }

    private boolean isBackwards(DcMotorEx wheel, String name, boolean onTheLeft) {
        String message = "Wheel " + name;
        double turn = 0;
        // Push a little harder every time, until the robot clearly turns
        for (double power = 0.4; power < 1.1 && Math.abs(turn) < 4; power += 0.2) {
            double before = turned;
            wheel.setPower(power);
            runFor(0.4, message);
            turn = turned - before;
            wheel.setPower(-power);    // and back again
            runFor(0.4, message);
            wheel.setPower(0);
            runFor(0.3, message);
        }
        stopIf(Math.abs(turn) < 4,
                name + " doesn't move the robot. Check its power wire and its port.");

        // A wheel on the left that goes forward turns the robot to the right
        boolean turnsLeft = turn > 0;
        boolean backwards = turnsLeft == onTheLeft;
        wheel.setDirection(Motors.direction(backwards));
        results += name + (backwards ? " is reversed\n" : " is normal\n");
        return backwards;
    }

    // ======================================== 2. which way the pods count

    private void findPodDirections() {
        Reading forward = driveOutAndBack(0.35, 0, "Forward");
        stopIf(Math.abs(forward.turn) > 25,
                "it turned while driving forward. A wheel slips, or two motors are swapped.");
        stopIf(Math.abs(forward.forwardPod) < 2,
                "the forward pod (X) didn't count. Check its wire. Does it touch the floor?");

        Reading left = driveOutAndBack(0, 0.45, "Left");
        stopIf(Math.abs(left.forwardPod) > 4 && Math.abs(left.forwardPod) > Math.abs(left.sidePod),
                "it didn't go sideways. Two motors on one side are swapped, "
                        + "or the wheels don't make an X from above.");
        stopIf(Math.abs(left.sidePod) < 2,
                "the sideways pod (Y) didn't count. Check its wire. Does it touch the floor?");

        Tuned.FORWARD_POD_REVERSED = forward.forwardPod < 0;
        Tuned.SIDE_POD_REVERSED = left.sidePod < 0;
        results += "Forward pod " + (Tuned.FORWARD_POD_REVERSED ? "reversed" : "normal")
                + ", sideways pod " + (Tuned.SIDE_POD_REVERSED ? "reversed\n" : "normal\n");
    }

    // ======================================== 3. where the pods are

    /** Spins on the spot, both ways. The further a pod is from the middle, the more it rolls. */
    private void findPodPlaces() {
        Reading left = spin(720);
        Reading right = spin(-720);

        // Inches rolled per radian turned = inches away from the middle. Average of both ways
        double forwardPod = left.forwardPod / left.radians() + right.forwardPod / right.radians();
        double sidePod = left.sidePod / left.radians() + right.sidePod / right.radians();
        forwardPod = -forwardPod / 2;
        sidePod = sidePod / 2;
        if (Tuned.FORWARD_POD_REVERSED) forwardPod = -forwardPod;
        if (Tuned.SIDE_POD_REVERSED) sidePod = -sidePod;

        String places = String.format("Forward pod: %.2f in to the left. Sideways pod: %.2f in"
                + " to the front (- = the other way)\n", forwardPod, sidePod);
        stopIf(Math.hypot(forwardPod, sidePod) > 14, "this can't be right, a pod slips. " + places);
        Tuned.FORWARD_POD_LEFT = Math.round(forwardPod * 100) / 100.0;
        Tuned.SIDE_POD_FRONT = Math.round(sidePod * 100) / 100.0;
        results += places;
    }

    /** Spins once more with the new numbers. The odometry should say we didn't go anywhere. */
    private void checkIt() {
        pinpoint.setEncoderResolution(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
        pinpoint.setOffsets(Tuned.FORWARD_POD_LEFT, Tuned.SIDE_POD_FRONT, DistanceUnit.INCH);
        pinpoint.setEncoderDirections(Constants.podDirection(Tuned.FORWARD_POD_REVERSED),
                Constants.podDirection(Tuned.SIDE_POD_REVERSED));
        runFor(0.2, "Checking");

        double startX = pinpoint.getPosX(DistanceUnit.INCH);
        double startY = pinpoint.getPosY(DistanceUnit.INCH);
        spin(360);
        double moved = Math.hypot(pinpoint.getPosX(DistanceUnit.INCH) - startX,
                pinpoint.getPosY(DistanceUnit.INCH) - startY);
        results += String.format("Check: after a full turn the odometry is %.2f in off"
                + " (under 1 is great)\nNext: Pedro's Foresight tuner\n", moved);
    }

    // ======================================== moving

    /** Drives a little way and comes back. Returns what the pods did on the way out. */
    private Reading driveOutAndBack(double forward, double left, String message) {
        Reading start = new Reading();
        push(forward, left, start.turn, message);
        Reading out = new Reading().minus(start);
        push(-forward, -left, start.turn, message);
        return out;
    }

    private void push(double forward, double left, double keepTurn, String message) {
        long end = System.nanoTime() + 600_000_000L;
        while (System.nanoTime() < end) {
            setPower(forward, left, 0.01 * (keepTurn - turned));    // a small push to stay straight
            oneLoop(message);
        }
        motorsOff();
        runFor(0.4, message);
    }

    private Reading spin(double degrees) {
        Reading start = new Reading();
        setPower(0, 0, Math.signum(degrees) * SPIN_POWER);
        while (Math.abs(turned - start.turn) < Math.abs(degrees)) oneLoop("Spinning");
        motorsOff();
        runFor(0.5, "Spinning");
        return new Reading().minus(start);
    }

    /** forward +, left +, turn left +. */
    private void setPower(double forward, double left, double turn) {
        fl.setPower(forward - left - turn);
        fr.setPower(forward + left + turn);
        bl.setPower(forward + left - turn);
        br.setPower(forward - left + turn);
    }

    @Override
    protected void motorsOff() {
        setPower(0, 0, 0);
    }

    private void setZeroPower(DcMotor.ZeroPowerBehavior behavior) {
        fl.setZeroPowerBehavior(behavior);
        fr.setZeroPowerBehavior(behavior);
        bl.setZeroPowerBehavior(behavior);
        br.setZeroPowerBehavior(behavior);
    }

    // ======================================== reading

    @Override
    protected void readSensors() {
        pinpoint.update();
        double heading = pinpoint.getHeading(AngleUnit.DEGREES);
        turned += AngleUnit.normalizeDegrees(heading - lastHeading);
        lastHeading = heading;
    }

    /** What the pods and the gyro say right now: inches and degrees. */
    private class Reading {
        double forwardPod = pinpoint.getEncoderX() / TICKS_PER_INCH;
        double sidePod = pinpoint.getEncoderY() / TICKS_PER_INCH;
        double turn = turned;

        Reading minus(Reading start) {
            forwardPod -= start.forwardPod;
            sidePod -= start.sidePod;
            turn -= start.turn;
            return this;
        }

        double radians() {
            return Math.toRadians(turn);
        }
    }
}
