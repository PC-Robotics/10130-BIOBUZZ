package org.firstinspires.ftc.teamcode.opmodes;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

@Autonomous(name = "CJ Auto RED", group = "CJ", preselectTeleOp = "CJ TeleOp")
public class CJAutoRed extends CJAuto {
    @Override
    protected boolean isRed() {
        return true;
    }
}
