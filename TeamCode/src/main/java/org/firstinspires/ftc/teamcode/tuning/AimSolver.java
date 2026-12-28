package org.firstinspires.ftc.teamcode.tuning;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Robot;
import org.firstinspires.ftc.teamcode.Tuned;
import org.firstinspires.ftc.teamcode.util.SavedTuning;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The math for CJ Aim Tuner.
 *
 * The HIVE doesn't move, so no matter where the robot drives, every picture should put the goal
 * at the same place on the field. We nudge the numbers a little at a time until they all agree.
 */
class AimSolver {

    // The four numbers we're trying to find
    private static final int CAM_TURN = 0;
    private static final int CAM_PITCH = 1;
    private static final int TURRET_LAG = 2;
    private static final int SERVO_SCALE = 3;    // 1 = the servos turn as far as SERVO_RANGE says

    private static final double WILD = 12;    // this many inches off means it's a bad picture

    /** Where the robot was during one loop, and where it was telling the turret to point. */
    private static class Loop {
        double time, x, y, heading, turretAngle;
    }

    /** Where the camera saw the goal: inches right, out and up from the lens. */
    private static class Picture {
        double time, right, out, up;
    }

    private final List<Loop> loops = new ArrayList<>();
    private final List<Picture> pictures = new ArrayList<>();

    // ======================================== collecting

    /** Call every loop, after robot.update(). */
    void record(Robot robot) {
        Loop loop = new Loop();
        loop.time = System.nanoTime() / 1e9;
        loop.x = robot.drive.x;
        loop.y = robot.drive.y;
        loop.heading = robot.drive.heading;
        loop.turretAngle = robot.turret.angle;
        loops.add(loop);

        if (!robot.vision.newPicture || !robot.vision.seen) return;
        Picture picture = new Picture();
        picture.time = robot.vision.pictureTime / 1e9;
        picture.right = robot.vision.raw.x;
        picture.out = robot.vision.raw.y;
        picture.up = robot.vision.raw.z;
        pictures.add(picture);
    }

    int pictures() {
        return pictures.size();
    }

    double inchesMoved() {
        double minX = 999, maxX = -999, minY = 999, maxY = -999;
        for (Loop loop : loops) {
            minX = Math.min(minX, loop.x);
            maxX = Math.max(maxX, loop.x);
            minY = Math.min(minY, loop.y);
            maxY = Math.max(maxY, loop.y);
        }
        return Math.max(0, Math.max(maxX - minX, maxY - minY));
    }

    double degreesTurned() {
        double min = 999, max = -999;
        for (Loop loop : loops) {
            min = Math.min(min, loop.turretAngle);
            max = Math.max(max, loop.turretAngle);
        }
        return Math.max(0, max - min);
    }

    // ======================================== working it out

    /** Finds the numbers and saves them if they look sane. Returns a message about how it went. */
    String solveAndSave() {
        double[] start = {Tuned.CAM_TURN, Tuned.CAM_PITCH, Tuned.TURRET_LAG, 1};
        double[] found = search(start);
        double after = disagreement(found);
        String result = String.format("The pictures disagreed by %.1f in, now by %.1f in.\n",
                disagreement(start), after);

        if (after > 4) {
            return result + "That's too much, so nothing was saved. "
                    + "Did the HIVE move? Does a pod slip? Try again.";
        }
        boolean possible = Math.abs(found[CAM_TURN]) < 15
                && Math.abs(found[CAM_PITCH] - Tuned.CAM_PITCH) < 15
                && found[TURRET_LAG] < 0.4
                && Math.abs(found[SERVO_SCALE] - 1) < 0.2;
        if (!possible) {
            return result + "But this can't be right, so nothing was saved: "
                    + Arrays.toString(found);
        }
        save(found);
        return result + String.format("SAVED: camera turned %.1f, looks up %.1f, goal %.0f in up, "
                        + "turret %.3f s late, servos turn %.0f degrees",
                Tuned.CAM_TURN, Tuned.CAM_PITCH, Tuned.GOAL_HEIGHT,
                Tuned.TURRET_LAG, Tuned.SERVO_RANGE);
    }

    private void save(double[] found) {
        Tuned.CAM_TURN = round(found[CAM_TURN], 100);
        Tuned.CAM_PITCH = round(found[CAM_PITCH], 100);
        Tuned.TURRET_LAG = round(found[TURRET_LAG], 1000);
        Tuned.SERVO_RANGE = round(Tuned.SERVO_RANGE * found[SERVO_SCALE], 10);
        Tuned.GOAL_HEIGHT = round(agreedPlace(goalPlaces(found))[2], 10);
        SavedTuning.save();

        // Everything we collected used the old numbers, so start fresh
        loops.clear();
        pictures.clear();
    }

