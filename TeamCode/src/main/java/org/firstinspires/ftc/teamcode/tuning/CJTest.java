package org.firstinspires.ftc.teamcode.tuning;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;

import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Robot;
import org.firstinspires.ftc.teamcode.Tuned;
import org.firstinspires.ftc.teamcode.util.Motors;
import org.firstinspires.ftc.teamcode.util.SavedTuning;
import org.firstinspires.ftc.teamcode.util.Spot;

/**
 * Tests every part of the robot by hand, one page for each. TOUCHPAD = next page.
 * Each page shows its own buttons. What you find is saved when you change the page or press STOP.
 *
 * 1 motors   2 turret   3 shooter   4 odometry   5 flower bar   6 field spots   7 saved numbers
 */
@TeleOp(name = "CJ Test", group = "CJ")
public class CJTest extends LinearOpMode {
    private static final int PAGES = 7;

    private Robot robot;
    private int page = 1;

    @Override
    public void runOpMode() {
        robot = new Robot(hardwareMap);
        findMotors();
        robot.setSpot(new Spot(0, 0, 0));
        telemetry.addLine("TOUCHPAD = next page. At START the turret swings: hands clear.");
        telemetry.update();
        waitForStart();
        if (isStopRequested()) return;
        gamepad1.resetEdgeDetection();
        robot.start();

        while (opModeIsActive()) {
            robot.updateSensorsOnly();    // so every page has its motors to itself
            if (gamepad1.touchpadWasPressed()) nextPage();
            showPage();
            telemetry.update();
        }
        stopEverything();
        SavedTuning.save();
    }

    private void nextPage() {
        stopEverything();
        SavedTuning.save();
        page = page % PAGES + 1;
    }

    private void stopEverything() {
        flywheelOn = false;
        robot.stop();
        for (DcMotor motor : motors) motor.setPower(0);
    }

    private void showPage() {
        telemetry.addLine("PAGE " + page + " of " + PAGES + ".   TOUCHPAD = next page");
        switch (page) {
            case 1:
                motorPage();
                break;
            case 2:
                turretPage();
                break;
            case 3:
                shooterPage();
                break;
            case 4:
                odometryPage();
                break;
            case 5:
                flowerBarPage();
                break;
            case 6:
                fieldSpotPage();
                break;
            default:
                savedNumbersPage();
        }
    }

    // ======================================== page 1: motors

    private final String[] motorNames = {"front left", "front right", "back left", "back right",
            "intake", "sweeper", "flywheel"};
    private DcMotor[] motors;
    private int chosenMotor = 0;

    private void findMotors() {
        motors = new DcMotor[]{
                hardwareMap.get(DcMotor.class, Config.FL),
                hardwareMap.get(DcMotor.class, Config.FR),
                hardwareMap.get(DcMotor.class, Config.BL),
                hardwareMap.get(DcMotor.class, Config.BR),
                robot.intake.roller, robot.intake.sweeper, robot.shooter.flywheel};
    }

    private void motorPage() {
        telemetry.addLine("MOTORS.  UP / DOWN = pick one,  LEFT STICK = run it,  SQUARE = flip it");
        telemetry.addLine("Stick up has to be: forward, balls in, shooting.");

        int before = chosenMotor;
        if (gamepad1.dpadDownWasPressed()) chosenMotor = (chosenMotor + 1) % motors.length;
        if (gamepad1.dpadUpWasPressed()) {
            chosenMotor = (chosenMotor + motors.length - 1) % motors.length;
        }
        if (chosenMotor != before) motors[before].setPower(0);

        if (gamepad1.squareWasPressed()) {
            setReversed(chosenMotor, !isReversed(chosenMotor));
            motors[chosenMotor].setPower(0);
            motors[chosenMotor].setDirection(Motors.direction(isReversed(chosenMotor)));
        }
        motors[chosenMotor].setPower(-gamepad1.left_stick_y);

        String reversed = isReversed(chosenMotor) ? "  (reversed)" : "";
        telemetry.addData("Motor", motorNames[chosenMotor] + reversed);
        telemetry.addData("Power", "%.2f", -gamepad1.left_stick_y);
        telemetry.addData("Encoder", motors[chosenMotor].getCurrentPosition());
    }

    private static boolean isReversed(int motor) {
        switch (motor) {
            case 0: return Tuned.FL_REVERSED;
            case 1: return Tuned.FR_REVERSED;
            case 2: return Tuned.BL_REVERSED;
            case 3: return Tuned.BR_REVERSED;
            case 4: return Tuned.INTAKE_REVERSED;
            case 5: return Tuned.SWEEPER_REVERSED;
            default: return Tuned.FLYWHEEL_REVERSED;
        }
    }

