package org.firstinspires.ftc.teamcode.subsystems;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Tuned;
import org.firstinspires.ftc.teamcode.util.Spot;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Keeps track of where our goal is on the field, so the turret can point at it from anywhere,
 * even when the camera can't see it.
 *
 * 1. When the camera sees the goal, we work out where it is on the field and remember it.
 * 2. If it looks like we're aiming at the CELL that's down, the HIVE tipped, so we switch.
 * 3. As the robot drives and turns, the odometry tells us where to point.
 *
 * Small odometry errors sort themselves out, since every new picture corrects the goal's place.
 */
public class Aim {

    // The goal's place on the field, as far as we know
    public double goalX;
    public double goalY;
    public boolean goalSeen = false;    // the camera has really seen it, so it isn't a guess

    // True if we have no idea where we are. Then it looks around until it sees the goal
    public boolean lost = false;

    // How to point at it
    public double range;                // inches from the turret to the goal
    public double angle;                // turret angle that points at it (can be out of reach)
    public double angleSpeed;           // how fast that angle changes, degrees per second
    public double offBy;                // how many degrees the turret is away from it right now

    private double hiveY;               // the middle of our HIVE, between its two CELLS
    private double realTurretAngle;     // where the turret really is: a bit behind what we tell it

    /** Start of the match: the goal is the CELL that starts up. Red: the crowd's side. */
    public void reset(boolean red) {
        goalX = red ? Config.HIVE.x : Config.HIVE.turnedAround().x;
        hiveY = red ? Config.HIVE.y : Config.HIVE.turnedAround().y;
        goalY = red ? hiveY - Config.CELL_OUT : hiveY + Config.CELL_OUT;
        goalSeen = false;
    }

    /** Use what an earlier program found out about the goal. */
    public void copyGoal(Aim earlier) {
        goalX = earlier.goalX;
        goalY = earlier.goalY;
        hiveY = earlier.hiveY;
        goalSeen = earlier.goalSeen;
        nearest = earlier.nearest;
        farthest = earlier.farthest;
    }

    /** The HIVE tipped, so aim at the other CELL. It's the same distance out on the other side. */
    public void switchCell() {
        doubts = 0;
        clearPlace = null;
        if (lost) goalSeen = false;    // no idea which way that is, so look around for it
        else if (goalY > hiveY) goalY -= 2 * Config.CELL_OUT;
        else goalY += 2 * Config.CELL_OUT;
    }

    /** The odometry gets corrected. Seen from the robot, the goal stays where it is. */
    public void odometryJumps(Spot before, Spot after) {
        lastSecond.clear();
        clearPlace = null;
        if (!goalSeen) return;
        double turn = Math.toRadians(after.heading - before.heading);
        double dx = goalX - before.x;
        double dy = goalY - before.y;
        goalX = after.x + dx * Math.cos(turn) - dy * Math.sin(turn);
        goalY = after.y + dx * Math.sin(turn) + dy * Math.cos(turn);
    }

    /** Robot calls this every loop. trim = aim this many degrees left (+) of the goal. */
    public void update(Drive drive, Turret turret, Vision vision, double trim, double loopTime) {
        double lag = Math.max(Tuned.TURRET_LAG, 0.001);
        realTurretAngle += (turret.angle - realTurretAngle) * (1 - Math.exp(-loopTime / lag));
        remember(drive);

        boolean sharp = Math.abs(drive.turnSpeed) < 90;    // turning fast smears the picture
        if (vision.newPicture && sharp) {
            if (vision.seen) learnFrom(vision);
            else nothingSeen(drive);
        }
        pointAtGoal(drive, trim);
    }

    // ======================================== 1. from a picture to a place on the field

    private void learnFrom(Vision vision) {
        Moment then = momentOf(vision.pictureTime);    // the picture is a little old
        double robot = Math.toRadians(then.heading);
        double toCell = Math.toRadians(then.heading + then.turretAngle + vision.angle);

        double turretX = then.x - Config.TURRET_BACK * Math.cos(robot);
        double turretY = then.y - Config.TURRET_BACK * Math.sin(robot);
        double x = turretX + vision.range * Math.cos(toCell);
        double y = turretY + vision.range * Math.sin(toCell);

        boolean isDown = vision.height < Tuned.GOAL_HEIGHT - 10;    // much lower than the goal
        if (isDown) {
            clearPictures = 0;
            if (isWhereWeAim(x, y)) doubt(4);
            else doubts = 0;    // the other one is down, so we have the right one
            return;
        }
        itsTheGoal(x, y, vision.trust);
        clearPictures++;
        if (clearPictures >= 8) sawItClearly(then);
    }

    private boolean isWhereWeAim(double x, double y) {
        return Math.hypot(x - goalX, y - goalY) < 10;
    }

    private double newX;
    private double newY;
    private int sightings = 0;    // how often in a row the goal was at that new place

