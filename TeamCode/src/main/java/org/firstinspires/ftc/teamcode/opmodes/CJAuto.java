package org.firstinspires.ftc.teamcode.opmodes;

import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Robot;
import org.firstinspires.ftc.teamcode.Tuned;
import org.firstinspires.ftc.teamcode.util.Spot;
import org.firstinspires.ftc.teamcode.util.Step;

import java.util.ArrayList;
import java.util.List;

/**
 * Our Auto. It runs whatever you recorded with CJ Auto Maker, or builtInPlan() if there isn't one.
 * Either way it parks at the end. Look in AutoMoves to see how each move works.
 *
 * Before START: D-pad left / right = wait first (for your partner), up / down = pickup trips,
 * TRIANGLE = recorded or built-in.
 */
public abstract class CJAuto extends AutoMoves {
    private boolean useRecorded;
    private int trips = Config.AUTO_TRIPS;
    private double waitSeconds = 0;

    protected abstract boolean isRed();

    // ======================================== the plans

    /** This is the part to edit if you want Auto to do something else. */
    private void builtInPlan() {
        goTo(Tuned.SHOOT);
        shoot(Config.PRELOADS);
        for (int i = 0; i < trips; i++) {
            goTo(Tuned.PICKUP);
            pickUpTo(Tuned.PICKUP_END);
            goTo(Tuned.SHOOT);
            shoot(4);
        }
    }

    /** The one you recorded. Spots without a stop become part of one smooth curve. */
    private void recordedPlan() {
        List<Spot> curve = new ArrayList<>();
        for (Step step : Step.loadRoute()) {
            if (step.action == Step.Action.PICK_UP) {
                goThrough(curve);
                curve.clear();
                pickUpTo(step.spot);
                continue;
            }
            curve.add(step.spot);
            boolean shootHere = step.action == Step.Action.SHOOT;
            if (shootHere || curve.size() == 4) {    // longer curves get wobbly
                goThrough(curve);
                curve.clear();
            }
            if (shootHere) shoot(4);
        }
        goThrough(curve);
    }

    // ======================================== running it

    @Override
    public void runOpMode() {
        robot = new Robot(hardwareMap);
        robot.red = isRed();
        useRecorded = Tuned.ROUTE.length > 0;

        while (opModeInInit()) {
            robot.updateSensorsOnly();
            readMenuButtons();
            showMenu();
        }
        if (isStopRequested()) return;

        boolean odometryWorks = robot.drive.ok();
        begin();
        if (odometryWorks) {
            waitFor(waitSeconds);
            if (useRecorded) recordedPlan();
            else builtInPlan();
            park();
        } else {
            shoot(Config.PRELOADS);
            driveForward();
        }
        finish();
    }

    private void readMenuButtons() {
        if (gamepad1.dpadRightWasPressed()) waitSeconds = Math.min(15, waitSeconds + 0.5);
        if (gamepad1.dpadLeftWasPressed()) waitSeconds = Math.max(0, waitSeconds - 0.5);
        if (gamepad1.dpadUpWasPressed()) trips++;
        if (gamepad1.dpadDownWasPressed()) trips = Math.max(0, trips - 1);
        if (gamepad1.triangleWasPressed()) useRecorded = !useRecorded && Tuned.ROUTE.length > 0;
    }

    private void showMenu() {
        String recorded = "recorded, " + Tuned.ROUTE.length + " steps";
        String builtIn = "built-in, " + trips + " pickup trips (up / down)";
        telemetry.addLine((robot.red ? "RED" : "BLUE") + " auto: back against our wall.");
        telemetry.addData("Plan (TRIANGLE)", useRecorded ? recorded : builtIn);
        telemetry.addData("Wait first (left / right)", "%.1f s", waitSeconds);
        telemetry.addData("Battery", "%.1f V", robot.shooter.volts);
        telemetry.addData("Goal", robot.vision.seen ? "in view" : "not in view");
        if (!Tuned.PEDRO_TUNED) telemetry.addLine("Pedro isn't tuned: it drives at half speed.");

        List<String> problems = robot.problems();
        if (robot.shooter.volts < 12.5) problems.add("BATTERY: swap it");
        for (String problem : problems) telemetry.addLine("! " + problem);
        telemetry.addLine(problems.isEmpty() ? "READY" : "NOT READY");
        telemetry.update();
    }
}