    private static void setReversed(int motor, boolean reversed) {
        switch (motor) {
            case 0: Tuned.FL_REVERSED = reversed; break;
            case 1: Tuned.FR_REVERSED = reversed; break;
            case 2: Tuned.BL_REVERSED = reversed; break;
            case 3: Tuned.BR_REVERSED = reversed; break;
            case 4: Tuned.INTAKE_REVERSED = reversed; break;
            case 5: Tuned.SWEEPER_REVERSED = reversed; break;
            default: Tuned.FLYWHEEL_REVERSED = reversed;
        }
    }

    // ======================================== page 2: turret

    private static final String[] SERVO_CHOICES = {"BOTH", "ONLY A", "ONLY B"};
    private int servoChoice = 0;
    private boolean trimServoA = true;
    private double lowestVolts = 99;

    private void turretPage() {
        telemetry.addLine("TURRET.  LEFT STICK = turn it,  CIRCLE = go to 0,  UP = go to 90");
        telemetry.addLine("CROSS = \"where it points now is straight ahead\"");
        telemetry.addLine("TRIANGLE = which servos are on");
        telemetry.addLine("SQUARE = which one to trim,  LEFT / RIGHT = trim it");
        telemetry.addLine("Smooth on ONLY A, jumpy on BOTH? They fight: trim B until it's quiet.");

        double stick = gamepad1.left_stick_x;
        if (Math.abs(stick) > 0.05) {
            double speed = -stick * Math.abs(stick) * Config.TURRET_SPEED;    // gentle near 0
            robot.turret.setAngle(robot.turret.angle + speed * robot.loopTime);
        }
        if (gamepad1.circle) robot.turret.setAngle(0);
        if (gamepad1.dpadUpWasPressed()) robot.turret.setAngle(90);
        if (gamepad1.crossWasPressed()) robot.turret.setMiddleHere();
        if (gamepad1.triangleWasPressed()) {
            servoChoice = (servoChoice + 1) % SERVO_CHOICES.length;
            robot.turret.useServos(servoChoice != 2, servoChoice != 1);
            lowestVolts = 99;
        }

        if (gamepad1.squareWasPressed()) trimServoA = !trimServoA;
        double trim = leftRight() * 0.002;
        if (trim != 0) {
            if (trimServoA) Tuned.SERVO_A_OFFSET += trim;
            else Tuned.SERVO_B_OFFSET += trim;
            robot.turret.setAngle(robot.turret.angle);
        }

        robot.shooter.readBattery();
        lowestVolts = Math.min(lowestVolts, robot.shooter.volts);
        telemetry.addData("Angle", "%.0f, can go %.0f each way",
                robot.turret.angle, robot.turret.reach());
        telemetry.addData("Servos on", SERVO_CHOICES[servoChoice]);
        telemetry.addData("Trimming", trimServoA ? "servo A" : "servo B");
        telemetry.addData("Offsets", "A %.3f, B %.3f", Tuned.SERVO_A_OFFSET, Tuned.SERVO_B_OFFSET);
        telemetry.addData("Battery", "%.1f V, lowest %.1f V", robot.shooter.volts, lowestVolts);
    }

    // ======================================== page 3: shooter

    private boolean flywheelOn = false;
    private double rpm = Config.RPM_POLLEN;
    private double sizer = 0.5;

    private void shooterPage() {
        telemetry.addLine("SHOOTER.  CROSS = flywheel on / off,  UP / DOWN = 100 rpm,  R1 = feed");
        telemetry.addLine("L2 / R2 = move the sizer");
        telemetry.addLine("LEFT = \"this is POLLEN\",  RIGHT = \"this is NECTAR\"");

        if (gamepad1.crossWasPressed()) flywheelOn = !flywheelOn;
        if (gamepad1.dpadUpWasPressed()) rpm += 100;
        if (gamepad1.dpadDownWasPressed()) rpm -= 100;
        robot.shooter.setRpm(flywheelOn ? rpm : 0);
        robot.intake.setSweeper(gamepad1.right_bumper ? Config.FEED_POWER : 0);

        if (gamepad1.leftTriggerWasPressed()) sizer -= 0.01;
        if (gamepad1.rightTriggerWasPressed()) sizer += 0.01;
        robot.shooter.sizer.setPosition(sizer);
        if (gamepad1.dpadLeftWasPressed()) Tuned.SIZER_POLLEN = sizer;
        if (gamepad1.dpadRightWasPressed()) Tuned.SIZER_NECTAR = sizer;

        telemetry.addData("Flywheel", "%.0f rpm, really %.0f %s", rpm, robot.shooter.getRpm(),
                robot.shooter.isReady() ? "READY" : "");
        telemetry.addData("Sizer", "%.2f   (pollen %.2f, nectar %.2f)",
                sizer, Tuned.SIZER_POLLEN, Tuned.SIZER_NECTAR);
    }

