package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Tuned;

/** The drop-down bar for flowers. Two 5-turn servos wind up its cords. */
public class FlowerBar {
    private static final double SERVO_TURNS = 5;

    private Servo left = null;       // null = it isn't on the robot
    private Servo right = null;
    private boolean down = false;    // where it should go
    private double isAt = 0;         // where it is: 0 = folded, 1 = down
    private final ElapsedTime loopTimer = new ElapsedTime();

    public FlowerBar(HardwareMap hw) {
        if (!Config.USE_FLOWER_BAR) return;
        left = hw.tryGet(Servo.class, Config.WINCH_L);
        right = hw.tryGet(Servo.class, Config.WINCH_R);
    }

    public boolean installed() {
        return left != null && right != null;
    }

    public void setDown(boolean down) {
        this.down = down && installed();
    }

    public boolean isDown() {
        return down;
    }

    /** Call every loop after START. Both winches move together at an even speed. */
    public void update() {
        double step = Math.min(loopTimer.seconds(), 0.1) / Config.WINCH_TIME;
        loopTimer.reset();
        if (!installed()) return;

        isAt += Range.clip((down ? 1 : 0) - isAt, -step, step);
        double travel = isAt * Tuned.WINCH_TURNS / SERVO_TURNS;
        double leftTravel = Config.WINCH_L_REVERSED ? -travel : travel;
        double rightTravel = Config.WINCH_R_REVERSED ? -travel : travel;
        left.setPosition(Range.clip(Tuned.WINCH_L_UP + leftTravel, 0, 1));
        right.setPosition(Range.clip(Tuned.WINCH_R_UP + rightTravel, 0, 1));
    }
}
