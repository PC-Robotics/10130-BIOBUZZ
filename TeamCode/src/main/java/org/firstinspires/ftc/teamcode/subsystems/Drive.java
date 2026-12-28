package org.firstinspires.ftc.teamcode.subsystems;

import com.pedropathing.api.Paths;
import com.pedropathing.drivetrain.DrivePowers;
import com.pedropathing.follower.Follower;
import com.pedropathing.follower.ManualDrive;
import com.pedropathing.math.Pose;
import com.pedropathing.math.Velocity;
import com.pedropathing.paths.Path;
import com.pedropathing.revhub.drivetrains.Mecanum;
import com.pedropathing.utils.Control;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Tuned;
import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.util.Spot;

import java.util.List;

/**
 * The wheels and the odometry. Pedro Pathing does the hard part of tracking where we are and
 * driving us places. The driver's sticks go through here too.
 *
 * Inches and degrees. Heading + = turned left (counter-clockwise).
 */
public class Drive {
    private final Follower follower;
    public final GoBildaPinpointDriver pinpoint;

    // Where the robot is, and how fast it moves on the field (per second)
    public double x;
    public double y;
    public double heading;
    public double speedX;
    public double speedY;
    public double turnSpeed;

    public Drive(HardwareMap hw) {
        follower = Constants.createFollower(hw);    // calibrates the gyro: don't touch the robot
        pinpoint = hw.get(GoBildaPinpointDriver.class, Config.PINPOINT);
    }

    /** Call once every loop. Reads the odometry, then moves the motors. */
    public void update() {
        follower.update();
        if (ok()) {
            readOdometry();
            return;
        }
        // Without odometry, keep the last good spot and don't let it drive itself
        speedX = 0;
        speedY = 0;
        turnSpeed = 0;
        if (!follower.manual()) follower.stop();
    }

    private void readOdometry() {
        Pose pose = follower.pose();
        x = pose.x();
        y = pose.y();
        heading = AngleUnit.normalizeDegrees(Math.toDegrees(pose.heading()));

        Velocity speed = follower.velocity();
        speedX = speed.vx;
        speedY = speed.vy;
        turnSpeed = Math.toDegrees(speed.omega);
    }

    /** False if the Pinpoint is unplugged or has a problem. */
    public boolean ok() {
        Pose pose = follower.pose();
        if (Double.isNaN(pose.x() + pose.y() + pose.heading())) return false;
        return pinpoint.getDeviceStatus() == GoBildaPinpointDriver.DeviceStatus.READY;
    }

    public String status() {
        return ok() ? "OK" : "PROBLEM " + pinpoint.getDeviceStatus();
    }

    public Spot spot() {
        return new Spot(x, y, heading);
    }

    /** "The robot is here." */
    public void setSpot(Spot spot) {
        follower.setPose(toPose(spot));
        x = spot.x;
        y = spot.y;
        heading = spot.heading;
        letDriverTurn();
    }

    // ======================================== driving with the sticks

    /**
     * forward +, right +, turn clockwise +, all from -1 to 1.
     * forwardHeading is the way on the field that "forward" means.
     * For robot-centric driving, give it the robot's own heading.
     */
    public void driveWithSticks(double forward, double right, double turn, double forwardHeading) {
        boolean moving = Math.hypot(forward, right) > 0.05;
        if (Math.abs(turn) > 0.05) letDriverTurn();
        else turn = keepHeading(moving);

        double turned = Math.toRadians(heading - forwardHeading);
        DrivePowers power = ManualDrive.fieldCentric(forward, -right, -turn, turned);
        drive(power.forward(), -power.strafe(), -power.turn());
    }

    /** Robot-centric, and nothing else. */
    public void drive(double forward, double right, double turn) {
        target = null;
        setBrakes(true);
        follower.manual(forward, -right * Tuned.STRAFE_FIX, -turn);
    }

    // ======================================== keeping the heading when nobody turns

    private boolean headingLocked = false;
    private double lockedHeading;
    private boolean turningItself = false;    // a D-pad turn that isn't finished
    private final ElapsedTime sinceTurnStick = new ElapsedTime();

    private void letDriverTurn() {
        headingLocked = false;
        turningItself = false;
        sinceTurnStick.reset();
    }