    // ======================================== page 4: odometry

    private void odometryPage() {
        telemetry.addLine("ODOMETRY.  Push the robot by hand.  CROSS = back to 0");
        telemetry.addLine("Forward 24 in: x +24.   Left: y goes up.   Turn left: heading goes up.");

        robot.drive.letGo();
        if (gamepad1.crossWasPressed()) robot.setSpot(new Spot(0, 0, 0));

        telemetry.addData("Odometry", robot.drive.status());
        telemetry.addData("Robot", robot.drive.spot());
        telemetry.addData("Pods", "forward %d, sideways %d",
                robot.drive.pinpoint.getEncoderX(), robot.drive.pinpoint.getEncoderY());
    }

    // ======================================== page 5: flower bar

    private boolean trimLeftWinch = true;

    private void flowerBarPage() {
        telemetry.addLine("FLOWER BAR.  Hold it the first time!  CROSS = down / up");
        telemetry.addLine("SQUARE = which winch,  LEFT / RIGHT = trim where it's folded");
        telemetry.addLine("DOWN / UP = more / less cord");
        if (!robot.flowerBar.installed()) {
            telemetry.addLine("It's off: set USE_FLOWER_BAR = true in Config.");
            return;
        }

        if (gamepad1.crossWasPressed()) robot.flowerBar.setDown(!robot.flowerBar.isDown());
        if (gamepad1.squareWasPressed()) trimLeftWinch = !trimLeftWinch;
        double trim = leftRight() * 0.005;
        if (trimLeftWinch) Tuned.WINCH_L_UP += trim;
        else Tuned.WINCH_R_UP += trim;
        if (gamepad1.dpadDownWasPressed()) Tuned.WINCH_TURNS += 0.05;
        if (gamepad1.dpadUpWasPressed()) Tuned.WINCH_TURNS -= 0.05;
        robot.flowerBar.update();

        telemetry.addData("Bar", robot.flowerBar.isDown() ? "DOWN" : "UP");
        telemetry.addData("Trimming", trimLeftWinch ? "left winch" : "right winch");
        telemetry.addData("Folded at", "left %.3f, right %.3f", Tuned.WINCH_L_UP, Tuned.WINCH_R_UP);
        telemetry.addData("Turns of cord", "%.2f", Tuned.WINCH_TURNS);
    }

    // ======================================== page 6: field spots

    private int chosenSpot = 0;

    private void fieldSpotPage() {
        telemetry.addLine("FIELD SPOTS for the built-in Auto.  SQUARE = which side");
        telemetry.addLine("1. Put it at START, press CROSS.   2. UP / DOWN = pick a spot.");
        telemetry.addLine("3. Push the robot there by hand.   4. CIRCLE = save it.");

        robot.drive.letGo();
        if (gamepad1.squareWasPressed()) robot.red = !robot.red;
        if (gamepad1.crossWasPressed()) robot.setSpot(robot.forUs(Config.START));
        if (gamepad1.dpadDownWasPressed()) chosenSpot = (chosenSpot + 1) % 4;
        if (gamepad1.dpadUpWasPressed()) chosenSpot = (chosenSpot + 3) % 4;

        Spot here = robot.forUs(robot.drive.spot()).rounded();    // on blue: back to red
        if (gamepad1.circleWasPressed()) {
            if (chosenSpot == 0) Tuned.SHOOT = here;
            if (chosenSpot == 1) Tuned.PICKUP = here;
            if (chosenSpot == 2) Tuned.PICKUP_END = here;
            if (chosenSpot == 3) Tuned.PARK = here;
        }

        telemetry.addData("Side", robot.red ? "RED" : "BLUE");
        telemetry.addData("Here", here);
        showSpot(0, "SHOOT", Tuned.SHOOT);
        showSpot(1, "PICKUP", Tuned.PICKUP);
        showSpot(2, "PICKUP_END", Tuned.PICKUP_END);
        showSpot(3, "PARK", Tuned.PARK);
    }

    private void showSpot(int number, String name, Spot spot) {
        telemetry.addData((number == chosenSpot ? "> " : "   ") + name, spot);
    }

    // ======================================== page 7: saved numbers

    private void savedNumbersPage() {
        telemetry.addLine("SAVED NUMBERS.  Hold SHARE + OPTIONS = forget all of them");
        if (gamepad1.share && gamepad1.options) SavedTuning.forget();
        telemetry.addLine(SavedTuning.list());
    }

    // ======================================== helpers

    /** D-pad: right = 1, left = -1, nothing = 0. */
    private int leftRight() {
        int step = 0;
        if (gamepad1.dpadRightWasPressed()) step++;
        if (gamepad1.dpadLeftWasPressed()) step--;
        return step;
    }
}
