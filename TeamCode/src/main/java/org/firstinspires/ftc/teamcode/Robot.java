package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.teamcode.subsystems.Aim;
import org.firstinspires.ftc.teamcode.subsystems.Drive;
import org.firstinspires.ftc.teamcode.subsystems.FlowerBar;
import org.firstinspires.ftc.teamcode.subsystems.Intake;
import org.firstinspires.ftc.teamcode.subsystems.Shooter;
import org.firstinspires.ftc.teamcode.subsystems.Turret;
import org.firstinspires.ftc.teamcode.subsystems.Vision;
import org.firstinspires.ftc.teamcode.util.MatchLog;
import org.firstinspires.ftc.teamcode.util.SavedTuning;
import org.firstinspires.ftc.teamcode.util.Spot;

import java.util.ArrayList;
import java.util.List;

/**
 * The whole robot in one place.
 *
 * Programs just say what they want (autoAim, spinUp, drive.goTo ...) and call update() every
 * loop. update() reads the sensors, then takes care of the wheels, turret and flywheel.
 */
public class Robot {
    public final Drive drive;
    public final Intake intake;
    public final Shooter shooter;
    public final Turret turret;
    public final Vision vision;
    public final FlowerBar flowerBar;
    public final Aim aim = new Aim();
    public final MatchLog log = new MatchLog();

    // ---------------------------------------- what the program wants

    public boolean red = true;              // our alliance
    public boolean autoAim = false;         // turret and flywheel speed follow the goal
    public boolean handAim = false;         // the aim stick is pushed: it wins over autoAim
    public boolean spinUp = false;          // flywheel at shooting speed
    public boolean idleSpin = true;         // flywheel turns slowly between shots
    public double rpmTrim = 0;              // extra rpm from the D-pad
    public double fixedRpm = 0;             // for CJ Shot Tuner: use exactly this speed (0 = don't)

    // ---------------------------------------- how it's going

    public double loopTime = 0.02;          // seconds
    public final int savedNumbers;          // how many tuned numbers it found on the robot

    private final List<LynxModule> hubs;
    private final ElapsedTime loopTimer = new ElapsedTime();
    private final ElapsedTime sinceStart = new ElapsedTime();

    public Robot(HardwareMap hw) {
        savedNumbers = SavedTuning.load();    // first, because everything below uses them

        // Read each hub once per loop instead of every time we ask for something. Way faster
        hubs = hw.getAll(LynxModule.class);
        for (LynxModule hub : hubs) {
            hub.setBulkCachingMode(LynxModule.BulkCachingMode.MANUAL);
        }

        drive = new Drive(hw);
        intake = new Intake(hw);
        shooter = new Shooter(hw);
        turret = new Turret(hw);
        vision = new Vision(hw);
        flowerBar = new FlowerBar(hw);
    }

    // ======================================== every loop

    /** Call right after START. The turret swings to the middle. */
    public void start() {
        turret.start();
        shooter.setNectar(false);
        vision.start();
        loopTimer.reset();
        sinceStart.reset();
        lastSpot = null;    // we're about to move, so the spot Auto saved is out of date
    }

    /** Call once in every loop after START. */
    public void update() {
        readSensors();
        // The turret is still swinging to the middle in the first second: ignore the camera
        if (sinceStart.seconds() > 1) vision.update(red);

        aim.update(drive, turret, vision, aimTrim(), loopTime);
        if (aimingItself()) followGoal();
        shooter.setRpm(wantedRpm());
        flowerBar.update();
        log.update(this);
    }

    /** Call in every loop before START: only looks, nothing moves. */
    public void updateSensorsOnly() {
        readSensors();
        vision.update(red);
    }

    private void readSensors() {
        loopTime = Range.clip(loopTimer.seconds(), 0.001, 0.1);
        loopTimer.reset();
        for (LynxModule hub : hubs) hub.clearBulkCache();
        drive.update();
    }

    public void stop() {
        spinUp = false;
        idleSpin = false;
        drive.stop();
        intake.stop();
        shooter.setRpm(0);
        log.close();
    }

    // ======================================== flywheel and turret

    private double wantedRpm() {
        if (!spinUp) return idleSpin ? Config.RPM_IDLE : 0;
        if (fixedRpm > 0) return fixedRpm;
        if (autoAim && aim.goalSeen) return shooter.rpmForDistance(aim.range) + rpmTrim;
        return shooter.presetRpm() + rpmTrim;
    }

    private void followGoal() {
        if (stillSearching()) {
            search();
            return;
        }
        searchStep = 0;
        if (goalOutOfReach()) {
            // Can't reach it, so wait at the closest end instead of swinging back and forth
            double end = turret.angle > 0 ? turret.reach() : -turret.reach();
            turret.moveToward(end, 0, loopTime);
        } else {
            turret.moveToward(aim.angle, aim.angleSpeed, loopTime);
        }
    }

