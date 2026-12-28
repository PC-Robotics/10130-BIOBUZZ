package org.firstinspires.ftc.teamcode.opmodes;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Controls;
import org.firstinspires.ftc.teamcode.Robot;
import org.firstinspires.ftc.teamcode.Tuned;
import org.firstinspires.ftc.teamcode.util.Spot;

/**
 * Driver control. The buttons themselves are in Controls.
 * The lights, the buzzes and the Driver Hub screen are in DriverFeedback.
 */
@TeleOp(name = "CJ TeleOp", group = "CJ")
public class CJTeleOp extends LinearOpMode {
    private Robot robot;
    private Controls pad;
    private DriverFeedback feedback;

    // Driving
    private boolean fieldCentric = true;
    private boolean drivingItself = false;
    private Spot shootSpot;

    // The turret when the operator aims by hand
    private boolean aimByField = true;    // true = field directions, false = robot directions
    private double handAngle;             // in those directions

    private boolean flywheelStaysOn = false;

    @Override
    public void runOpMode() {
        robot = new Robot(hardwareMap);
        pad = new Controls(gamepad1, gamepad2);
        feedback = new DriverFeedback(robot, pad, telemetry);
        boolean autoRan = robot.loadFromAuto();

        while (opModeInInit()) {
            robot.updateSensorsOnly();
            if (!autoRan && pad.holdRed()) robot.red = true;
            if (!autoRan && pad.holdBlue()) robot.red = false;
            feedback.showBeforeStart(autoRan);
        }
        if (isStopRequested()) return;
        begin(autoRan);

        while (opModeIsActive()) {
            drive();
            aim();
            shoot();
            robot.update();    // reads the sensors, then moves the wheels, turret and flywheel
            moveBalls();
            feedback.update(driveMode(), aimMode());
        }
        robot.stop();
    }

    private void begin(boolean autoRan) {
        pad.forgetPresses();
        shootSpot = robot.forUs(Tuned.SHOOT);
        robot.autoAim = autoRan;
        if (!autoRan) {
            robot.setSpot(robot.forUs(Config.START));    // just a guess
            robot.aim.reset(robot.red);
            robot.aim.lost = true;
        }
        robot.log.open("TeleOp");
        robot.start();
        feedback.start();
        startHandAimHere();
    }

    // ======================================== driving

    private void drive() {
        if (pad.pressFieldCentric()) fieldCentric = !fieldCentric;
        if (pad.pressFlowerBar()) robot.flowerBar.setDown(!robot.flowerBar.isDown());
        if (pad.pressTurnLeft()) robot.drive.turnToNextSide(true);
        if (pad.pressTurnRight()) robot.drive.turnToNextSide(false);
        correctPosition();

        if (pad.holdGoToSpot()) driveItselfTo(shootSpot);
        else if (pad.holdGoPark()) driveItselfTo(robot.forUs(Tuned.PARK));
        else driveByHand();
    }

    private void correctPosition() {
        if (pad.pressAtStart()) {
            robot.setSpot(robot.forUs(Config.START));
            robot.aim.lost = false;
            robot.log.note("position reset");
            pad.buzzDriver(200);
        }
        if (pad.pressResetHeading()) {
            Spot here = robot.drive.spot();
            robot.setSpot(new Spot(here.x, here.y, robot.driverForward()));
        }
        if (pad.pressSaveSpot()) {
            shootSpot = robot.drive.spot();
            pad.buzzDriver(200);
        }
    }

    /** Let the button go to take over again. */
    private void driveItselfTo(Spot spot) {
        if (!robot.drive.ok()) {
            driveByHand();
            return;
        }
        if (!drivingItself) robot.drive.goTo(spot, 1);
        drivingItself = true;
    }

    private void driveByHand() {
        drivingItself = false;
        if (shouldHoldStill()) {
            robot.drive.holdPosition();
            return;
        }
        boolean slow = pad.holdSlow() || robot.flowerBar.isDown();
        double speed = slow ? Config.SLOW_SPEED : 1;
        double turn = pad.turn() * speed;
        if (pad.holdFaceGoal()) turn = robot.turnToFaceGoal();

        double forwardHeading = fieldCentric ? robot.driverForward() : robot.drive.heading;
        robot.drive.driveWithSticks(
                pad.forward() * speed, pad.right() * speed, turn, forwardHeading);
    }

