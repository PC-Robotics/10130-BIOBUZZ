package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.PwmControl;
import com.qualcomm.robotcore.hardware.ServoImplEx;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Tuned;

/**
 * The turret: two 300 degree goBILDA servos, geared 1:1. 0 = straight ahead, + = left.
 *
 * Servos can't tell us where they are, so "angle" is just where we told them to go.
 * Nothing moves until start(), since robots aren't allowed to move before the match.
 */
public class Turret {
    private static final double SMALLEST_STEP = 0.15;    // degrees. These servos can't do less

    private final ServoImplEx servoA;
    private final ServoImplEx servoB;
    private boolean useA = false;
    private boolean useB = false;

    public double angle = 0;
    private double speed = 0;        // degrees per second
    private double sentAngle = 0;    // what the servos were told last

    public Turret(HardwareMap hw) {
        servoA = hw.get(ServoImplEx.class, Config.TURRET_A);
        servoB = hw.get(ServoImplEx.class, Config.TURRET_B);
        servoA.setPwmRange(new PwmControl.PwmRange(500, 2500));    // the servos' full travel
        servoB.setPwmRange(new PwmControl.PwmRange(500, 2500));
    }

    /** Call right after START: switches the servos on and swings to the middle. */
    public void start() {
        useServos(Config.USE_SERVO_A, Config.USE_SERVO_B);
    }

    /** Chooses which servos hold the turret. A servo that's off goes limp. */
    public void useServos(boolean a, boolean b) {
        useA = a;
        useB = b;
        if (a) servoA.setPwmEnable();
        else servoA.setPwmDisable();
        if (b) servoB.setPwmEnable();
        else servoB.setPwmDisable();
        setAngle(angle);
    }

    // ======================================== turning

    /** Go to an angle as fast as the servos can. */
    public void setAngle(double target) {
        speed = 0;
        angle = limit(target);
        moveServos();
    }

    /**
     * Swing to an angle with a soft start and a soft stop. Call it every loop.
     * targetSpeed is how fast the target itself moves (degrees per second, 0 if it stands still).
     * With it the turret keeps up with a moving goal instead of trailing behind.
     */
    public void moveToward(double target, double targetSpeed, double loopTime) {
        double off = limit(target) - angle;

        // The fastest it may go and still stop in time
        double catchUp = Math.sqrt(1.6 * Config.TURRET_ACCEL * Math.abs(off));
        catchUp = Math.min(catchUp, Math.abs(off) / loopTime);
        double wanted = targetSpeed + Math.signum(off) * catchUp;
        wanted = Range.clip(wanted, -Config.TURRET_SPEED, Config.TURRET_SPEED);

        double change = Config.TURRET_ACCEL * loopTime;
        speed += Range.clip(wanted - speed, -change, change);
        angle = limit(angle + speed * loopTime);

        // Talking to a servo takes time, so skip steps too small for it to make
        if (Math.abs(angle - sentAngle) >= SMALLEST_STEP) moveServos();
    }

    /** How far it can turn each way. */
    public double reach() {
        double offsetA = useA ? Math.abs(Tuned.SERVO_A_OFFSET) : 0;
        double offsetB = useB ? Math.abs(Tuned.SERVO_B_OFFSET) : 0;
        double travel = 0.5 - Math.max(offsetA, offsetB);    // an offset uses some of it up
        return Math.min(Config.TURRET_LIMIT, travel * Tuned.SERVO_RANGE);
    }

    public double limit(double degrees) {
        return Range.clip(degrees, -reach(), reach());
    }

    // ======================================== the servos

    private void moveServos() {
        sentAngle = angle;
        if (useA) servoA.setPosition(positionA());
        if (useB) servoB.setPosition(positionB());
    }

    private double positionA() {
        return position(Config.SERVO_A_REVERSED, Tuned.SERVO_A_OFFSET);
    }

    private double positionB() {
        return position(Config.SERVO_B_REVERSED, Tuned.SERVO_B_OFFSET);
    }

    private double position(boolean servoReversed, double offset) {
        double turn = angle / Tuned.SERVO_RANGE;
        if (servoReversed) turn = -turn;
        if (Config.TURRET_REVERSED) turn = -turn;
        return Range.clip(0.5 + turn + offset, 0, 1);
    }

    /** "Where it points now is straight ahead." Only for the servos that are on. */
    public void setMiddleHere() {
        if (useA) Tuned.SERVO_A_OFFSET = positionA() - 0.5;
        if (useB) Tuned.SERVO_B_OFFSET = positionB() - 0.5;
        setAngle(0);
    }
}