    // Degrees away from where we think the goal is: close to it first, then all the way around
    private static final double[] SEARCH_ANGLES = {0, 40, -40, -80, -120, -160, 160, 120, 80};
    private int searchStep = 0;
    private final ElapsedTime sinceArrived = new ElapsedTime();

    /** Checks one angle at a time, pausing at each so the picture isn't blurry. */
    private void search() {
        double target = aim.angle + SEARCH_ANGLES[searchStep];
        double lookAt = turret.limit(AngleUnit.normalizeDegrees(target));
        turret.moveToward(lookAt, 0, loopTime);

        boolean there = Math.abs(turret.angle - lookAt) < 2 && sinceStart.seconds() > 1.5;
        if (!there) sinceArrived.reset();
        if (sinceArrived.seconds() > 0.4) {
            searchStep = (searchStep + 1) % SEARCH_ANGLES.length;
        }
    }

    // ======================================== questions

    /** The turret follows the goal right now. */
    public boolean aimingItself() {
        return autoAim && !handAim;
    }

    /** Flywheel at speed, turret on the goal, and the robot isn't spinning fast. */
    public boolean readyToShoot() {
        if (!spinUp || !shooter.isReady()) return false;
        if (!aimingItself()) return true;    // aimed by hand: the operator decides
        return onTarget() && !stillSearching() && Math.abs(drive.turnSpeed) < 60;
    }

    /** A shot would land close enough to the middle of the goal. */
    public boolean onTarget() {
        return Math.abs(aim.missBy()) < Config.AIM_OK;
    }

    /** The goal is behind us, where the turret can't turn to. */
    public boolean goalOutOfReach() {
        return !stillSearching() && Math.abs(aim.angle) > turret.reach() + 2;
    }

    /** The camera hasn't found the goal yet, so we're not really sure where we are. */
    public boolean stillSearching() {
        return aim.lost && !aim.goalSeen && vision.ok && aimingItself();
    }

    /** Turn power (clockwise +) that brings the goal to where the turret reaches it easily. */
    public double turnToFaceGoal() {
        double tooFar = Math.abs(aim.angle) - Config.EASY_REACH;
        if (tooFar <= 0 || !drive.ok()) return 0;
        double power = Math.min(0.6, 0.12 + 0.01 * tooFar);
        return aim.angle > 0 ? -power : power;    // goal on the left: turn left
    }

    /** Everything that's wrong right now. Empty = all good. */
    public List<String> problems() {
        List<String> problems = new ArrayList<>();
        if (!drive.ok()) problems.add("ODOMETRY: " + drive.status() + ". OPTIONS = robot-centric");
        if (!vision.problem().isEmpty()) problems.add(vision.problem());
        if (intake.jammed) problems.add("INTAKE JAM, it reverses by itself");
        if (shooter.volts < 11 && !spinUp) {
            problems.add(String.format("BATTERY LOW: %.1f V", shooter.volts));
        }
        return problems;
    }

    // ======================================== corrections from the operator

    public double aimTrim() {
        return red ? Tuned.AIM_TRIM_RED : Tuned.AIM_TRIM_BLUE;
    }

    /** Aim this much more to the left (+) or right (-) from now on. */
    public void changeAimTrim(double degrees) {
        if (red) Tuned.AIM_TRIM_RED += degrees;
        else Tuned.AIM_TRIM_BLUE += degrees;
    }

    /** Keeps the aim and speed corrections for the next matches too. */
    public void keepTrims() {
        shooter.addToAllSpeeds(rpmTrim);
        rpmTrim = 0;
        SavedTuning.save();
    }

    // ======================================== where we are

    /** Tells the robot where it is. The turret stays on the goal, since the goal didn't move. */
    public void setSpot(Spot spot) {
        aim.odometryJumps(drive.spot(), spot);
        drive.setSpot(spot);
    }

    /** Spots are written for red. This gives the same spot for our alliance. */
    public Spot forUs(Spot redSpot) {
        return red ? redSpot : redSpot.turnedAround();
    }

    /** The field heading that points straight away from our drivers. */
    public double driverForward() {
        return red ? 0 : 180;
    }

    // ======================================== from Auto to TeleOp

    // Static: these stay when one program ends and the next one starts
    private static Spot lastSpot = null;
    private static Aim lastAim;
    private static boolean lastRed;
    private static long lastTime;

    /** Auto calls this every loop, so TeleOp knows where we are even if Auto was stopped. */
    public void saveForTeleOp() {
        lastSpot = drive.spot();
        lastAim = aim;
        lastRed = red;
        lastTime = System.nanoTime();
    }

    /** True if Auto ran in the last 3 minutes. Then our side, our spot and the goal are set. */
    public boolean loadFromAuto() {
        double secondsAgo = (System.nanoTime() - lastTime) / 1e9;
        if (lastSpot == null || secondsAgo > 180) return false;
        red = lastRed;
        drive.setSpot(lastSpot);
        aim.copyGoal(lastAim);
        return true;
    }
}
