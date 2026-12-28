package org.firstinspires.ftc.teamcode.tuning;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Tuned;
import org.firstinspires.ftc.teamcode.subsystems.ShotTable;
import org.firstinspires.ftc.teamcode.util.SavedTuning;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds the flywheel speed for every distance. Do CJ Aim Tuner first.
 *
 * Drive somewhere and shoot (hold R1). Change the speed until it goes in, then press CROSS.
 * One good shot is enough for it to estimate all the other distances, but do 3 or 4 so it can
 * match them exactly. Do pollen first, then nectar.
 *
 *   sticks = drive.   SQUARE = auto-aim.   L2 / R2 = turn the turret by hand.   R1 (hold) = shoot
 *   D-PAD UP / DOWN = 50 rpm,  LEFT / RIGHT = 10 rpm.   TOUCHPAD = pollen / nectar
 *   CROSS = this speed works from here (saved).   TRIANGLE = delete the last one
 *   L1 (hold) + D-PAD LEFT / RIGHT = aim further left / right (saved with the next CROSS)
 *
 * The first CROSS for each ball starts a new list, so do all your distances in one go.
 */
@TeleOp(name = "CJ Shot Tuner", group = "CJ Tune")
public class CJShotTuner extends DrivingTuner {
    private double rpm = Config.RPM_POLLEN;
    private final List<double[]> pollenShots = new ArrayList<>();    // {inches, rpm}
    private final List<double[]> nectarShots = new ArrayList<>();

    @Override
    public void runOpMode() {
        if (!waitForStartOnField("At START the turret swings: hands clear.")) return;
        robot.start();
        robot.idleSpin = false;

        while (opModeIsActive()) {
            driveSlowly(0.6, robot.drive.heading);
            turnTurret();
            changeSpeed();
            robot.update();
            robot.intake.setSweeper(robot.readyToShoot() ? Config.FEED_POWER : 0);
            keepShots();
            show();
        }
        robot.stop();
    }

    private void turnTurret() {
        if (gamepad1.squareWasPressed()) robot.autoAim = !robot.autoAim;
        if (robot.autoAim) return;
        double push = gamepad1.left_trigger - gamepad1.right_trigger;
        robot.turret.setAngle(robot.turret.angle + push * Config.TURRET_SPEED * robot.loopTime);
    }

    private void changeSpeed() {
        if (gamepad1.touchpadWasPressed()) {
            robot.shooter.setNectar(!robot.shooter.nectar);
            rpm = robot.shooter.presetRpm();
        }
        if (gamepad1.dpadUpWasPressed()) rpm += 50;
        if (gamepad1.dpadDownWasPressed()) rpm -= 50;

        int side = 0;
        if (gamepad1.dpadRightWasPressed()) side++;
        if (gamepad1.dpadLeftWasPressed()) side--;
        if (gamepad1.left_bumper) robot.changeAimTrim(-side * Config.AIM_TRIM_STEP);
        else rpm += side * 10;

        robot.spinUp = gamepad1.right_bumper;
        robot.fixedRpm = rpm;
    }

    private void keepShots() {
        List<double[]> shots = robot.shooter.nectar ? nectarShots : pollenShots;
        boolean add = gamepad1.crossWasPressed() && robot.aim.goalSeen;
        boolean undo = gamepad1.triangleWasPressed() && !shots.isEmpty();
        if (add) shots.add(new double[]{Math.round(robot.aim.range), rpm});
        if (undo) shots.remove(shots.size() - 1);
        if (!add && !undo || shots.isEmpty()) return;

        double[][] table = ShotTable.fromShots(shots.toArray(new double[0][]));
        if (robot.shooter.nectar) Tuned.SHOTS_NECTAR = table;
        else Tuned.SHOTS_POLLEN = table;
        SavedTuning.save();
    }

    private void show() {
        telemetry.addLine((robot.shooter.nectar ? "NECTAR " : "POLLEN ") + (int) rpm + " rpm"
                + (robot.readyToShoot() ? "   SHOOTING" : ""));
        telemetry.addData("Really", "%.0f rpm", robot.shooter.getRpm());
        telemetry.addData("Distance", robot.aim.goalSeen
                ? (int) robot.aim.range + " in" : "goal not seen yet, CROSS does nothing");
        telemetry.addData("Auto-aim (SQUARE)", robot.autoAim ? "ON" : "off");
        telemetry.addData("Trim", "%.1f degrees left", robot.aimTrim());
        showCamera();
        telemetry.addLine("Your shots:");
        for (double[] shot : pollenShots) showShot("POLLEN", shot);
        for (double[] shot : nectarShots) showShot("NECTAR", shot);
        telemetry.addData("The list says for here", "%.0f rpm",
                robot.shooter.rpmForDistance(robot.aim.range));
        telemetry.update();
    }

    private void showShot(String ball, double[] shot) {
        telemetry.addLine(String.format("   %s  %.0f in  %.0f rpm", ball, shot[0], shot[1]));
    }
}