    /** Turn power (clockwise +) that keeps the robot facing the same way. */
    private double keepHeading(boolean moving) {
        boolean needed = turningItself || (moving && Config.HEADING_HOLD);
        if (!needed || !ok()) {
            headingLocked = false;
            turningItself = false;
            return 0;
        }
        if (!headingLocked) {
            if (sinceTurnStick.seconds() < 0.3) return 0;    // let the last turn roll out first
            headingLocked = true;
            lockedHeading = heading;
        }
        double off = AngleUnit.normalizeDegrees(lockedHeading - heading);
        if (Math.abs(off) < 2 && Math.abs(turnSpeed) < 15) turningItself = false;    // there
        if (Math.abs(off) < 1) return 0;

        double power = Tuned.HEADING_P * off - Tuned.HEADING_D * turnSpeed;
        power = Control.clampBrakingPower(power, turnSpeed, 0.3);    // brake gently
        return -Range.clip(power, -0.6, 0.6);
    }

    /** Turns to the next side of the field by itself: 0, 90, 180 or -90. */
    public void turnToNextSide(boolean left) {
        double from = turningItself ? lockedHeading : heading;    // pressed twice = two sides
        double side = left ? Math.floor((from + 100) / 90) : Math.ceil((from - 100) / 90);
        lockedHeading = side * 90;
        headingLocked = true;
        turningItself = true;
    }

    // ======================================== driving by itself

    private Spot target = null;
    private double timeLimit;
    private final ElapsedTime moveTime = new ElapsedTime();

    /** Drives to a spot and stays there. Call it once, then wait for arrived(). Speed 0 to 1. */
    public void goTo(Spot spot, double speed) {
        Pose from = follower.pose();
        Pose to = toPose(spot);
        startMove(spot, from.distance(to), speed);
        if (from.distance(to) < 2) {
            follower.hold(to);    // almost there: only a nudge or a turn
        } else {
            follow(Paths.line(from, to).linear(from, to, 0.8), speed);
        }
    }

    /** One smooth curve through all of these without stopping. It ends at the last one. */
    public void goThrough(List<Spot> spots, double speed) {
        Spot last = spots.get(spots.size() - 1);
        if (spots.size() == 1) {
            goTo(last, speed);
            return;
        }
        Pose[] poses = new Pose[spots.size() + 1];
        poses[0] = follower.pose();
        for (int i = 0; i < spots.size(); i++) {
            poses[i + 1] = toPose(spots.get(i));
        }
        Path path = Paths.through(poses).linear(poses[0], toPose(last), 0.8);
        startMove(last, path.curve.length(), speed);
        follow(path, speed);
    }

    private void follow(Path path, double speed) {
        double limit = Range.clip(speed * safeSpeed(), 0.1, 1);
        if (limit < 1) path = path.with(Constants.foresight.maxPathSpeed.at(limit));
        follower.follow(path);
    }

    private void startMove(Spot spot, double inches, double speed) {
        target = spot;
        timeLimit = 1 + secondsFor(inches, spot.heading, speed);
        moveTime.reset();
    }

    /** About how long it takes to drive somewhere from here. */
    public double secondsTo(Spot spot, double speed) {
        return secondsFor(spot().distanceTo(spot), spot.heading, speed);
    }

    private double secondsFor(double inches, double newHeading, double speed) {
        double turn = Math.abs(AngleUnit.normalizeDegrees(newHeading - heading));
        return 1 + inches / (45 * speed * safeSpeed()) + turn / 180;
    }

    /** Half speed until Pedro is tuned. */
    private static double safeSpeed() {
        return Tuned.PEDRO_TUNED ? 1 : 0.5;
    }

    /** True once it's there and stopped, or out of time so one bad move can't freeze Auto. */
    public boolean arrived() {
        if (target == null || moveTime.seconds() > timeLimit) return true;
        boolean close = target.distanceTo(spot()) < 1.5;
        boolean straight = Math.abs(AngleUnit.normalizeDegrees(target.heading - heading)) < 4;
        boolean stopped = Math.hypot(speedX, speedY) < 3;
        return close && straight && stopped;
    }

    // ======================================== standing still

    /** Holds our spot and pushes back if someone bumps us. Call it every loop. */
    public void holdPosition() {
        target = null;
        // Faster than 8 inches per second = still sliding, so it waits for that first
        ManualDrive.driveOrHold(follower, DrivePowers.zero(), 0.05, 8);
    }

    public void stop() {
        target = null;
        follower.stop();
    }

    /** Wheels loose, so you can push the robot by hand. The sticks put the brakes back on. */
    public void letGo() {
        setBrakes(false);
        stop();
    }

    private void setBrakes(boolean on) {
        ((Mecanum) follower.drivetrain).config.manualBrakeMode.set(on);
    }

    private static Pose toPose(Spot spot) {
        return new Pose(spot.x, spot.y, Math.toRadians(spot.heading));
    }
}
