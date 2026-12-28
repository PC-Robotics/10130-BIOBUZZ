package org.firstinspires.ftc.teamcode.opmodes;

import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.Controls;
import org.firstinspires.ftc.teamcode.Robot;
import org.firstinspires.ftc.teamcode.Tuned;

import java.util.List;

/**
 * Lets the drivers know what's going on in TeleOp with lights, buzzes and the Driver Hub screen.
 *
 * Light:  green = ready to shoot, yellow = not yet, red = goal is behind us, blue = not shooting.
 * Buzzes: 1 = ready, 2 = goal is behind us, 3 = intake jam, long = 60 and 20 seconds left.
 */
public class DriverFeedback {
    private static final double MATCH_SECONDS = 120;
    private static final double SCREEN_EVERY = 0.2;    // the Driver Hub only gets 4 a second anyway

    private static final String RED = "#ff5252";
    private static final String GREEN = "#43c463";
    private static final String BLUE = "#5c9dff";
    private static final String YELLOW = "#ffc107";
    private static final String PINK = "#ffb7c5";

    private enum State { GOAL_BEHIND_US, READY, SEARCHING, GETTING_READY, NOT_SHOOTING }

    private final Robot robot;
    private final Controls pad;
    private final Telemetry screen;
    private final ElapsedTime matchTime = new ElapsedTime();
    private final ElapsedTime sinceScreen = new ElapsedTime();
    private final ElapsedTime sinceBuzz = new ElapsedTime();

    private State state = State.NOT_SHOOTING;
    private boolean wasJammed = false;
    private double lastTimeLeft = MATCH_SECONDS;

    public DriverFeedback(Robot robot, Controls pad, Telemetry screen) {
        this.robot = robot;
        this.pad = pad;
        this.screen = screen;
        screen.setDisplayFormat(Telemetry.DisplayFormat.HTML);    // for the colours
    }

    public void start() {
        matchTime.reset();
        light(state);
    }

    /** Call every loop. */
    public void update(String driveMode, String aimMode) {
        State now = findState();
        if (now != state) {
            light(now);
            buzzFor(now);
        }
        state = now;
        buzzForJam();
        buzzForTime();

        if (sinceScreen.seconds() < SCREEN_EVERY) return;
        sinceScreen.reset();
        showScreen(driveMode, aimMode);
    }

    private State findState() {
        if (robot.autoAim && robot.goalOutOfReach()) return State.GOAL_BEHIND_US;
        if (robot.readyToShoot()) return State.READY;
        if (robot.stillSearching()) return State.SEARCHING;
        if (robot.spinUp) return State.GETTING_READY;
        return State.NOT_SHOOTING;
    }

    private void light(State now) {
        switch (now) {
            case GOAL_BEHIND_US:
                pad.light(1, 0, 0);
                break;
            case READY:
                pad.light(0, 1, 0);
                break;
            case NOT_SHOOTING:
                pad.light(0, 0, 1);
                break;
            default:
                pad.light(1, 0.6, 0);
        }
    }

    private void buzzFor(State now) {
        if (sinceBuzz.seconds() < 1) return;    // ready can flicker, so don't buzz every time
        if (now == State.READY) {
            pad.buzzOperator(150);
            sinceBuzz.reset();
        }
        if (now == State.GOAL_BEHIND_US) {
            pad.buzzDriverTimes(2);
            pad.buzzOperatorTimes(2);
            sinceBuzz.reset();
        }
    }

    private void buzzForJam() {
        if (robot.intake.jammed && !wasJammed) pad.buzzDriverTimes(3);
        wasJammed = robot.intake.jammed;
    }

    private double timeLeft() {
        return Math.max(0, MATCH_SECONDS - matchTime.seconds());
    }

    private void buzzForTime() {
        double now = timeLeft();
        boolean lastMinute = lastTimeLeft > 60 && now <= 60;    // nectar may go in the flowers
        boolean goPark = lastTimeLeft > 20 && now <= 20;
        if (lastMinute || goPark) {
            int ms = goPark ? 1000 : 500;
            pad.buzzDriver(ms);
            pad.buzzOperator(ms);
        }
        lastTimeLeft = now;
    }

    // ======================================== the screen

    public void showBeforeStart(boolean autoRan) {
        String side = robot.red ? big("RED", RED) : big("BLUE", BLUE);
        screen.addLine(side + (autoRan ? "  (from Auto)" : "   CIRCLE = red, CROSS = blue"));

        List<String> problems = robot.problems();
        for (String problem : problems) screen.addLine(big(problem, RED));
        if (problems.isEmpty()) screen.addLine("All good.");
        if (!Tuned.PEDRO_TUNED) screen.addLine("Pedro isn't tuned: it drives itself at half speed");
        if (Tuned.GOAL_HEIGHT == 0) screen.addLine("Aim isn't tuned: it can pick the wrong CELL");
        screen.addLine("At START the turret swings to the middle: hands clear.");

        screen.addLine();
        for (String line : Controls.LIST) screen.addLine(line);
        screen.addLine(robot.savedNumbers + " tuned numbers in use");
        screen.update();
    }

    private void showScreen(String driveMode, String aimMode) {
        screen.addLine(headline());
        for (String problem : robot.problems()) screen.addLine(big(problem, RED));

        screen.addData("Time left", "%.0f", timeLeft());
        screen.addData("Shooter", shooterText());
        screen.addData("Turret", "%s, trim %+.1f", aimMode, robot.aimTrim());
        screen.addData("Goal", "%.0f in, %s", robot.aim.range, goalText());
        screen.addData("Drive", driveMode);
        screen.addData("Robot", robot.drive.spot());
        screen.addData("Battery", "%.1f V", robot.shooter.volts);
        screen.addData("Loop", "%.0f ms", robot.loopTime * 1000);
        screen.update();
    }

    /** The one thing to see at a glance. */
    private String headline() {
        switch (state) {
            case GOAL_BEHIND_US:
                return big("GOAL IS BEHIND US: driver hold CIRCLE", RED);
            case READY:
                return big("READY", GREEN);
            case SEARCHING:
                return big("LOOKING FOR THE GOAL: go to its open side", YELLOW);
            case GETTING_READY:
                return big(robot.shooter.isReady() ? "turning to the goal" : "spinning up", YELLOW);
            default:
                return big(ballName(), PINK);
        }
    }

    private String shooterText() {
        String real = "no encoder";
        if (robot.shooter.encoderWorks()) real = "really " + (int) robot.shooter.getRpm();
        return String.format("%s %.0f rpm, %s, trim %+.0f",
                ballName(), robot.shooter.targetRpm, real, robot.rpmTrim);
    }

    private String goalText() {
        if (robot.vision.seen) return "camera sees it";
        return robot.aim.goalSeen ? "from odometry" : "not seen yet";
    }

    private String ballName() {
        return robot.shooter.nectar ? "NECTAR" : "POLLEN";
    }

    private static String big(String text, String colour) {
        return "<big><b><font color='" + colour + "'>" + text + "</font></b></big>";
    }
}
