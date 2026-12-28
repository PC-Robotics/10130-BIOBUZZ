package org.firstinspires.ftc.teamcode.pedro;

import com.pedropathing.algorithm.Foresight;
import com.pedropathing.algorithm.ForesightConfig;
import com.pedropathing.controllers.Controller;
import com.pedropathing.drivetrain.Drivetrain;
import com.pedropathing.follower.Follower;
import com.pedropathing.localization.Localizer;
import com.pedropathing.math.Matrix;
import com.pedropathing.math.Vector2D;
import com.pedropathing.revhub.drivetrains.Mecanum;
import com.pedropathing.revhub.drivetrains.MecanumConfig;
import com.pedropathing.revhub.localizers.PinpointConfig;
import com.pedropathing.revhub.localizers.PinpointLocalizer;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Tuned;
import org.firstinspires.ftc.teamcode.util.Motors;
import org.firstinspires.ftc.teamcode.util.SavedTuning;

/** Tells Pedro Pathing about our robot. Nothing to type here: the numbers come from Tuned. */
public class Constants {

    /** The settings in use now. Drive uses them to change the speed of a single path. */
    public static ForesightConfig foresight;

    public static Follower createFollower(HardwareMap hw) {
        foresight = foresight();
        return new Follower(localizer(hw), drivetrain(hw), new Foresight(foresight));
    }

    public static Drivetrain drivetrain(HardwareMap hw) {
        return new Mecanum(hw, new MecanumConfig(c -> {
            c.frontLeftName.set(Config.FL);
            c.frontRightName.set(Config.FR);
            c.backLeftName.set(Config.BL);
            c.backRightName.set(Config.BR);
            c.frontLeftDirection.set(Motors.direction(Tuned.FL_REVERSED));
            c.frontRightDirection.set(Motors.direction(Tuned.FR_REVERSED));
            c.backLeftDirection.set(Motors.direction(Tuned.BL_REVERSED));
            c.backRightDirection.set(Motors.direction(Tuned.BR_REVERSED));
        }));
    }

    public static Localizer localizer(HardwareMap hw) {
        return new PinpointLocalizer(hw, new PinpointConfig(c -> {
            c.name.set(Config.PINPOINT);
            c.podType.set(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
            c.xPodOffset.set(Tuned.FORWARD_POD_LEFT);
            c.yPodOffset.set(Tuned.SIDE_POD_FRONT);
            c.xPodDirection.set(podDirection(Tuned.FORWARD_POD_REVERSED));
            c.yPodDirection.set(podDirection(Tuned.SIDE_POD_REVERSED));
            c.globalDistanceUnit.set(DistanceUnit.INCH);
            c.offsetUnits.set(DistanceUnit.INCH);
        }));
    }

    public static GoBildaPinpointDriver.EncoderDirection podDirection(boolean reversed) {
        return reversed ? GoBildaPinpointDriver.EncoderDirection.REVERSED
                : GoBildaPinpointDriver.EncoderDirection.FORWARD;
    }

    /** How Pedro follows a path. "Far" and "close" switch at 2.5 inches off the path. */
    public static ForesightConfig foresight() {
        return new ForesightConfig(c -> {
            c.maxAchievableForwardVelocity.set(Tuned.FORWARD_TOP_SPEED);
            c.maxAchievableStrafeVelocity.set(Tuned.SIDE_TOP_SPEED);
            c.naturalForwardDeceleration.set(Tuned.FORWARD_COAST);
            c.naturalStrafeDeceleration.set(Tuned.SIDE_COAST);

            c.headingFeedback.set(Controller.proportional(Tuned.TURN_P));
            c.forwardTranslational.set(farAndClose(Tuned.FORWARD_P_FAR, Tuned.FORWARD_P_CLOSE));
            c.strafeTranslational.set(farAndClose(Tuned.SIDE_P_FAR, Tuned.SIDE_P_CLOSE));

            c.headingBrakeCoefficients.set(
                    Vector2D.cartesian(Tuned.TURN_BRAKE, Tuned.TURN_BRAKE_SQ));
            c.linearBrakeCoefficients.set(
                    Matrix.diag(Tuned.FORWARD_BRAKE, Tuned.SIDE_BRAKE));
            c.quadraticBrakeCoefficients.set(
                    Matrix.diag(Tuned.FORWARD_BRAKE_SQ, Tuned.SIDE_BRAKE_SQ));

            c.coast.set(Controller.proportionalFeedforward(Tuned.COAST_POWER));
            c.brake.set(Controller.proportionalFeedforward(Tuned.BRAKE_POWER));
        });
    }

    private static Controller farAndClose(double far, double close) {
        return Controller.piecewise(Controller.proportional(close))
                .put(2.5, Controller.proportional(far));
    }

    /** Pedro's Foresight tuner calls this when it's done. */
    public static void saveForesight(
            double forwardTopSpeed, double sideTopSpeed, double forwardCoast, double sideCoast,
            double turnP, double turnBrake, double turnBrakeSq,
            double forwardBrake, double forwardBrakeSq, double sideBrake, double sideBrakeSq,
            double forwardPFar, double forwardPClose, double sidePFar, double sidePClose,
            double coastPower, double brakePower) {
        SavedTuning.load();
        Tuned.FORWARD_TOP_SPEED = forwardTopSpeed;
        Tuned.SIDE_TOP_SPEED = sideTopSpeed;
        Tuned.FORWARD_COAST = forwardCoast;
        Tuned.SIDE_COAST = sideCoast;
        Tuned.TURN_P = turnP;
        Tuned.TURN_BRAKE = turnBrake;
        Tuned.TURN_BRAKE_SQ = turnBrakeSq;
        Tuned.FORWARD_BRAKE = forwardBrake;
        Tuned.FORWARD_BRAKE_SQ = forwardBrakeSq;
        Tuned.SIDE_BRAKE = sideBrake;
        Tuned.SIDE_BRAKE_SQ = sideBrakeSq;
        Tuned.FORWARD_P_FAR = forwardPFar;
        Tuned.FORWARD_P_CLOSE = forwardPClose;
        Tuned.SIDE_P_FAR = sidePFar;
        Tuned.SIDE_P_CLOSE = sidePClose;
        Tuned.COAST_POWER = coastPower;
        Tuned.BRAKE_POWER = brakePower;

        // The same knowledge for driving with the sticks (there it's per degree, and gentler)
        Tuned.HEADING_P = Math.toRadians(turnP / 2);
        Tuned.HEADING_D = Tuned.HEADING_P * turnBrake;
        Tuned.STRAFE_FIX = Range.clip(forwardTopSpeed / sideTopSpeed, 1, 1.4);

        Tuned.PEDRO_TUNED = true;
        SavedTuning.save();
    }
}
