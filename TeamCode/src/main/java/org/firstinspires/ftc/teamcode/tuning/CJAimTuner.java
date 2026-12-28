package org.firstinspires.ftc.teamcode.tuning;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.util.Spot;

/**
 * Finds the camera's angles, how late the turret is, and how far its servos really turn.
 * Do CJ Drive Tuner first.
 *
 * Put the robot 4 to 6 ft from the HIVE, facing the CELL that's UP, and don't let anyone touch
 * the HIVE. After START, hold R1 and it drives a small pattern by itself (it needs 2 ft of space
 * each way), or drive it around with the sticks. When the bars are full, press TRIANGLE.
 */
@TeleOp(name = "CJ Aim Tuner", group = "CJ Tune")
public class CJAimTuner extends DrivingTuner {
    // How much it needs to be sure
    private static final int PICTURES = 150;
    private static final double INCHES = 20;
    private static final double DEGREES = 70;

    // Each move: inches closer to the goal, inches to the left, degrees turned
    private static final double[][] PATTERN = {
            {0, 14, 40}, {-10, 0, -40}, {0, -14, 50}, {12, 0, -50},
            {0, 10, 30}, {0, -10, -30}, {0, 0, 0}};

    private final AimSolver solver = new AimSolver();
    private Spot home;
    private int move = -1;    // which one of the pattern. -1 = not driving by itself
    private String result = "";

    @Override
    public void runOpMode() {
        if (!waitForStartOnField("Facing the CELL that's up, 4 to 6 ft away. Hands clear.")) return;
        robot.start();
        robot.idleSpin = false;
        robot.autoAim = true;
        home = robot.drive.spot();

        while (opModeIsActive()) {
            if (gamepad1.right_bumper && robot.aim.goalSeen && robot.drive.ok()) drivePattern();
            else driveByHand();
            robot.update();
            solver.record(robot);

            if (gamepad1.triangleWasPressed()) {
                robot.drive.stop();    // working it out takes a second
                result = enough() ? solver.solveAndSave() : "Not yet: fill the bars first.";
            }
            show();
        }
        robot.stop();
    }

    private void driveByHand() {
        move = -1;
        driveSlowly(0.4, robot.driverForward());
    }

    private void drivePattern() {
        if (move >= 0 && !robot.drive.arrived()) return;
        move = (move + 1) % PATTERN.length;
        double closer = PATTERN[move][0];
        double left = PATTERN[move][1];

        double toGoal = Math.atan2(robot.aim.goalY - home.y, robot.aim.goalX - home.x);
        double x = home.x + closer * Math.cos(toGoal) - left * Math.sin(toGoal);
        double y = home.y + closer * Math.sin(toGoal) + left * Math.cos(toGoal);
        double heading = Math.toDegrees(toGoal) + PATTERN[move][2];
        robot.drive.goTo(new Spot(x, y, heading), 0.5);
    }

    private boolean enough() {
        return solver.pictures() >= PICTURES
                && solver.inchesMoved() >= INCHES && solver.degreesTurned() >= DEGREES;
    }

    private void show() {
        telemetry.addLine("HOLD R1 = it drives by itself. Or drive around with the sticks.");
        showBar("pictures", solver.pictures() / (double) PICTURES);
        showBar("moved around", solver.inchesMoved() / INCHES);
        showBar("turned", solver.degreesTurned() / DEGREES);
        telemetry.addLine(enough() ? "ENOUGH: press TRIANGLE" : "");
        showCamera();
        telemetry.addLine(result);
        telemetry.update();
    }

    private void showBar(String name, double full) {
        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            bar.append(i < full * 10 ? "#" : "-");
        }
        telemetry.addLine(bar + "  " + name);
    }
}
