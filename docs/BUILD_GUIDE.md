# Build guide: recreate this project from scratch

This is for a mentor walking a student through the project, or a student working alone. Keep the finished project open in a second window as the answer key. The [recipe](ARM_RECIPE.md) explains the control ideas; this guide covers building the code.

Every stage ends with a checkpoint. Don't go on until it passes.

**Versions used:** WPILib 2027.1-1 beta, Phoenix 6 27.0.0-beta-1, Java 25 (included with WPILib), Commands v2. This is beta software, so names and menus may change before the season.

> **How the original was made:** by copying the structure of the elevator recipe and changing what an arm needs: the CANcoder, `Arm_Cosine`, the model and the simulation.

## Stage 1: Create the empty project

1. Install WPILib 2027, and open the VS Code that comes with it.
2. Press Ctrl+Shift+P and choose **WPILib: Create a new project**.
3. Choose **Template**, then **Java**, then **Command v2 Robot**.
4. Pick a folder, name the project `frc-cookbook-arm`, enter your team number, and generate it.
5. Open the project when VS Code offers.

**Checkpoint:** `vendordeps` contains `CommandsV2.json`, and your code is in `src/main/java/first/robot`.

## Stage 2: Add Phoenix 6

1. Connect to the internet.
2. Click the WPILib logo in the bar at the left of VS Code to open the Dependency Manager.
3. Find **CTRE-Phoenix (v6)** and click **Install**. Choose the regular version, not the replay one.
4. Run **WPILib: Build Robot Code**.

**Checkpoint:** `vendordeps` has a file starting with `Phoenix6-`, and the build ends with `BUILD SUCCESSFUL`.

## Stage 3: Run the empty robot

Run **WPILib: Simulate Robot Code** and accept **Sim GUI**.

**Checkpoint:** the simulator window opens and the time in the Timing window is counting. Close it before you change code.

## Stage 4: Clear out the example code

1. Delete the `commands` folder, `subsystems/ExampleSubsystem.java` and `Constants.java`.
2. Replace `Robot.java` with this:

```java
package first.robot;

import org.wpilib.command2.CommandScheduler;
import org.wpilib.framework.TimedRobot;

public class Robot extends TimedRobot {
  @Override
  public void robotPeriodic() {
    CommandScheduler.getInstance().run();
  }
}
```

**Checkpoint:** it builds.

## Stage 5: Describe the mechanism

Create `constants/ArmConstants.java` and `constants/DriverConstants.java`.

Before typing any numbers, agree on units, where zero is, and which way is positive. Write the answers in the comment at the top of the file.

**Ask the student:** why can't zero be wherever the arm rests? (`Arm_Cosine` takes the cosine of the position, so 0 has to be horizontal.)

**Checkpoint:** it builds, and the student can say where each number would come from on a real robot.

## Stage 6: Calculate the model

1. Copy `subsystems/ArmModel.java` from the finished project. It is the answer key for the gains, so students shouldn't study it yet.
2. Leave every gain in `ArmConstants.java` at 0.
3. Create `src/test/java/first/robot/subsystems/ArmModelTest.java`. You'll need to make the folders.
4. Run **WPILib: Test Robot Code**.

**Checkpoint:** all four tests pass. They compare the model with WPILib's own arm physics, before a motor controller is involved.

## Stage 7: Write the subsystem

Create `subsystems/Arm.java`. Build it in this order:

1. The `TalonFX`, the `CANcoder` and their configuration: offset, sensor direction, remote sensor, motor direction, brake mode, soft limits, current limit.
2. `setGoal()`, `setVolts()` and `stop()`.
3. The status signals, and `periodic()` with its telemetry and drawing.
4. The tunable gains and `readGains()`, with `GravityTypeValue.Arm_Cosine`.
5. The commands `moveTo()` and `applyTestVolts()`.
6. The second gain slot: `readLoadedGains()`, `setHasGamePiece()` and `toggleGamePiece()`. You can leave this until step 5 of the recipe.

This is the code that would run on the robot. It contains nothing about simulation.

**Ask the student:** why does `applyTestVolts()` multiply by the cosine? (So the voltage matches gravity at whatever angle the arm is.)

**Checkpoint:** it builds.

