package org.firstinspires.ftc.teamcode.opmodes;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

@Autonomous(name = "CJ Auto BLUE", group = "CJ", preselectTeleOp = "CJ TeleOp")
public class CJAutoBlue extends CJAuto {
    @Override
    protected boolean isRed() {
        return false;
    }
}
