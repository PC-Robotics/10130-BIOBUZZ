package org.firstinspires.ftc.teamcode.tuning;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Tuned;
import org.firstinspires.ftc.teamcode.util.Spot;
import org.firstinspires.ftc.teamcode.util.Step;

import java.util.ArrayList;
import java.util.List;

/**
 * Lets you make an Auto just by driving it once, without writing any code.
 *
 * Put the robot exactly on its START spot and pick your side. After START, drive to each place
 * with the sticks (it goes slowly) and press:
 *   CROSS     drive through here: no stop, it becomes part of a smooth curve
 *   SQUARE    pick up balls until here: drives here slowly with the intake on
 *   TRIANGLE  shoot from here: stops, aims, and shoots everything
 *   R1 (hold) wheels loose, to push it the last bit by hand
 *   D-PAD LEFT = undo.   SHARE + OPTIONS = delete all of it.
 *
 * Every press is saved. CJ Auto RED and BLUE both use it, and at the end they always park.
 */
@TeleOp(name = "CJ Auto Maker", group = "CJ")
public class CJAutoMaker extends DrivingTuner {
    private List<Step> route;

    @Override
    public void runOpMode() {
        if (!waitForStartOnField("Put the robot exactly on its START spot.")) return;
        route = Step.loadRoute();

        while (opModeIsActive()) {
            if (gamepad1.right_bumper) robot.drive.letGo();
            else driveSlowly(0.5, robot.driverForward());
            robot.updateSensorsOnly();
            readButtons();
            showRoute();
        }
        robot.stop();
    }

    private void readButtons() {
        if (gamepad1.crossWasPressed()) add(Step.Action.THROUGH);
        if (gamepad1.squareWasPressed()) add(Step.Action.PICK_UP);
        if (gamepad1.triangleWasPressed()) add(Step.Action.SHOOT);
        if (gamepad1.dpadLeftWasPressed() && !route.isEmpty()) {
            route.remove(route.size() - 1);
            Step.saveRoute(route);
        }
        if (gamepad1.share && gamepad1.options) {
            route.clear();
            Step.saveRoute(route);
        }
    }

    private void add(Step.Action action) {
        Spot redSpot = robot.forUs(robot.drive.spot());    // on blue this turns it back to red
        route.add(new Step(redSpot.rounded(), action));
        Step.saveRoute(route);
        gamepad1.rumble(150);
    }

    private void showRoute() {
        telemetry.addLine("CROSS = through here,  SQUARE = pick up to here");
        telemetry.addLine("TRIANGLE = shoot here,  LEFT = undo");
        telemetry.addData("Robot", robot.drive.spot());
        telemetry.addData("Takes about", "%.0f of the 30 s", secondsNeeded());
        for (int i = 0; i < route.size(); i++) {
            Step step = route.get(i);
            telemetry.addLine((i + 1) + ". " + step.action + "  " + step.spot);
        }
        telemetry.addLine("then it parks");
        telemetry.update();
    }

    /** Just a rough guess, so you can tell if it's not going to fit. */
    private double secondsNeeded() {
        double topSpeed = Tuned.PEDRO_TUNED ? 60 : 30;
        double seconds = 0;
        Spot from = Config.START;
        for (Step step : route) {
            boolean pickUp = step.action == Step.Action.PICK_UP;
            double speed = topSpeed * (pickUp ? Config.PICKUP_SPEED : Config.AUTO_SPEED);
            seconds += from.distanceTo(step.spot) / speed;
            if (step.action != Step.Action.THROUGH) seconds += 0.8;    // braking
            if (step.action == Step.Action.SHOOT) seconds += 4 * Config.FEED_TIME_PER_BALL;
            from = step.spot;
        }
        return seconds;
    }
}