## Stage 8: Write the simulated arm

Create `subsystems/ArmSimulation.java`. The heart of it is `update()`, which goes around a loop:

1. Ask the simulated Talon what voltage it is applying.
2. Give that voltage to WPILib's `SingleJointedArmSim`, which works out the motion, including gravity.
3. Tell the CANcoder where the arm is, and the Talon how far its motor turned.

WPILib's arm sim works out gravity from a length, assuming the arm is a plain rod. A real arm isn't, so `createPhysics()` passes the length of the rod that gravity would treat the same way: `1.5 * inertia / (mass * distance to balance point)`.

**Ask the student:** which sensor does the Talon use for position here? (The CANcoder. The motor's own sensor is only there for completeness.)

**Checkpoint:** it builds.

## Stage 9: Connect everything

Fill in `Robot.java`: create the arm, bind the buttons, and create the simulation only when `isSimulation()` is true. The simulation runs every 5 ms instead of 20 ms, because a real Talon reacts faster than the robot loop.

Then add `ArmBench.java`, `ArmTest.java` and `MyGainsTest.java` to the test folder. `ArmBench` is mostly plumbing, so copying it is fine.

**Checkpoint:** run the tests. Eight pass. The four in `MyGainsTest` are skipped, because the gains are still 0.

## Stage 10: Run it

Run **WPILib: Simulate Robot Code**. The terminal should show:

```
LQR suggests: kP = 382 V/rot, kD = 12.4 V/(rot/s)
```

Messages like `Default simulationPeriodic() method... Override me!` are harmless.

Follow **Start the simulator** in the [recipe](ARM_RECIPE.md).

**Checkpoint:** in Utility mode, setting `Test volts at horizontal` to 2 swings the arm up. In Teleoperated, X, C and Z change `Goal (deg)` but the arm doesn't move, because every gain is still 0. Now start the recipe at step 1.

## Mentor notes: the answers

The recipe leaves these for the student to find. `MyGainsTest` accepts anything within 10%.

| Gain | Measured in simulation | Calculated |
| --- | --- | --- |
| R | | `12 / 374.4 = 0.0321 Ω` |
| Kt | | `7.157 / 374.4 = 0.0191 N·m/A` |
| Torque per volt | | `60 * 0.0191 / 0.0321 = 35.8 N·m/V` |
| kG | about 0.74 V | `6 * 9.8 * 0.45 / 35.8 = 0.739 V` |
| kV | 2 V gives 0.176 rps at horizontal, so `(2 - 0.74) / 0.176 = 7.2` | `12 / 1.685 = 7.12` (7.08 in the code, which allows for the motor's no-load current) |
| kA | | `1.6 * 2π / 35.8 = 0.281` |

For the gearing check in step 2, with a current limit of 60 A:

| Gearing | kG | Holding current | Top speed at horizontal, `(12 - kG) / kV` |
| --- | --- | --- | --- |
| 40:1 | 1.11 V | 35 A (more than half the limit) | 2.3 rps |
| 60:1 | 0.739 V | 23 A | 1.6 rps |
| 100:1 | 0.444 V | 14 A | 0.98 rps |

With 0.5 kg of extra mass in step 3, kG should come out near 0.84 V, which is `0.096 V` more: `0.096 * 35.8 / (9.8 * 0.70) = 0.5 kg`.

For the game piece experiment in step 5, `KG_GAME_PIECE` is `1 * 9.8 * 0.70 / 35.8 = 0.192 V`, so the halfway kG is 0.835 V.

## If you get stuck

| Problem | Try |
| --- | --- |
| Build can't delete or replace a file | Close the simulator and build again |
| Phoenix can't be found | Connect to the internet and build again |
| Code from an older season won't compile | 2027 renamed the packages: `edu.wpi.first...` is now `org.wpilib...` |
| A yellow box flashes, but nothing seems to move | The drawing isn't open. Choose **NetworkTables > Telemetry > Arm > Drawing** |
| Keys do nothing, and no yellow box flashes | Check that Keyboard 0 is on Joystick[0], the robot is enabled in Teleoperated, and the simulator window is selected |
| X, C and Z do nothing, but Utility mode works | Expected until step 4 of the recipe, because kV and kP are 0 |
