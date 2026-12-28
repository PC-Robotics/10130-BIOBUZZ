# Crown Joules 10130: robot code, FTC BioBuzz 2026-27

Java for the FTC SDK 12.0.0 with Pedro Pathing 3.0.2 (revhub) and its tuning library 1.0.3. Our code is in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode`. Don't edit `FtcRobotController`.

Build: `.\gradlew.bat :TeamCode:assembleDebug`

## Status
Version 10, December 26, 2026. It compiled and ran on a simulated robot. **It has never run on the real robot and nothing is tuned.** Don't call something working until it has been tried on the robot.

## How to work here
- Keep answers short and direct.
- The code has to stay easy to read: short methods, plain names, one statement per line, lines up to 100 characters, comments that say why. No clever one-liners and no new layers.
- Change as little as possible. Say what you changed and what to test on the robot.
- Don't make up measurements. If a number has to be measured, say so.
- Ask before you push, or download to the robot.

## Where things are
| What | Where |
|---|---|
| Numbers people set: names, limits, speeds | `Config` |
| Numbers the tuners find | `Tuned` |
| Every button | `Controls` (also change its LIST, the Driver Hub shows it) |
| What runs every loop | `Robot.update()` |
| Robot parts | `subsystems/`: Drive, Turret, Aim, Shooter, ShotTable, Intake, FlowerBar, Vision |
| Match programs | `opmodes/`: CJTeleOp, CJAuto (Red / Blue), AutoMoves, DriverFeedback, CJPitCheck |
| Tuners, CJ Test, CJ Auto Maker | `tuning/` |
| Pedro setup | `pedro/Constants`. `pedro/procedures` is Pedro's own code, only lines marked "added by CJ" are ours |

`Robot` holds what a program wants (autoAim, spinUp, ...). `update()` reads the sensors and moves everything. Call it once per loop, and never use long sleeps.

## Robot
- Mecanum, 4 motors. goBILDA Pinpoint with two 4-bar odometry pods: forward pod 1.89 in left, side pod 7.22 in behind the middle of the wheels (from CAD).
- Intake: one rubber-band roller, one motor. The sweeper (`transfer`) pushes balls up into the shooter.
- Shooter: one 6000 rpm motor (28 ticks per turn), and a sizer servo with a pollen and a nectar position.
- Turret: two 300 degree goBILDA servos geared 1:1, 150 degrees each way, so there are 60 degrees behind the robot it can't reach. Cables run through a chain, so it must never turn further than that.
- Servos can't report where they are. `Turret.angle` is where we told it to go.
- Logitech C270 on the turret, looking up about 35 degrees.
- Flower bar: two winch servos, not built yet, `USE_FLOWER_BAR = false`. The winches have to be 5-turn servos, not 300 degree ones.
- 7 motors in total.

## Units and directions
- Inches, degrees, seconds, power 0 to 1. Turning left is +.
- `Spot`: from the crowd, x = inches from the red (left) wall, y = inches from the crowd's wall. Heading 0 faces the blue wall, 90 faces away from the crowd.
- All spots are written for red. `robot.forUs(spot)` gives ours, `turnedAround()` is blue.

## Easy to break
- `SavedTuning` keeps the tuned numbers in `cj_tuned.txt` on the Control Hub. A saved number is used until the same number is changed in `Tuned`: then the code wins. Renaming a field in Tuned loses its saved value.
- Nothing may move before START. The turret servos stay off until `turret.start()`.
- Hubs are in MANUAL bulk caching. `Robot.readSensors()` clears the cache once per loop.
- `...WasPressed()` is true once for each press, so ask it only once per loop.
- The flywheel runs without the SDK's speed control on purpose. `Shooter` does its own, and still works if the encoder wire falls out.
- The robot has to keep working without camera, odometry or encoder wire. Problems show up in `Robot.problems()`.
- The HIVE tips, and the goal is the CELL that's up. `Aim` keeps a doubt counter and switches CELL at 12. Never use the lowered CELL to place the goal. This took a lot of simulated runs, so be careful in there.
- Auto saves the robot's spot and the goal for TeleOp in static fields in `Robot`.
- Pedro drives at half speed until `Tuned.PEDRO_TUNED` is true. Its Foresight tuner sets that.

## Still to do on the real robot
1. Check the names at the top of `Config` against the Driver Hub.
2. Measure `CELL_OUT` (20 is a guess), `START`, `FEED_TIME_PER_BALL`, `INTAKE_JAM_AMPS`.
3. Run the tuners in the order in `TeamCode/README.txt`.
4. Try the HIVE tip and the goal search on a real HIVE.
5. Balls from the floor in Auto: `AUTO_TRIPS` is 0 until `PICKUP` is measured.

First run of anything that moves: robot on blocks, hands clear, finger on STOP.

## What changed on the way here
- v7: Pedro Pathing 3 drives. v7.1: both turret servos 300 degrees.
- v8: the folders, saved tuning, CJ Pit Check.
- v9: automatic tuners, CJ Auto Maker, match log. Had a bug: the intake ran backwards in Auto after a pickup.
- v10: rewritten to be readable, that bug fixed, turret follows HIVE tips and searches for the goal, own flywheel speed control, Auto parks at the last safe moment.
