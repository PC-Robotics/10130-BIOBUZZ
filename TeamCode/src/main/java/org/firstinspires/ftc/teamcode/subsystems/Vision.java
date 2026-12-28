package org.firstinspires.ftc.teamcode.subsystems;

import android.util.Size;

import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.teamcode.Config;
import org.firstinspires.ftc.teamcode.Tuned;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagGameDatabase;
import org.firstinspires.ftc.vision.apriltag.AprilTagPoseFtc;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;

import java.util.List;

/**
 * The camera on the turret (Logitech C270). It finds our goal by its AprilTags.
 *
 * Each HIVE has two CELLS, with 4 tags on the bottom of each one. The HIVE tips back and forth,
 * so our goal is whichever CELL is higher right now.
 *
 * If the webcam isn't plugged in, ok is false and everything else keeps working.
 */
public class Vision {
    public final boolean ok;
    private VisionPortal camera;
    private AprilTagProcessor tagFinder;
    private final ElapsedTime sincePicture = new ElapsedTime();

    // The newest picture
    public boolean newPicture = false;    // it came in this loop
    public long pictureTime;              // when it was taken
    public boolean seen = false;          // our goal is in it

    // Where the goal is in that picture
    public double angle;     // this many degrees left (+) of where the turret points
    public double range;     // inches from the turret axis, along the floor
    public double height;    // inches above the lens
    public double trust;     // 1 = it saw all 4 tags, 0.25 = only one of them
    public String name = "";

    public AprilTagPoseFtc raw;    // straight from the camera: x = right, y = out, z = up

    public Vision(HardwareMap hw) {
        ok = startCamera(hw);
    }

    private boolean startCamera(HardwareMap hw) {
        try {
            tagFinder = new AprilTagProcessor.Builder()
                    .setTagLibrary(AprilTagGameDatabase.getBioBuzzTagLibrary())
                    .setOutputUnits(DistanceUnit.INCH, AngleUnit.DEGREES)
                    .setDrawTagOutline(true)
                    .build();
            tagFinder.setDecimation(2);    // faster, and still sees the goal across the field
            camera = new VisionPortal.Builder()
                    .setCamera(hw.get(WebcamName.class, Config.WEBCAM))
                    .setCameraResolution(new Size(640, 480))    // the SDK knows this lens at that
                    .setStreamFormat(VisionPortal.StreamFormat.MJPEG)
                    .addProcessor(tagFinder)
                    .build();
            return true;
        } catch (Exception e) {
            return false;    // not plugged in, or not in the configuration
        }
    }

    /** Call at START. The Driver Hub can only show the picture before that, so stop drawing it. */
    public void start() {
        seen = false;
        newPicture = false;
        if (ok) camera.stopLiveView();
    }

    /** Call every loop. Looks for our goal if there's a new picture. */
    public void update(boolean red) {
        newPicture = false;
        if (!ok) return;

        List<AprilTagDetection> tags = tagFinder.getFreshDetections();
        if (tags == null) {    // no new picture yet
            if (sincePicture.seconds() > 0.5) seen = false;
            return;
        }
        newPicture = true;
        sincePicture.reset();
        findGoal(tags, red);
    }

    /** Of our two CELLS, the higher one is the goal. */
    private void findGoal(List<AprilTagDetection> tags, boolean red) {
        AprilTagClusterDetection goal = null;
        double highest = -999;
        for (AprilTagDetection tag : tags) {
            if (!(tag instanceof AprilTagClusterDetection) || tag.ftcPose == null) continue;
            AprilTagClusterDetection cell = (AprilTagClusterDetection) tag;
            if (!cell.metadata.name.startsWith(red ? "RED" : "BLUE")) continue;

            double cellHeight = heightOf(cell.ftcPose);
            if (cellHeight > highest) {
                highest = cellHeight;
                goal = cell;
            }
        }
        seen = goal != null;
        if (seen) measure(goal);
    }

    // ======================================== from the camera to the turret

    /** The camera is tilted up, so we have to rotate its numbers back to level. */
    private void measure(AprilTagClusterDetection goal) {
        raw = goal.ftcPose;
        double pitch = Math.toRadians(Tuned.CAM_PITCH);
        double ahead = raw.y * Math.cos(pitch) - raw.z * Math.sin(pitch) + Config.CAM_FORWARD;
        double left = -raw.x + Config.CAM_LEFT;

        angle = Math.toDegrees(Math.atan2(left, ahead)) + Tuned.CAM_TURN;
        range = Math.hypot(left, ahead);
        height = heightOf(raw);
        trust = goal.percentClusterFound / 100.0;
        name = goal.metadata.name;
        pictureTime = goal.frameAcquisitionNanoTime;
    }

    private static double heightOf(AprilTagPoseFtc pose) {
        double pitch = Math.toRadians(Tuned.CAM_PITCH);
        return pose.y * Math.sin(pitch) + pose.z * Math.cos(pitch);
    }

    // ======================================== is it working?

    public double picturesPerSecond() {
        return ok ? camera.getFps() : 0;
    }

    /** What's wrong with the camera. Empty = nothing. */
    public String problem() {
        if (!ok) return "CAMERA NOT FOUND";
        if (sincePicture.seconds() > 5) return "CAMERA STOPPED, check its USB cable";
        return "";
    }
}