    /** Nudges each number and keeps whatever helps. When nothing does, tries smaller nudges. */
    private double[] search(double[] start) {
        double[] best = start;
        double bestResult = disagreement(best);
        double[] steps = {2, 2, 0.03, 0.03};

        while (steps[CAM_TURN] > 0.02) {
            boolean helped = false;
            for (int i = 0; i < best.length; i++) {
                for (int direction = -1; direction <= 1; direction += 2) {
                    double[] numbers = best.clone();
                    numbers[i] += direction * steps[i];
                    double result = disagreement(numbers);
                    if (result < bestResult) {
                        best = numbers;
                        bestResult = result;
                        helped = true;
                    }
                }
            }
            if (!helped) {
                for (int i = 0; i < steps.length; i++) steps[i] /= 2;
            }
        }
        return best;
    }

    /** How many inches apart the pictures put the goal if we use these numbers. */
    private double disagreement(double[] numbers) {
        if (numbers[TURRET_LAG] < 0) return 999;
        List<double[]> places = goalPlaces(numbers);
        if (places.isEmpty()) return 999;

        double[] middle = agreedPlace(places);
        double sum = 0;
        for (double[] place : places) {
            double off = Math.min(distance(place, middle), WILD);
            sum += off * off;
        }
        return Math.sqrt(sum / places.size());
    }

    /** Where each picture puts the goal: {x, y, height}. */
    private List<double[]> goalPlaces(double[] numbers) {
        List<double[]> places = new ArrayList<>();
        double lag = Math.max(numbers[TURRET_LAG], 0.001);
        double turretNow = loops.get(0).turretAngle;    // where the turret really is
        int next = 0;                                   // the next picture

        for (int i = 1; i < loops.size(); i++) {
            Loop from = loops.get(i - 1);
            Loop to = loops.get(i);
            double seconds = to.time - from.time;
            double turretBefore = turretNow;
            turretNow += (to.turretAngle - turretNow) * (1 - Math.exp(-seconds / lag));

            while (next < pictures.size() && pictures.get(next).time <= to.time) {
                Picture picture = pictures.get(next);
                next++;
                if (picture.time < from.time) continue;    // from before we started

                // The picture was taken partway between these two loops
                double part = (picture.time - from.time) / seconds;
                Loop then = between(from, to, part);
                then.turretAngle = turretBefore + part * (turretNow - turretBefore);
                places.add(goalPlace(picture, then, numbers));
            }
        }
        return places;
    }

    private static Loop between(Loop from, Loop to, double part) {
        Loop then = new Loop();
        then.x = from.x + part * (to.x - from.x);
        then.y = from.y + part * (to.y - from.y);
        then.heading = from.heading + part * AngleUnit.normalizeDegrees(to.heading - from.heading);
        return then;
    }

    /** The same math as in Vision and Aim, but with the numbers we're trying. */
    private static double[] goalPlace(Picture picture, Loop then, double[] numbers) {
        double pitch = Math.toRadians(numbers[CAM_PITCH]);
        double flat = picture.out * Math.cos(pitch) - picture.up * Math.sin(pitch);
        double height = picture.out * Math.sin(pitch) + picture.up * Math.cos(pitch);
        double ahead = flat + Config.CAM_FORWARD;
        double left = -picture.right + Config.CAM_LEFT;
        double range = Math.hypot(left, ahead);

        double robot = Math.toRadians(then.heading);
        double turret = Math.toRadians(then.turretAngle * numbers[SERVO_SCALE] + numbers[CAM_TURN]);
        double toGoal = robot + turret + Math.atan2(left, ahead);
        double x = then.x - Config.TURRET_BACK * Math.cos(robot) + range * Math.cos(toGoal);
        double y = then.y - Config.TURRET_BACK * Math.sin(robot) + range * Math.sin(toGoal);
        return new double[]{x, y, height};
    }

    // ======================================== small helpers

    private static double[] agreedPlace(List<double[]> places) {
        double[] middle = average(places, null);
        return average(places, middle);    // again, without the wild ones
    }

    /** The average place. If we pass in "around", anything too far from it gets left out. */
    private static double[] average(List<double[]> places, double[] around) {
        double[] sum = new double[3];
        int count = 0;
        for (double[] place : places) {
            if (around != null && distance(place, around) > WILD) continue;
            for (int i = 0; i < 3; i++) sum[i] += place[i];
            count++;
        }
        if (count == 0) return around;
        for (int i = 0; i < 3; i++) sum[i] /= count;
        return sum;
    }

    private static double distance(double[] a, double[] b) {
        double onTheFloor = Math.hypot(a[0] - b[0], a[1] - b[1]);
        return Math.hypot(onTheFloor, a[2] - b[2]);
    }

    private static double round(double number, double per) {
        return Math.round(number * per) / per;
    }
}