    /** If we're shooting and nobody's on the sticks, push back when someone bumps us. */
    private boolean shouldHoldStill() {
        return Config.HOLD_WHILE_SHOOTING && Tuned.PEDRO_TUNED && robot.drive.ok()
                && pad.holdShoot() && pad.sticksLetGo() && !pad.holdFaceGoal();
    }

    // ======================================== aiming

    private void aim() {
        if (pad.pressAutoAim()) {
            robot.autoAim = !robot.autoAim;
            robot.log.note(robot.autoAim ? "auto-aim on" : "auto-aim off");
        }
        if (pad.pressOtherCell()) {
            robot.aim.switchCell();
            robot.log.note("other CELL");
        }
        int step = 0;
        if (pad.pressAimLeft()) step++;
        if (pad.pressAimRight()) step--;
        boolean switchMode = pad.pressAimMode();

        robot.handAim = pad.aimStickPushed();    // auto-aim comes back when the stick is let go
        if (robot.aimingItself()) {
            robot.changeAimTrim(step * Config.AIM_TRIM_STEP);
            startHandAimHere();
        } else {
            aimByHand(step, switchMode);
        }
    }

    private void aimByHand(int step, boolean switchMode) {
        if (switchMode) {
            aimByField = !aimByField;
            startHandAimHere();
        }
        if (robot.handAim) {
            handAngle = pad.aimStickAngle();
            if (aimByField) handAngle += robot.driverForward();
        }
        if (pad.holdTurretMiddle()) handAngle = aimByField ? robot.drive.heading : 0;
        handAngle += step * Config.HAND_AIM_STEP;

        double onRobot = handAngle;
        double speed = 0;
        if (aimByField) {    // turn against the robot, so the turret keeps pointing the same way
            onRobot -= robot.drive.heading;
            speed = -robot.drive.turnSpeed;
        }
        robot.turret.moveToward(AngleUnit.normalizeDegrees(onRobot), speed, robot.loopTime);
    }

    /** So the turret doesn't jump when the operator takes over. */
    private void startHandAimHere() {
        handAngle = robot.turret.angle;
        if (aimByField) handAngle += robot.drive.heading;
    }

    // ======================================== shooting and balls

    private void shoot() {
        if (pad.pressFlywheel()) flywheelStaysOn = !flywheelStaysOn;
        if (pad.pressIdleSpin()) robot.idleSpin = !robot.idleSpin;
        if (pad.pressSizer()) robot.shooter.setNectar(!robot.shooter.nectar);
        if (pad.pressFaster()) robot.rpmTrim += 50;
        if (pad.pressSlower()) robot.rpmTrim -= 50;
        if (pad.pressKeepTrims()) {
            robot.keepTrims();
            pad.buzzOperator(300);
        }
        // Spin up on the way to the shooting spot so it's ready when we get there
        robot.spinUp = pad.holdShoot() || flywheelStaysOn || pad.holdGoToSpot();
    }

    private void moveBalls() {
        double roller = 0;
        if (pad.holdOuttake()) roller = -Config.INTAKE_POWER;
        if (pad.holdIntake()) roller = Config.INTAKE_POWER;
        robot.intake.setRoller(roller);

        boolean shootNow = pad.holdShoot() && robot.readyToShoot();
        double sweeper = 0;
        if (shootNow || pad.holdSweeper() || pad.holdFeedAnyway()) sweeper = Config.FEED_POWER;
        if (pad.holdUnjam()) sweeper = Config.UNJAM_POWER;
        robot.intake.setSweeper(sweeper);
    }

    // ======================================== for the screen

    private String driveMode() {
        if (drivingItself) return "DRIVING ITSELF";
        return fieldCentric ? "field-centric" : "robot-centric";
    }

    private String aimMode() {
        if (robot.autoAim) return "auto-aim";
        return aimByField ? "by hand, field directions" : "by hand, robot directions";
    }
}
