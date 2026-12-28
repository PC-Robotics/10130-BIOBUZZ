package org.firstinspires.ftc.teamcode.opmodes;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Robot;
import org.firstinspires.ftc.teamcode.Tuned;
import org.firstinspires.ftc.teamcode.util.Spot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The moves an Auto is made of: goTo, goThrough, pickUpTo, shoot, park. CJAuto puts them in order.
 *
 * Each move runs until it's done, and the turret keeps aiming and the flywheel keeps spinning
 * the whole time. When there's only just enough time left to park, it drops whatever it's doing,
 * skips the rest and goes to park.
 *
 * Write the spots for red. They get flipped for blue automatically.
 */
public abstract class AutoMoves extends LinearOpMode {
    private static final double AUTO_SECONDS = 30;

    protected Robot robot;
    private final ElapsedTime clock = new ElapsedTime();
    private String move = "";
    private boolean parking = false;
    private boolean hasMoved = false;
    private boolean firstShots = true;
    private double intakeUntil = 0;    // the clock time when the intake goes off

    // ======================================== the moves

    /** Drives to a spot and stops there. */
    protected void goTo(Spot spot) {
        driveThrough("driving", Collections.singletonList(spot), Config.AUTO_SPEED);
    }

    /** Drives one smooth curve through these spots and stops at the last one. */
    protected void goThrough(List<Spot> spots) {
        driveThrough("driving", spots, Config.AUTO_SPEED);
    }

    /** Drives slowly to a spot with the intake on. */
    protected void pickUpTo(Spot spot) {
        if (!keepGoing()) return;
        intakeUntil = AUTO_SECONDS;
        driveThrough("picking up", Collections.singletonList(spot), Config.PICKUP_SPEED);
        intakeUntil = clock.seconds() + 0.5;    // the last ball rolls in while we drive on
    }

    /** Shoots this many balls. It only feeds while the shot would go in. */
    protected void shoot(int balls) {
        if (!keepGoing()) return;
        startMove("shooting");
        robot.spinUp = true;
        double needed = balls * Config.FEED_TIME_PER_BALL;
        double fed = 0;
        ElapsedTime time = new ElapsedTime();

        while (keepGoing() && fed < needed && time.seconds() < needed + 4) {
            oneLoop();
            boolean ready = robot.readyToShoot() && knowsGoal(time.seconds());
            robot.intake.setSweeper(ready ? Config.FEED_POWER : 0);
            if (ready) fed += robot.loopTime;
        }
        robot.intake.setSweeper(0);

        // Our first shots tip the HIVE. If the camera can't see it happen, just assume it did
        if (firstShots && !robot.aim.goalSeen) robot.aim.switchCell();
        firstShots = false;
    }

    protected void park() {
        parking = true;
        robot.spinUp = false;
        robot.autoAim = false;
        goTo(Tuned.PARK);
    }

    protected void waitFor(double seconds) {
        startMove("waiting");
        ElapsedTime time = new ElapsedTime();
        while (keepGoing() && time.seconds() < seconds) oneLoop();
    }

    /** Without odometry: straight ahead for a moment, just to get off the wall. */
    protected void driveForward() {
        startMove("driving forward");
        ElapsedTime time = new ElapsedTime();
        while (opModeIsActive() && time.seconds() < Config.BACKUP_TIME) {
            robot.drive.drive(Config.BACKUP_POWER, 0, 0);
            oneLoop();
        }
    }

    // ======================================== start and end

    /** Call right after START. */
    protected void begin() {
        clock.reset();
        robot.setSpot(robot.forUs(Config.START));
        robot.aim.reset(robot.red);
        robot.log.open(robot.red ? "Auto RED" : "Auto BLUE");
        robot.start();
        robot.autoAim = true;
        robot.spinUp = true;    // so the flywheel is ready when we get to the shooting spot
    }

    /** Stands still with the turret in the middle until Auto is over. */
    protected void finish() {
        startMove("done");
        robot.autoAim = false;
        robot.spinUp = false;
        robot.idleSpin = false;
        robot.drive.stop();
        while (opModeIsActive()) {
            robot.turret.moveToward(0, 0, robot.loopTime);
            oneLoop();
        }
        robot.stop();
    }

    // ======================================== how it works

    private void driveThrough(String name, List<Spot> redSpots, double speed) {
        if (redSpots.isEmpty() || !keepGoing()) return;
        startMove(name);
        hasMoved = true;
        List<Spot> spots = new ArrayList<>();
        for (Spot spot : redSpots) spots.add(robot.forUs(spot));

        robot.drive.goThrough(spots, speed);
        do {
            oneLoop();
        } while (keepGoing() && !robot.drive.arrived());
    }

    /** False when it's time to park, or when Auto is over. */
    private boolean keepGoing() {
        if (!opModeIsActive()) return false;
        if (parking) return true;
        double toPark = robot.drive.secondsTo(robot.forUs(Tuned.PARK), Config.AUTO_SPEED) + 0.5;
        return clock.seconds() + toPark < AUTO_SECONDS;
    }

    /** Gives the camera a moment to find the goal. After that we just trust the odometry. */
    private boolean knowsGoal(double waited) {
        if (robot.aim.goalSeen) return true;
        boolean weKnowWhereWeAre = robot.drive.ok() || !hasMoved;
        return waited > 1.5 && weKnowWhereWeAre;
    }

    private void startMove(String name) {
        move = name;
        robot.log.note(name);
    }

    private void oneLoop() {
        robot.update();
        robot.intake.setRoller(clock.seconds() < intakeUntil ? Config.INTAKE_POWER : 0);
        if (robot.drive.ok()) robot.saveForTeleOp();

        telemetry.addData("Move", move);
        telemetry.addData("Time", "%.1f", clock.seconds());
        telemetry.addData("Robot", robot.drive.spot());
        telemetry.addData("Goal", "%.0f in, %s", robot.aim.range,
                robot.aim.goalSeen ? "camera saw it" : "not seen yet");
        telemetry.update();
    }
}
