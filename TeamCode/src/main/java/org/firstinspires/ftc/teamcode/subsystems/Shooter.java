package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Tuned;
import org.firstinspires.ftc.teamcode.util.Motors;

/**
 * The flywheel, and the sizer servo that makes room for pollen or nectar.
 *
 * With the motor's encoder wire plugged in, the flywheel holds its own speed. If the wire falls
 * out it still works, we just give it the power that speed normally takes.
 */
public class Shooter {
    private static final double TICKS_PER_TURN = 28;    // 6000 rpm goBILDA motor

    public final DcMotorEx flywheel;
    public final Servo sizer;
    private final VoltageSensor battery;

    public double targetRpm = 0;
    public double volts;
    public boolean nectar = false;    // false = pollen

    private double sentPower = 0;
    private final ElapsedTime sinceNewSpeed = new ElapsedTime();
    private final ElapsedTime sinceVolts = new ElapsedTime();

    public Shooter(HardwareMap hw) {
        flywheel = Motors.get(hw, Config.FLYWHEEL, Tuned.FLYWHEEL_REVERSED);
        flywheel.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);    // we do the speed control here
        flywheel.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        sizer = hw.get(Servo.class, Config.SIZER);
        battery = hw.voltageSensor.iterator().next();
        volts = battery.getVoltage();
    }

    // ======================================== the flywheel

    /** Keeps the flywheel at this speed. 0 = off. Call it every loop. */
    public void setRpm(double rpm) {
        readBattery();
        if (Math.abs(rpm - targetRpm) > 300) sinceNewSpeed.reset();
        targetRpm = rpm;
        setPower(rpm > 0 ? powerFor(rpm) : 0);
    }

    public void readBattery() {
        if (sinceVolts.seconds() < 0.25) return;    // asking is slow, so only 4 times a second
        sinceVolts.reset();
        volts = battery.getVoltage();
    }

    private double powerFor(double rpm) {
        // Start with what this speed usually takes on this battery, plus extra if we're slow
        double power = rpm / Tuned.FLY_MAX_RPM * 12.5 / volts;
        if (encoderWorks()) power += Tuned.FLY_P * (rpm - getRpm());
        return Range.clip(power, 0, 1);
    }

    private void setPower(double power) {
        // Talking to a motor takes time, so don't bother with changes too small to matter
        if (power > 0 && Math.abs(power - sentPower) < 0.01) return;
        flywheel.setPower(power);
        sentPower = power;
    }

    /** The real speed. 0 if the encoder wire isn't plugged in. */
    public double getRpm() {
        return flywheel.getVelocity() * 60 / TICKS_PER_TURN;
    }

    public boolean encoderWorks() {
        return getRpm() > 300;
    }

    /** With an encoder we know it's at speed. Without one we just give it enough time. */
    public boolean isReady() {
        if (targetRpm <= 0) return false;
        if (!encoderWorks()) return sinceNewSpeed.seconds() > Config.SPINUP_TIME;
        return Math.abs(getRpm() - targetRpm) < Config.RPM_TOLERANCE * targetRpm;
    }

    // ======================================== which speed

    /** For when we don't know how far the goal is. */
    public double presetRpm() {
        return nectar ? Config.RPM_NECTAR : Config.RPM_POLLEN;
    }

    public double rpmForDistance(double inches) {
        return ShotTable.lookUp(speeds(), inches);
    }

    /** Makes every distance a bit faster or slower, for the ball that's selected now. */
    public void addToAllSpeeds(double rpm) {
        for (double[] row : speeds()) row[1] += rpm;
    }

    private double[][] speeds() {
        return nectar ? Tuned.SHOTS_NECTAR : Tuned.SHOTS_POLLEN;
    }

    // ======================================== the sizer

    public void setNectar(boolean on) {
        nectar = on;
        sizer.setPosition(on ? Tuned.SIZER_NECTAR : Tuned.SIZER_POLLEN);
    }
}
