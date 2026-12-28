package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit;
import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Tuned;
import org.firstinspires.ftc.teamcode.util.Motors;

/**
 * The intake roller, and the sweeper that pushes balls up to the shooter.
 *
 * The roller backs up for a moment when it jams, and when you let go, to spit out a 5th ball.
 */
public class Intake {
    private static final double BACKWARDS = -0.7;

    public final DcMotorEx roller;
    public final DcMotorEx sweeper;
    public boolean jammed = false;

    private double lastPower = 0;
    private double backwardsFor = 0;    // seconds
    private final ElapsedTime sinceBackwards = new ElapsedTime();
    private final ElapsedTime strainTime = new ElapsedTime();
    private final ElapsedTime sinceAmps = new ElapsedTime();

    public Intake(HardwareMap hw) {
        roller = Motors.get(hw, Config.INTAKE, Tuned.INTAKE_REVERSED);
        sweeper = Motors.get(hw, Config.SWEEPER, Tuned.SWEEPER_REVERSED);
        // Brake right away so an extra ball doesn't creep into the flywheel
        sweeper.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
    }

    /** + = in, - = out, 0 = off. Call it every loop. */
    public void setRoller(double power) {
        if (power > 0) checkForJam();
        else strainTime.reset();
        if (power == 0 && lastPower > 0) goBackwards(Config.INTAKE_KICK);
        lastPower = power;

        boolean backwards = sinceBackwards.seconds() < backwardsFor;
        if (!backwards) jammed = false;
        roller.setPower(backwards && power >= 0 ? BACKWARDS : power);
    }

    /** If the motor pulls hard for 0.4 seconds, a ball is probably stuck. */
    private void checkForJam() {
        if (Config.INTAKE_JAM_AMPS == 0 || sinceAmps.seconds() < 0.1) return;
        sinceAmps.reset();    // asking for the amps is slow, so only 10 times a second
        if (roller.getCurrent(CurrentUnit.AMPS) < Config.INTAKE_JAM_AMPS) strainTime.reset();
        if (strainTime.seconds() > 0.4) {
            jammed = true;
            strainTime.reset();
            goBackwards(0.25);
        }
    }

    private void goBackwards(double seconds) {
        backwardsFor = seconds;
        sinceBackwards.reset();
    }

    public void setSweeper(double power) {
        sweeper.setPower(power);
    }

    public void stop() {
        lastPower = 0;
        backwardsFor = 0;
        roller.setPower(0);
        sweeper.setPower(0);
    }
}
