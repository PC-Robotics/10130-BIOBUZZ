package org.firstinspires.ftc.teamcode.util;

import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;

/** Small helpers for motors. */
public class Motors {

    /** Gets a motor from the configuration and sets which way it turns. */
    public static DcMotorEx get(HardwareMap hw, String name, boolean reversed) {
        DcMotorEx motor = hw.get(DcMotorEx.class, name);
        motor.setDirection(direction(reversed));
        return motor;
    }

    public static DcMotorSimple.Direction direction(boolean reversed) {
        return reversed ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD;
    }
}
