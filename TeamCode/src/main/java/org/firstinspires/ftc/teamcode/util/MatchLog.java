package org.firstinspires.ftc.teamcode.util;

import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.firstinspires.ftc.teamcode.Robot;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Arrays;
import java.util.Locale;

/**
 * Writes down what the robot does, 10 times a second, so you can see later why a shot missed.
 * The files open in Google Sheets. In Android Studio: Device Explorer > sdcard/FIRST/cj_logs
 *
 * If something goes wrong with the file we just lose the log. It can't stop the robot.
 */
public class MatchLog {
    private static final File FOLDER = new File(AppUtil.FIRST_FOLDER, "cj_logs");
    private static final int FILES_TO_KEEP = 20;
    private static final String COLUMNS = "seconds,x,y,heading,turret,goal off by,sees goal,"
            + "inches to goal,rpm wanted,rpm real,volts,loop ms,notes\n";

    private static String lastSummary = "";

    private BufferedWriter file = null;
    private String name = "";
    private String notes = "";
    private final ElapsedTime clock = new ElapsedTime();
    private final ElapsedTime sinceLine = new ElapsedTime();

    private double lowestVolts = 99;
    private double slowestLoop = 0;
    private double secondsReady = 0;
    private int jams = 0;
    private boolean wasJammed = false;

    /** Starts a new file. Call it at START. */
    public void open(String opMode) {
        name = opMode;
        clock.reset();
        try {
            deleteOldFiles();
            long now = System.currentTimeMillis() / 1000;
            File newFile = new File(FOLDER, now + "_" + opMode.replace(" ", "_") + ".csv");
            file = new BufferedWriter(new FileWriter(newFile));
            file.write(COLUMNS);
        } catch (IOException e) {
            file = null;
        }
    }

    /** Adds something to the last column, like "auto-aim off". */
    public void note(String what) {
        notes += what + "  ";
    }

    /** Robot calls this every loop. */
    public void update(Robot robot) {
        if (file == null) return;
        updateSummary(robot);
        if (sinceLine.seconds() < 0.1) return;
        sinceLine.reset();
        try {
            file.write(makeLine(robot));
            notes = "";
        } catch (IOException e) {
            file = null;
        }
    }

    public void close() {
        if (file == null) return;
        lastSummary = String.format("%s: lowest battery %.1f V, slowest loop %.0f ms, "
                        + "ready to shoot %.0f s, %d intake jams",
                name, lowestVolts, slowestLoop * 1000, secondsReady, jams);
        try {
            file.close();
        } catch (IOException e) {
            // Too late to do anything about it
        }
        file = null;
    }

    /** One line about the last program that ran. Empty if the robot was switched off since. */
    public static String lastSummary() {
        return lastSummary;
    }

    private void updateSummary(Robot robot) {
        lowestVolts = Math.min(lowestVolts, robot.shooter.volts);
        if (clock.seconds() > 1) slowestLoop = Math.max(slowestLoop, robot.loopTime);
        if (robot.readyToShoot()) secondsReady += robot.loopTime;
        if (robot.intake.jammed && !wasJammed) {
            jams++;
            note("intake jam");
        }
        wasJammed = robot.intake.jammed;
    }

    private String makeLine(Robot robot) {
        return String.format(Locale.US,
                "%.1f,%.1f,%.1f,%.0f,%.1f,%.1f,%s,%.0f,%.0f,%.0f,%.1f,%.0f,%s\n",
                clock.seconds(), robot.drive.x, robot.drive.y, robot.drive.heading,
                robot.turret.angle, robot.aim.offBy, robot.vision.seen ? "yes" : "",
                robot.aim.range, robot.shooter.targetRpm, robot.shooter.getRpm(),
                robot.shooter.volts, robot.loopTime * 1000, notes.replace(",", ";"));
    }

    private static void deleteOldFiles() {
        FOLDER.mkdirs();
        File[] files = FOLDER.listFiles();
        if (files == null) return;
        Arrays.sort(files);    // the names start with the time, so the oldest comes first
        for (int i = 0; i <= files.length - FILES_TO_KEEP; i++) {
            files[i].delete();
        }
    }
}
