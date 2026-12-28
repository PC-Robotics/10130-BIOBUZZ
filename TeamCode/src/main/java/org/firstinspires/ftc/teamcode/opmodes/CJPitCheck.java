package org.firstinspires.ftc.teamcode.opmodes;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Gamepad;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit;
import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Robot;
import org.firstinspires.ftc.teamcode.Tuned;
import org.firstinspires.ftc.teamcode.util.MatchLog;
import org.firstinspires.ftc.teamcode.util.SavedTuning;

import java.util.ArrayList;
import java.util.List;

/**
 * Run this before every match, with the robot ON THE PIT BLOCKS (wheels in the air) and no balls.
 *
 * It checks the battery, motors, camera and odometry by itself, then asks you about the servos.
 * Green light means you're good to go. If something's wrong it tells you what to look at.
 *
 * After a good run, press SQUARE to save how many amps each motor pulls. Next time it can warn
 * you if one is getting worse (tight chain, bad bearing) before it dies in a match.
 */
@TeleOp(name = "CJ Pit Check", group = "CJ")
public class CJPitCheck extends LinearOpMode {
    private static final double MIN_AMPS = 0.1;    // a motor that's plugged in pulls more than this
    private static final double MAX_AMPS = 4;      // more than this without a load = it's stuck

    private Robot robot;
    private final List<String> good = new ArrayList<>();
    private final List<String> bad = new ArrayList<>();
    private final double[] amps = new double[7];
    private int motorsTested = 0;

    @Override
    public void runOpMode() {
        robot = new Robot(hardwareMap);
        while (opModeInInit()) {
            telemetry.addLine("Put the robot ON THE BLOCKS, no balls, hands clear. Then START.");
            telemetry.addLine(MatchLog.lastSummary());
            telemetry.update();
        }
        gamepad1.resetEdgeDetection();
        while (opModeIsActive() && !gamepad1.crossWasPressed()) {
            show("Wheels in the air? Press CROSS to begin.");
        }

        checkBattery();
        checkMotor(Config.FL, hardwareMap.get(DcMotorEx.class, Config.FL));
        checkMotor(Config.FR, hardwareMap.get(DcMotorEx.class, Config.FR));
        checkMotor(Config.BL, hardwareMap.get(DcMotorEx.class, Config.BL));
        checkMotor(Config.BR, hardwareMap.get(DcMotorEx.class, Config.BR));
        checkMotor(Config.INTAKE, robot.intake.roller);
        checkMotor(Config.SWEEPER, robot.intake.sweeper);
        checkMotor(Config.FLYWHEEL, robot.shooter.flywheel);
        checkCamera();
        checkGyro();
        checkPods();
        checkServos();
        showResult();
    }

    // ======================================== what it checks by itself

    private void checkBattery() {
        double volts = robot.shooter.volts;
        report(volts > 12.5, String.format("battery %.1f V", volts), "swap it");
    }

    /** A motor pulls some amps when it runs. One that isn't plugged in pulls none. */
    private void checkMotor(String name, DcMotorEx motor) {
        double most = 0;
        ElapsedTime time = new ElapsedTime();
        motor.setPower(0.3);
        while (opModeIsActive() && time.seconds() < 0.6) {
            if (time.seconds() > 0.2) most = Math.max(most, motor.getCurrent(CurrentUnit.AMPS));
            show("Running " + name);
        }
        motor.setPower(0);

        double normal = Tuned.NORMAL_AMPS[motorsTested];
        amps[motorsTested] = Math.round(most * 100) / 100.0;
        motorsTested++;

        String what = String.format("motor %s, %.1f A", name, most);
        if (most < MIN_AMPS) {
            report(false, what, "check its power wire");
        } else if (most > MAX_AMPS) {
            report(false, what, "something is stuck or rubbing");
        } else if (normal > 0 && most > 1.5 * normal + 0.2) {
            report(false, what, String.format("normally %.1f A, something got tighter", normal));
        } else {
            report(true, what, "");
        }
    }

    private void checkCamera() {
        ElapsedTime time = new ElapsedTime();
        while (robot.vision.ok && robot.vision.picturesPerSecond() < 5 && time.seconds() < 6) {
            if (!opModeIsActive()) return;
            show("Waiting for the camera");
        }
        report(robot.vision.picturesPerSecond() >= 5, "camera", "check both ends of its USB cable");
    }

