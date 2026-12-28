package org.firstinspires.ftc.teamcode.tuning;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Tuned;
import org.firstinspires.ftc.teamcode.subsystems.Shooter;

/**
 * Makes the flywheel hold its speed, in about a minute. The encoder wire has to be plugged in.
 *
 * No balls, hands clear, eye protection on, fresh battery, flywheel weights ON.
 * START, then hold R1 until it's done.
 */
@TeleOp(name = "CJ Flywheel Tuner", group = "CJ Tune")
public class CJFlywheelTuner extends HoldToRunTuner {
    private Shooter shooter;

    @Override
    protected String setUp() {
        shooter = new Shooter(hardwareMap);
        return "FLYWHEEL TUNER: it spins FAST.\nNo balls, hands clear, eye protection on.";
    }

    @Override
    protected void tune() {
        checkEncoder();
        findMaxRpm();
        findP();
    }

    @Override
    protected void readSensors() {
        shooter.readBattery();
        telemetry.addData("Flywheel", "%.0f rpm", shooter.getRpm());
    }

    @Override
    protected void motorsOff() {
        shooter.setRpm(0);
    }

    private void checkEncoder() {
        shooter.flywheel.setPower(0.3);
        runFor(1.5, "Checking the encoder");
        double rpm = shooter.getRpm();
        stopIf(Math.abs(rpm) < 200, "the encoder says nothing. Plug the flywheel motor's encoder "
                + "wire into the hub, in the same port number as the motor.");
        stopIf(rpm < 0, "the encoder counts backwards. Swap the motor's red and black wire, "
                + "then flip the shooter on CJ Test page 1 if it spins the wrong way.");
    }

    // ======================================== FLY_MAX_RPM: the power each speed needs

    /** Runs on plain power at both shooting speeds to see how fast it really goes. */
    private void findMaxRpm() {
        double pollen = maxRpmAt(Config.RPM_POLLEN);
        double nectar = maxRpmAt(Config.RPM_NECTAR);
        Tuned.FLY_MAX_RPM = Math.round((pollen + nectar) / 2);
        results += String.format("Full power would be %.0f rpm\n", Tuned.FLY_MAX_RPM);
    }

    private double maxRpmAt(double wantedRpm) {
        double power = Math.min(1, wantedRpm / Tuned.FLY_MAX_RPM * 12.5 / shooter.volts);
        shooter.flywheel.setPower(power);
        waitForSteadySpeed("Measuring at about " + (int) wantedRpm + " rpm");
        double rpm = averageRpm();
        results += String.format("%.0f%% power gives %.0f rpm\n", power * 100, rpm);
        return rpm / power * 12.5 / shooter.volts;
    }

    private void waitForSteadySpeed(String message) {
        ElapsedTime time = new ElapsedTime();
        double before = 0;
        while (Math.abs(shooter.getRpm() - before) > 30 && time.seconds() < 12) {
            before = shooter.getRpm();
            runFor(0.7, message);
        }
    }

    private double averageRpm() {
        double sum = 0;
        for (int i = 0; i < 50; i++) {
            oneLoop("Averaging");
            sum += shooter.getRpm();
        }
        return sum / 50;
    }

    // ======================================== FLY_P: how hard it pushes when it's too slow

    /** Starts with a strong push and backs off until the speed stops swinging. */
    private void findP() {
        Tuned.FLY_P = 0.006;
        while (!isSmooth()) {
            Tuned.FLY_P *= 0.7;
            stopIf(Tuned.FLY_P < 0.0002,
                    "it never held its speed. Is something rubbing? Is the battery full?");
        }
        double safeP = 0.7 * Tuned.FLY_P;    // a bit gentler still, to be safe
        Tuned.FLY_P = Math.round(safeP * 100000) / 100000.0;
        results += String.format("P %.4f it is\n", Tuned.FLY_P);
    }

    /** Jumps from 80 % to full speed to see if it overshoots or keeps swinging. */
    private boolean isSmooth() {
        double rpm = Config.RPM_POLLEN;
        String message = String.format("Trying P %.4f", Tuned.FLY_P);
        holdSpeed(0.8 * rpm, 2, message);
        double highest = holdSpeed(rpm, 1.5, message)[1];
        double[] atEnd = holdSpeed(rpm, 1, message);

        double over = (highest - rpm) / rpm * 100;
        double swing = (atEnd[1] - atEnd[0]) / rpm * 100;
        results += String.format("P %.4f: goes %.0f %% over, swings %.0f %%\n",
                Tuned.FLY_P, over, swing);
        return over < 4 && swing < 4;
    }

    /** Returns the lowest and the highest speed it saw. */
    private double[] holdSpeed(double rpm, double seconds, String message) {
        double lowest = 99999;
        double highest = 0;
        ElapsedTime time = new ElapsedTime();
        while (time.seconds() < seconds) {
            shooter.setRpm(rpm);
            oneLoop(message);
            lowest = Math.min(lowest, shooter.getRpm());
            highest = Math.max(highest, shooter.getRpm());
        }
        return new double[]{lowest, highest};
    }
}