    private void itsTheGoal(double x, double y, double trust) {
        doubts = 0;
        if (goalSeen && isWhereWeAim(x, y)) {
            goalX += 0.25 * trust * (x - goalX);    // the same place: blend it in
            goalY += 0.25 * trust * (y - goalY);
            sightings = 0;
            return;
        }
        // Not where we expected. The HIVE tipped or it's a bad picture, so wait for 3 in a row
        boolean samePlace = Math.hypot(x - newX, y - newY) < 10;
        sightings = samePlace ? sightings + 1 : 1;
        newX = x;
        newY = y;
        if (sightings >= 3) {
            goalX = x;
            goalY = y;
            goalSeen = true;
            sightings = 0;
        }
    }

    // ======================================== 2. did the HIVE tip?

    private int doubts = 0;              // grows while it looks like we aim at the wrong CELL
    private int clearPictures = 0;       // pictures of the goal in a row
    private Moment clearPlace = null;    // the last place where the camera saw it clearly
    private double nearest = 99;         // the nearest and farthest goal it ever saw clearly
    private double farthest = 0;

    private void doubt(int howMuch) {
        doubts += howMuch;
        if (doubts >= 12) switchCell();
    }

    private void sawItClearly(Moment then) {
        clearPlace = then;
        nearest = Math.min(nearest, range);
        farthest = Math.max(farthest, range);
    }

    /** We're pointed right at the goal and should see it, but we don't. That's suspicious. */
    private void nothingSeen(Drive drive) {
        clearPictures = 0;
        boolean onIt = Math.abs(offBy) < 5;
        if (onIt && (sawItFromHere(drive) || inFrontOfGoal(drive))) doubt(1);
    }

    private boolean sawItFromHere(Drive drive) {
        return clearPlace != null
                && Math.hypot(drive.x - clearPlace.x, drive.y - clearPlace.y) < 4;
    }

    /** From behind you can't see the tags, and from too close the goal is above the picture. */
    private boolean inFrontOfGoal(Drive drive) {
        boolean ourSide = goalX < 72 ? drive.x < goalX : drive.x > goalX;    // 72 = the middle
        boolean inFront = goalY < hiveY ? drive.y < goalY + 5 : drive.y > goalY - 5;
        boolean goodDistance = range > nearest + 2 && range < Math.min(farthest, 70);
        return !lost && ourSide && inFront && goodDistance;
    }

    // ======================================== 3. from the place on the field to a turret angle

    private void pointAtGoal(Drive drive, double trim) {
        double robot = Math.toRadians(drive.heading);
        double turretX = drive.x - Config.TURRET_BACK * Math.cos(robot);
        double turretY = drive.y - Config.TURRET_BACK * Math.sin(robot);

        // The ball keeps the robot's speed if we shoot while driving, so aim off to the side
        double lead = Config.LEAD * ShotTable.flightTime(range);
        double dx = goalX - drive.speedX * lead - turretX;
        double dy = goalY - drive.speedY * lead - turretY;
        range = Math.hypot(dx, dy);

        double onField = Math.toDegrees(Math.atan2(dy, dx)) + trim;
        double onRobot = AngleUnit.normalizeDegrees(onField - drive.heading);
        offBy = AngleUnit.normalizeDegrees(onRobot - realTurretAngle);

        // The angle changes because we drive past the goal, and because the robot turns
        double distance = Math.max(range, 12);
        double passing = (dy * drive.speedX - dx * drive.speedY) / (distance * distance);
        angleSpeed = Math.toDegrees(passing) - drive.turnSpeed;

        // The turret lags a little, so point where the goal will be once it catches up
        angle = AngleUnit.normalizeDegrees(onRobot + angleSpeed * Tuned.TURRET_LAG);
    }

    /** How many inches beside the middle of the goal a shot would land right now. */
    public double missBy() {
        return range * Math.toRadians(offBy);
    }

    // ======================================== remembering the last second

    /** Where the robot and the turret were at one moment. */
    private static class Moment {
        long time;
        double x, y, heading, turretAngle;
    }

    private final Deque<Moment> lastSecond = new ArrayDeque<>();

    private void remember(Drive drive) {
        Moment now = new Moment();
        now.time = System.nanoTime();
        now.x = drive.x;
        now.y = drive.y;
        now.heading = drive.heading;
        now.turretAngle = realTurretAngle;
        lastSecond.addLast(now);
        while (now.time - lastSecond.peekFirst().time > 1e9) lastSecond.removeFirst();
    }

    /** Where we were at that time (or as close to it as we remember). */
    private Moment momentOf(long time) {
        Moment closest = lastSecond.peekLast();
        for (Moment moment : lastSecond) {
            if (Math.abs(moment.time - time) < Math.abs(closest.time - time)) closest = moment;
        }
        return closest;
    }
}
