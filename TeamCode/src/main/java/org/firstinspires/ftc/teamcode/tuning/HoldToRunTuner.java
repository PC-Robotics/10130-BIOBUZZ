package org.firstinspires.ftc.teamcode.tuning;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.util.SavedTuning;

/**
 * A tuner that does everything on its own as long as you hold R1.
 * If you let go it stops right away and doesn't save anything.
 */
public abstract class HoldToRunTuner extends LinearOpMode {

    /** Ends the tuner early. The message says why. */
    private static class Stopped extends RuntimeException {
        Stopped(String why) {
            super(why);
        }
    }

    protected String results = "";    // what it found so far, for the screen

    // ---------------------------------------- every tuner fills these in

    /** Gets the motors and sensors. Returns what the driver has to know before START. */
    protected abstract String setUp();

    protected abstract void tune();

    protected abstract void readSensors();

    protected abstract void motorsOff();

    // ---------------------------------------- the same for every tuner

    @Override
    public void runOpMode() {
        SavedTuning.load();
        telemetry.addLine(setUp());
        telemetry.addLine("Press START, then HOLD R1. Let go = it stops.");
        telemetry.update();
        waitForStart();
        while (opModeIsActive() && !gamepad1.right_bumper) idle();

        String ending;
        try {
            tune();
            SavedTuning.save();
            ending = "DONE. Everything is saved on the robot.";
        } catch (Stopped stopped) {
            SavedTuning.load();    // back to the numbers from before
            ending = "STOPPED, nothing was saved: " + stopped.getMessage();
        }
        motorsOff();
        while (opModeIsActive()) {
            telemetry.addLine(ending);
            telemetry.addLine(results);
            telemetry.update();
        }
    }

    /** Ends the tuner if there's a problem. */
    protected void stopIf(boolean problem, String why) {
        if (!problem) return;
        motorsOff();
        throw new Stopped(why);
    }

    /** Leaves everything running for a while. */
    protected void runFor(double seconds, String message) {
        ElapsedTime time = new ElapsedTime();
        while (time.seconds() < seconds) oneLoop(message);
    }

    /** One loop. Tuners have to keep calling this, since it's what checks R1. */
    protected void oneLoop(String message) {
        stopIf(!opModeIsActive() || !gamepad1.right_bumper, "R1 was let go");
        readSensors();
        telemetry.addLine(message + "   (keep holding R1)");
        telemetry.addLine(results);
        telemetry.update();
        sleep(10);
    }
}
