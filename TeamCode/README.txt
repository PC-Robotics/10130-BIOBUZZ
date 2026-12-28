CROWN JOULES 10130 - ROBOT CODE, version 10 (Dec 26, 2026)
This replaces v9. FTC SDK 12.0.0 + Pedro Pathing 3.0.2


---- READ THE CODE IN 10 MINUTES ----
Start at the top and work down:
 1. opmodes/CJTeleOp    the main loop is 6 lines: drive, aim, shoot, update, move balls, screen
 2. Controls            every button of both controllers, one line each
 3. Robot               update() runs everything in the background, every loop
 4. subsystems/         one file for each part of the robot
 5. opmodes/CJAuto      builtInPlan() is the whole Auto. How the moves work is in AutoMoves

Want to change...                  Go to
 a button                          Controls
 a speed, a power, a limit         Config
 what Auto does                    CJ Auto Maker (just drive it), or builtInPlan() in CJAuto
 where Auto drives                 CJ Test page 6 (push the robot there)
 the lights, buzzes, the screen    DriverFeedback

Config has the numbers you set yourself. Tuned has the ones the tuners find and save for you.


---- INSTALL (Android Studio) ----
 1. Put your project in Git first, so you can always go back:
        git init,  git add -A,  git commit -m "before the new code"
 2. build.dependencies.gradle, inside repositories { }:
        maven { url 'https://repo.dairy.foundation/releases/' }
    and inside dependencies { }:
        implementation 'com.pedropathing:revhub:3.0.2'
        implementation 'com.pedropathing:tuning:1.0.3'
    Then press Sync.
 3. DELETE all the old .java files in your teamcode folder (keep readme.md), so old ones don't clash.
 4. Copy the teamcode folder from this zip in.
 5. Check the names at the top of Config against your Driver Hub configuration.


---- CHECK BY HAND, at the top of Config ----
 CELL_OUT          measure it on a real HIVE. 20 inches is a guess
 START             where the robot stands when Auto begins
 FEED_TIME_PER_BALL, INTAKE_JAM_AMPS, SHOT_ANGLE


---- TUNE, in this order (about 20 minutes) ----
 1. CJ Drive Tuner     hold R1. Finds backwards wheels, backwards pods, and where the pods are
 2. CJ Test page 1     intake, sweeper and flywheel direction. SQUARE flips the one you picked
 3. Pedro Foresight    robot's WiFi, http://192.168.43.1:10158, "1 Foresight". Big clear space
 4. CJ Test page 2     turret middle, with the centering clip on, one servo at a time (TRIANGLE)
                       TAKE THE CLIP OFF before the turret moves
 5. CJ Test page 3     sizer for pollen and nectar
 6. CJ Flywheel Tuner  hold R1. The flywheel's encoder wire has to be plugged in
 7. CJ Aim Tuner       4 to 6 ft in front of the CELL that's UP. Hold R1 until the bars are full,
                       then TRIANGLE. Without it the robot can't tell which CELL is up
 8. CJ Shot Tuner      one shot that goes in fills the whole list. 3 or 4 distances make it exact
 9. CJ Auto Maker      drive your Auto once, press a button at each spot. Works for red and blue
10. CJ Pit Check       on the pit blocks. SQUARE at the end = remember the normal amps
The first time you run any tuner, keep your hands clear and a finger on STOP.


---- WHAT'S NEW ----
Easier to read
 - Config is now two files. Config is for us, Tuned is for the tuners.
 - Functions are short with plain names, one thing per line, and lines stay under 100 characters.
 - We split up the big files, so Auto's moves, the screen, the aim math and the shot table each
   have their own.

Works better
 - When the HIVE tips, the turret switches to the other CELL by itself about a second later. If the
   camera wasn't on it, the robot figures it out once it's in front of the goal again. v9 mostly
   got stuck on the old CELL. If it ever picks the wrong one, the operator can press TOUCHPAD.
 - Correcting the robot's position (SHARE) doesn't make the turret jump off the goal any more.
 - If you run TeleOp without Auto first, it looks all the way around for the goal and skips the
   CELL that's down.
 - Auto parks at the last safe moment, so there's time for more balls. v9 stopped at 25 seconds.
 - The flywheel gets back up to speed faster between balls, and it keeps working if the encoder
   wire falls out. Still, plug it in! Without it the simulated balls left 10 to 18 % too slow.
 - TRIANGLE (drive to the shooting spot) already spins the flywheel up on the way.
 - "Ready" now means the shot should land within 2 inches of the goal's middle at any distance.
 - It sends about half as many messages to the hubs, so the loops run faster.
 - Pressing INIT twice after Auto doesn't lose the robot's position.

Bugs that were in v9
 - After a pickup in Auto the intake ran backwards until the end of Auto.
 - When the camera cable fell out, the screen kept saying "camera sees it".


---- WHAT'S TESTED ----
Compiles against the real SDK and Pedro. Every CJ program and Pedro's Foresight tuner ran on a
simulated robot: red and blue, no camera, no odometry, no encoder wire, someone pushing us.
NOT tested: a build in Android Studio, the real robot, Pedro's Tests page, the flower bar.
The simulated HIVE uses guessed sizes, so check the tip and the search on a real one.


---- GOOD TO KNOW ----
 - Light: green = ready, yellow = not yet, red = goal is behind us, blue = not shooting.
 - If you change a number in Tuned by hand and download, the robot uses yours.
 - The tuned numbers only live on that one Control Hub, so copy CJ Test page 7 into Tuned before
   a comp.
 - Run CJ Pit Check before every match. Green light means go.
 - Every match is logged: Android Studio > Device Explorer > sdcard/FIRST/cj_logs (Google Sheets).
 - pedro/procedures is from Pedro's Quickstart (BSD license). Only lines marked "added by CJ" are ours.