    private void checkGyro() {
        double before = robot.drive.heading;
        waitFor(2, "Hold still: checking the gyro");
        double drift = Math.abs(robot.drive.heading - before);
        if (!robot.drive.ok()) report(false, "Pinpoint " + robot.drive.status(), "check its wire");
        else report(drift < 0.5, "gyro", "it drifts. Restart the robot and don't touch it");
    }

    private void checkPods() {
        int startX = robot.drive.pinpoint.getEncoderX();
        int startY = robot.drive.pinpoint.getEncoderY();
        boolean forwardOk = false;
        boolean sideOk = false;
        ElapsedTime time = new ElapsedTime();
        while (opModeIsActive() && !(forwardOk && sideOk) && time.seconds() < 20) {
            if (Math.abs(robot.drive.pinpoint.getEncoderX() - startX) > 300) forwardOk = true;
            if (Math.abs(robot.drive.pinpoint.getEncoderY() - startY) > 300) sideOk = true;
            show("Spin both odometry wheels by hand.  Forward: " + (forwardOk ? "OK" : "...")
                    + "   Sideways: " + (sideOk ? "OK" : "..."));
        }
        report(forwardOk, "forward pod", "check its wire");
        report(sideOk, "sideways pod", "check its wire");
    }

    // ======================================== what you look at

    /** Servos can't tell us where they are. */
    private void checkServos() {
        if (!opModeIsActive()) return;
        robot.start();
        waitFor(1.5, "The turret goes to the middle");

        ask("Does the turret swing left and right smoothly?", "turret servos", () ->
                robot.turret.moveToward(30 * Math.sin(getRuntime() * 2), 0, robot.loopTime));
        robot.turret.setAngle(0);

        ask("Does the sizer open and close?", "sizer servo", () ->
                robot.shooter.setNectar(getRuntime() % 2 > 1));
        robot.shooter.setNectar(false);

        if (!robot.flowerBar.installed()) return;
        ask("Does the flower bar go down and up, both sides level?", "flower bar", () -> {
            robot.flowerBar.setDown(getRuntime() % 5 > 2.5);
            robot.flowerBar.update();
        });
        robot.flowerBar.setDown(false);
        ElapsedTime time = new ElapsedTime();
        while (opModeIsActive() && time.seconds() < Config.WINCH_TIME + 0.3) {
            robot.flowerBar.update();
            show("The flower bar goes up");
        }
    }

    /** Keeps doing something until you answer. */
    private void ask(String question, String what, Runnable move) {
        gamepad1.resetEdgeDetection();
        while (opModeIsActive()) {
            move.run();
            show(question + "   CROSS = yes, CIRCLE = no");
            boolean yes = gamepad1.crossWasPressed();
            if (yes || gamepad1.circleWasPressed()) {
                report(yes, what, "check its wires");
                return;
            }
        }
    }

    // ======================================== the result

    private void showResult() {
        if (!opModeIsActive()) return;
        boolean allGood = bad.isEmpty();
        gamepad1.setLedColor(allGood ? 0 : 1, allGood ? 1 : 0, 0, Gamepad.LED_DURATION_CONTINUOUS);
        if (!allGood) gamepad1.rumble(800);

        String message = "NOT READY:";
        if (allGood) message = "ALL GOOD. SQUARE = remember these amps as normal";
        while (opModeIsActive()) {
            if (allGood && gamepad1.squareWasPressed()) {
                Tuned.NORMAL_AMPS = amps;
                SavedTuning.save();
                message = "ALL GOOD. Amps remembered.";
            }
            show(message);
        }
    }

    private void report(boolean isGood, String what, String fix) {
        if (!opModeIsActive()) return;    // stopped halfway, so the results don't mean anything
        if (isGood) good.add(what);
        else bad.add(what + ": " + fix);
    }

    private void waitFor(double seconds, String message) {
        ElapsedTime time = new ElapsedTime();
        while (opModeIsActive() && time.seconds() < seconds) show(message);
    }

    private void show(String message) {
        robot.updateSensorsOnly();
        telemetry.addLine(message);
        for (String s : bad) telemetry.addLine("  X  " + s);
        for (String s : good) telemetry.addLine("  ok " + s);
        telemetry.update();
    }
}
