package org.firstinspires.ftc.teamcode.pedro;

import com.pedropathing.algorithm.Foresight;
import com.pedropathing.drivetrain.Drivetrain;
import com.pedropathing.localization.Localizer;
import com.pedropathing.tuning.autotune.Procedure;
import com.pedropathing.tuning.autotune.Tuner;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.teamcode.pedro.procedures.ForesightTuner;
import org.firstinspires.ftc.teamcode.pedro.procedures.Tests;
import org.firstinspires.ftc.teamcode.util.SavedTuning;

/**
 * Pedro's tuning page: connect to the robot's WiFi and open http://192.168.43.1:10158
 * Run CJ Drive Tuner first. "1 Foresight" saves its results on the robot by itself.
 */
public class Tuning {

    @Tuner(name = "1 Foresight")
    public static Procedure foresight() {
        return new ForesightTuner(Tuning::localizer, Tuning::drivetrain);
    }

    @Tuner(name = "2 Tests")
    public static Procedure tests() {
        return new Tests(Tuning::drivetrain, Tuning::localizer,
                () -> new Foresight(Constants.foresight()));
    }

    // load() first, so these two use the motor directions and pod places that were found
    private static Localizer localizer(HardwareMap hw) {
        SavedTuning.load();
        return Constants.localizer(hw);
    }

    private static Drivetrain drivetrain(HardwareMap hw) {
        SavedTuning.load();
        return Constants.drivetrain(hw);
    }
}
