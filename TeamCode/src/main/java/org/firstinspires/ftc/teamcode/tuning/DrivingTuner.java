package org.firstinspires.ftc.teamcode.tuning;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;

import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Robot;

/** A program where you drive around on the field to tune something. */
public abstract class DrivingTuner extends LinearOpMode {
    protected Robot robot;

    /** Lets you pick the side and waits for START. False if you pressed STOP instead. */
    protected boolean waitForStartOnField(String instructions) {
        robot = new Robot(hardwareMap);
        while (opModeInInit()) {
            if (gamepad1.circle) robot.red = true;
            if (gamepad1.cross) robot.red = false;
            robot.updateSensorsOnly();
            telemetry.addLine((robot.red ? "RED" : "BLUE") + "   CIRCLE = red, CROSS = blue");
            telemetry.addLine(instructions);
            telemetry.addData("Odometry", robot.drive.status());
            showCamera();
            telemetry.update();
        }
        gamepad1.resetEdgeDetection();
        robot.setSpot(robot.forUs(Config.START));
        robot.aim.reset(robot.red);
        robot.aim.lost = true;    // it can stand anywhere
        return !isStopRequested();
    }

    /** Sticks, but slower. */
    protected void driveSlowly(double speed, double forwardHeading) {
        robot.drive.driveWithSticks(-gamepad1.left_stick_y * speed, gamepad1.left_stick_x * speed,
                gamepad1.right_stick_x * speed, forwardHeading);
    }

    protected void showCamera() {
        if (!robot.vision.problem().isEmpty()) {
            telemetry.addData("Camera", robot.vision.problem());
        } else if (!robot.vision.seen) {
            telemetry.addData("Camera", "goal not in view");
        } else {
            telemetry.addData("Camera", "%s, %.1f degrees left, %.0f in away, %.0f in up",
                    robot.vision.name, robot.vision.angle, robot.vision.range, robot.vision.height);
        }
    }
}
