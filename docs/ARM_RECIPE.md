# Recipe: control an arm

You already know how to configure a Talon FX, use Motion Magic, hold an arm up with `Arm_Cosine` or a constant, and tune PID by hand. This recipe shows where those numbers come from, so you can calculate most of them before the robot exists. For kG, the calculated value becomes your starting point, and you refine it by hand.

**This is how you learn to tune an arm, not how you tune one on the day.** The recipe is slow on purpose: you predict, break things, and measure them again to see why each number is what it is.

Tuning a real robot is much shorter. You calculate what you can, check directions, measure a few values and tune the feedback, without the predictions and what-if experiments. That is the [competition checklist](COMPETITION_CHECKLIST.md). The safety checks stay.

Here you work in simulation first, and the last step moves to a real robot.

The steps match the elevator recipe. If you've done that one, watch for what's different: **gravity now changes with the angle.**

**The arm (made up):** one Kraken X60, 60:1 gearing, a CANcoder on the pivot, 6 kg with its balance point 0.45 m from the pivot, and travel from 30° below horizontal to 20° past vertical. All of these are in [`ArmConstants.java`](../src/main/java/first/robot/constants/ArmConstants.java).

For each experiment, **write down your prediction before you run it.** A wrong prediction is where you learn something. Record them, and your calculated values, on the [worksheet](WORKSHEET.md).

## Start the simulator

1. In VS Code, press Ctrl+Shift+P, choose **WPILib: Simulate Robot Code**, and accept **Sim GUI**.
2. Drag **Keyboard 0** from System Joysticks onto **Joystick[0]**.
3. **Open the drawing.** In the menu bar at the top, choose **NetworkTables > Telemetry > Arm > Drawing**. A window opens with a gray tower. The arm is the other line, and it starts 30° below horizontal, pointing right.
4. **Find the numbers.** Make the small **NetworkTables** window bigger and scroll down. Open `Telemetry > Arm` for what the robot reports, and `Tunables > Arm` for values you can change while it runs.
5. **Make a plot.** Choose **Plot > New Plot Window**, click **Add plot**, and drag `Profile angle (deg)` and `Angle (deg)` onto it from the NetworkTables window. Add a second plot for `Volts`.
6. In Robot State, choose **Teleoperated**, then **Enable**.
7. Click an empty part of the simulator window, then tap **X** (horizontal), **C** (90°, straight up) or **Z** (-20°).

**Checkpoint:** a yellow box in the Joysticks window flashes when you press a key, and `Goal (deg)` changes. **The arm won't move yet.** Every gain starts at 0, and you're about to find them.

Changed tunables are lost when you restart. When you like a value, copy it into `ArmConstants.java`.

## Step 1: Choose your conventions

Make these decisions once, and use them everywhere:

| Decision | Here |
| --- | --- |
| Units | Arm rotations, rotations per second, volts |
| Zero | Arm horizontal, pointing forward |
| Positive direction | Up from horizontal. Positive voltage turns the arm that way |

**Zero isn't a free choice for an arm.** Phoenix's `Arm_Cosine` takes the cosine of the sensor position, so 0 has to mean horizontal and one rotation has to mean one turn of the arm. Straight up is 0.25.

The CANcoder sits on the pivot, so it already turns once when the arm turns once:

```java
config.Feedback.withRemoteCANcoder(cancoder);
config.Feedback.SensorToMechanismRatio = 1.0;
```

An absolute sensor also means the arm doesn't need to start anywhere in particular. "Remote" works without a Phoenix Pro license. The "Fused" option needs one.

The plots show angles in degrees, because they're easier to picture. **Gains use rotations**, as Phoenix does. When you work out an error from a gain, multiply by 360 to get degrees.

## Step 2: Calculate kG

Gravity pulls hardest when the arm is horizontal, and not at all when it points straight up:

```
gravity voltage = kG * cos(angle)
```

**kG** is the voltage that holds the arm **horizontal**. `Arm_Cosine` does the cosine for you. Calculate kG first, so you start close and are less likely to swing the arm into something.

**1. How much torque holds the arm horizontal?** `torque = mass * 9.8 * distance to the balance point`

**2. What is the motor like inside?** You need two values that the data sheet doesn't list. You can work them out from the ones it does:

| Kraken X60 at 12 V, without FOC | |
| --- | --- |
| Stall torque | 7.157 N·m |
| Stall current | 374.4 A |
| Free speed | 6065 RPM |

- **R, the resistance:** `R = 12 / stall current`. At stall the motor isn't turning, so it generates no voltage of its own. Resistance is the only thing limiting the current.
- **Kt, the torque per amp:** `Kt = stall torque / stall current`

**3. How much torque does the arm get for each volt?** Each volt pushes `1 / R` amps through a motor that is holding still. Each amp makes `Kt` of torque, and the gearing multiplies it:

```
torque per volt = gearing * Kt / R
```

For this arm, the mass is 6 kg, the balance point is 0.45 m from the pivot and the gearing is 60.

**4. Divide:** `kG = torque / torque per volt`

<details>
<summary>Why does my data sheet have slightly different numbers?</summary>

The table uses the values built into this version of WPILib (`DCMotor.getKrakenX60`), which credits CTRE's motor testing. The simulator uses them too. Other sources differ by about 1%, which doesn't matter.

**FOC does matter.** With FOC the motor makes noticeably more torque per volt, so kG comes out lower. Use the figures for the mode your robot runs in. This project runs without FOC, because FOC needs a Phoenix Pro license on the real robot.

</details>

Put your answer in `KG` in `ArmConstants.java`, then run **WPILib: Test Robot Code**. `MyGainsTest` says if it is too high or too low. It skips any gain that is still 0.

### Is the gearing sensible?

```
holding current = kG / R      (for each motor)
```

This is the worst case, with the arm horizontal. Compare it with `CURRENT_LIMIT` in `ArmConstants.java`. As a suggested guide, holding should use **no more than about half the limit**. The rest is for speeding up and overcoming friction.

**Try it:** work out kG and the holding current for 40:1 and 100:1 gearing. More gearing makes holding easier, but it also lowers the top speed, as you'll see in step 4.

## Step 3: Check the directions, then refine kG

### Check the directions

Do this before using any feedback. If a direction is wrong, feedback pushes the arm away from its target instead of toward it.

Start the simulator again, choose **Utility** in Robot State and enable. The robot code now sends `Tunables > Arm > Test volts at horizontal`, multiplied by the cosine of the arm's angle, with no feedforward and no PID. It is limited to 3 V either way.

**Why the cosine?** A constant voltage would suit only one angle. Scaled this way, the voltage that holds the arm horizontal holds it anywhere.

Do the rows in order:

| Test volts at horizontal | The arm should | `Angle (deg)` should |
| --- | --- | --- |
| kG + 0.3 | Rise slowly, about 15° per second | Increase |
| kG | Stop, or very nearly | Stay the same |
| kG - 0.3 | Sink slowly, about 15° per second | Decrease |

Let the first row lift the arm to about horizontal before moving on. It slows down as it nears vertical, because the cosine shrinks toward zero.

If a row is wrong, stop and fix it. A simulation that is upside down will teach you the wrong gains.

### Refine kG

With the arm within about 30° of horizontal, set the test volts to your kG and watch `Velocity (rps)`. If it is positive, lower the voltage by 0.01. If it is negative, raise it by 0.01. Stop at the voltage with the smallest velocity. Don't do this near vertical: there the cosine is nearly zero, so every voltage seems to work.

In simulation you'll barely need to change it, because the simulated arm is built from the same numbers you used. A real one isn't, so practice on an arm that doesn't match:

1. Set `Sim extra mass (kg)` to 0.5. This mass goes at the end of the arm, 0.70 m from the pivot. At your kG, the arm now sinks.
2. Raise the voltage in small steps until it holds still.
3. Use your new kG to work out how much mass was added. Run step 2 backwards on the *difference* between the two values of kG. Do you get 0.5 kg?
4. Set the extra mass back to 0.

**Optional: practice in Phoenix Tuner.** The simulated Talon can appear in Tuner X, so you can rehearse what you'll do on the robot. We haven't tried this part yet, so tell us how it goes.

1. With the simulator running, open the menu at Tuner X's upper left and pick **localhost** as the address. Look for Talon FX, ID 20.
2. In the simulator, choose **Teleoperated** and enable. Don't press Z, X or C. Don't use Utility mode, because there the robot code commands the motor all the time.
3. In Tuner, choose voltage control and raise the voltage until the arm is near horizontal. Tuner does **not** apply the cosine, so refine there and nowhere else.

**Last check:** see kG hold the arm in Teleoperated. You can't lift it with the test volts and then switch over, because changing modes disables the robot and the arm falls. Lift it with kG instead:

1. With the arm resting at the bottom, set `Tunables > Arm > kG` to your kG for the 6 kg arm.
2. Choose **Teleoperated**, enable, and press **X**. The arm stays on the bottom stop.
3. Raise `kG` by 0.15. The arm rises slowly enough to give you time for the next step.
4. When it is near horizontal, set `kG` back. It should stop and stay there, or drift only very slowly.

It doesn't go to horizontal by itself, because kG only holds. With `kV`, `kA` and `kP` all 0, pressing **X** can't move it yet.

## Step 4: Find kV and kA

kG holds the arm still. Two more numbers get it moving:

```
volts = kG * cos(angle) + kV * velocity + kA * acceleration
```

- **kV** keeps it turning at a steady speed.
- **kA** speeds it up or slows it down.

### Measure kV

In Utility mode, start at the bottom and set the test volts to 2. Read `Velocity (rps)` **as the arm passes horizontal**, where the cosine is 1. Of those 2 V, kG is holding the arm up, and the rest is making it move:

```
kV = (2 - kG) / velocity
```

It's easiest to read from a plot of `Velocity (rps)` against the time `Angle (deg)` crosses 0.

### Calculate both

- `kV = 12 / top speed`, where top speed is how fast the arm would turn with the motor at its free speed. Convert the free speed to turns per second, and divide by the gearing.
- `kA = inertia * 2π / torque per volt`. The **moment of inertia** says how hard the arm is to spin up. It's to turning what mass is to moving in a straight line. This arm's is 1.6 kg·m², and CAD can tell you yours. The 2π is there because the physics works in radians and Phoenix works in rotations.

### Do the two values of kV agree?

The simulated arm is built from the same numbers as your calculation, so apart from mistakes, the two should match almost exactly: **within 2%**.

- **They agree:** your gearing, units and reading are right. Put the calculated kV and kA into `ArmConstants.java` and run the tests again. `MyGainsTest` allows 10%, so it only catches bigger mistakes.
- **They differ by more:** one of the two is wrong. Don't average them. Check these:
  - Did you read the velocity at 0°, with `Sim extra mass (kg)` at 0?
  - Did you subtract your kG from the 2 V before dividing?
  - Is the free speed in turns per **second**, and divided by the gearing?
  - Is your velocity in **arm** rotations per second?

**Why it matters:** a kV error becomes a voltage error of `kV error * velocity`. At this arm's cruise speed of 0.5 rotations/s, 2% is only 0.07 V, but 10% is 0.36 V. With kP = 100, 0.36 V puts the arm about 1.3° off during the move.

On a real arm, friction and other losses widen the gap. [Step 7](#step-7-move-to-the-real-robot) says what to expect there.

**Compare with Tuner.** If you have measured kV in volts per *motor* turn per second, divide your kV by the gearing to compare. For a Kraken X60 without FOC, expect about 0.12. If yours is far off, suspect a wrong gear ratio, a units mistake, or a lot of friction.

### Experiment: no feedback at all

Leave `kP` and `kD` at 0. With kG, kV and kA set, choose Teleoperated and press **C**. Predict first: how close can it get with no PID?

Disable and let the arm drop to the bottom before each try, or the error from one move carries into the next.

Feedforward alone keeps the arm within about 5° of the profile. It ends a degree or two off, and then may creep by up to half a degree per second, because nothing notices small errors. Step 5 fixes that.

## Step 5: Add a little feedback

Motion Magic plans a path to the goal: speed up, cruise, slow down. At every moment it knows the angle, velocity and acceleration it wants. Feedforward uses the plan to choose a voltage. Feedback fixes whatever is left over.

### Experiment: make PID do all the work

Set `kV` and `kA` to 0, keep `kG`, and turn up `kP`. These are simulated moves from -20° to 90°:

| Gains | Largest error during the move |
| --- | --- |
| kG, and kP = 100 | 15° |
| kG, and kP = 400 | 5° |
| kG, kV, kA, and kP = 0 | 4° |

Without kV, the only way to get voltage is to be behind. **If your arm always trails the profile, look at kV before raising kP.**

### Experiment: a model that is wrong

Put `kV` and `kA` back, set `kP` to 0, and set `Sim extra mass (kg)` to 1. Someone bolted on a new gripper and didn't tell you. Tap **Z**, wait for it to arrive, then tap **X** (horizontal) and watch:

| kP | Where it ends up after 3 s |
| --- | --- |
| 0 | 29° low, and still sinking about 9° per second |
| 50 | 1.5° low |
| 100 | 0.8° low |
| 400 | 0.2° low |

This is feedback's real job: correcting for what the model got wrong. At horizontal, the extra 1 kg needs 0.19 V more, so the arm settles where `kP * error = 0.19 V`. Check that against the table, and remember the error is in rotations.

### Experiment: how close does kG need to be?

Set the extra mass back to 0. Make `kG` 0.05 V too low on purpose. Predict each row before you try it:

- With no feedback, the arm drifts at `kG error / kV`.
- With feedback, it stops off target by `kG error / kP`.

| kP | With kG 0.05 V too low, at horizontal |
| --- | --- |
| 0 | Sinks about 2.6° per second |
| 50 | Stops about 0.4° low |
| 100 | Stops about 0.2° low |
| 400 | Stops about 0.05° low |

**Rule of thumb: get kG within 0.05 V, then stop.** Let kP handle the rest. That suits this arm. For a different one, work it out from the two formulas above. A big kG error is different. Don't hide it with kP, because it means something in your model is wrong.

### Experiment: forget the cosine

What if you treat an arm like an elevator, with the same kG at every angle? In [`Arm.java`](../src/main/java/first/robot/subsystems/Arm.java), change `GravityTypeValue.Arm_Cosine` to `GravityTypeValue.Elevator_Static`, restart, and set `kP` to 100. Predict where it stops at each angle:

| Goal | `Arm_Cosine` | Constant kG |
| --- | --- | --- |
| Horizontal (X) | On target | On target |
| 90° (C) | On target | 2.8° high |

The extra voltage is `kG * (1 - cos(angle))`, and kP has to cancel it. With `kP` at 0, a move to 90° doesn't stop until it reaches the top limit at 110°. **Change it back when you're done.**

### Experiment: zero is wrong

Gravity compensation is only right if 0 really is horizontal. Set `kP` to 100, set `Sim zero error (deg)` to 10, and tap **X**. The plot looks perfect. The drawing shows the *measured* angle, so it looks perfect too. The real arm is 10° lower than it says.

**Feedback can't see a zero error**, because it uses the same sensor. Only a level or a protractor can. Set the error back to 0.

### Experiment: carrying a game piece

A game piece at the end of the arm adds torque, but only some of the time, so one kG can't be right for both. It weighs 1 kg and sits 0.70 m from the pivot. How much extra voltage does it need at horizontal? Work it out the way you did in step 2, and put it in `KG_GAME_PIECE`.

There are three ways to handle it:

- **A. Let kP do it.** Use the empty kG all the time.
- **B. Split the difference.** Use one kG, halfway between empty and loaded.
- **C. Use two gain slots.** The Talon stores up to three sets of gains, and each request says which set to use. Here slot 0 is for an empty arm. Slot 1 is the same, plus `kG game piece`. The cosine applies to both.

Set `kP` to 100 and `kD` to 0. Tap **X** (horizontal), then try each one empty and loaded. To pick up the piece, set `Sim extra mass (kg)` to 1. For C, also press **V**, which switches slots. `Gain slot` shows which one is in use.

Simulated errors at horizontal, after it settles:

| | kP = 100, empty | kP = 100, loaded | kP = 400, empty | kP = 400, loaded |
| --- | --- | --- | --- | --- |
| A. Empty kG | 0.04° low | 0.7° low | 0.05° low | 0.2° low |
| B. Halfway kG | 0.3° high | 0.4° low | 0.05° high | 0.1° low |
| C. Two slots | 0.04° low | 0.03° low | 0.01° low | 0.01° low |

**Is it worth it?** Look at the sizes. With kP at 400 the slots save a fraction of a degree. Slots are worth it when the load is heavy, when kP has to stay low because the arm shakes, or when you need different kP and kD for each load.

Slots also need the robot to **know** whether it has the piece, usually from a sensor. Try C with the wrong slot: empty, but in slot 1. With kP = 100, it stops 0.7° high.

Look at `setHasGamePiece()` in `Arm.java`. The Talon only learns about the new slot when the request is sent again, so changing the slot has to resend it.

## Step 6: Let LQR choose kP and kD

So far you have chosen kP and kD by trying values. This step calculates them from your model. It takes three ideas: a way of writing the model, what feedback looks like in it, and a way to score how well it does.

### The model, as two sentences

To predict what the arm does next, you need two numbers: where it is (angle) and how fast it is moving (velocity). Together they are called the **state**. **State-space** just means writing a model as "how does each number in the state change?"

1. **The angle changes at a rate equal to the velocity.** That's what velocity means.
2. **The velocity changes at a rate equal to the acceleration.** Get that by solving the step 4 equation for acceleration:

```
acceleration = -(kV/kA) * velocity + (1/kA) * volts
```

Here `volts` means the voltage **on top of** the gravity voltage, `kG * cos(angle)`. The feedforward cancels gravity, so the model can leave it out. It has to: the cosine can't be written in the form below.

With this arm's numbers, `kV/kA` is about 25 and `1/kA` is about 3.6:

- If the arm is moving at 1 rotation per second with no extra voltage, it slows at 25 rotations per second every second. The motor itself acts as a brake.
- Each extra volt speeds it up by 3.6 rotations per second every second.

### The same thing in textbook symbols

You'll meet this notation in books and in WPILib's documentation. It says nothing new.

| Symbol | Say it | Means | Here |
| --- | --- | --- | --- |
| `x` | "x" | the state: a list of the two numbers | angle and velocity |
| `ẋ` | "x dot" | how fast each of those is changing | velocity and acceleration |
| `u` | "u" | the input: what you control | volts, on top of gravity's share |
| `A` | | how the state changes on its own | |
| `B` | | what the input does to it | |

The two sentences become `ẋ = Ax + Bu`. Written out in full:

$$
\underbrace{\begin{bmatrix} \text{velocity} \cr \text{acceleration} \end{bmatrix}}_{\dot{x}} = \underbrace{\begin{bmatrix} 0 & 1 \cr 0 & -25 \end{bmatrix}}_{A} \underbrace{\begin{bmatrix} \text{angle} \cr \text{velocity} \end{bmatrix}}_{x} + \underbrace{\begin{bmatrix} 0 \cr 3.6 \end{bmatrix}}_{B} \underbrace{\text{volts}}_{u}
$$

> **Where do 25 and 3.6 come from?** They are `kV/kA` and `1/kA` for this made-up arm, rounded. They're here to show how the notation works. A different mechanism has different numbers, so check these against your own kV and kA from step 4.

The square brackets are **matrices**, which are just grids of numbers. To read this, take one row at a time: multiply each number in a row of `A` by the matching entry in `x`, add them up, then add that row of `B` times the volts. It gives back the two sentences:

| Row | Result | = from the angle | + from the velocity | + from the volts |
| --- | --- | --- | --- | --- |
| Top | velocity | 0 × angle | 1 × velocity | 0 × volts |
| Bottom | acceleration | 0 × angle | −25 × velocity | 3.6 × volts |

### Feedback: the same kP and kD

The **error** is where you want to be minus where you are. There is one for each number in the state:

```
extra volts = kP * (angle error) + kD * (velocity error)
```

That is the PD controller you already know. Textbooks call the pair `[kP kD]` by the name **K**, and write `u = K * error`.

### LQR: a way to choose K

LQR stands for "linear-quadratic regulator". The idea is to keep score. At every moment there are penalty points for being off target, and for using voltage. You choose what counts as "too much" of each:

```java
LQR_ANGLE_ERROR = 5 / 360.0; // 5 degrees, in rotations
LQR_VELOCITY_ERROR = 0.5;    // rotations/s
LQR_VOLTS = 6.0;             // V
```

**Why penalize voltage?** Without that penalty, the best score would come from enormous gains, correcting every tiny error with all the voltage there is. A real arm can't do that well. The battery only supplies about 12 V, and big gains also amplify sensor noise and react to backlash and flex, so the arm shakes or buzzes. The voltage penalty is how you tell LQR to be gentle: a smaller `LQR_VOLTS` makes voltage more expensive, and gives lower gains.

**What voltage should you start with?** Use **6 V**, half the battery. The error limits come from what the arm has to do, but this one comes from what the motor has to give. The feedforward already uses part of the 12 V to hold and move the arm, so feedback can't count on all of it. Then adjust: if the real arm shakes or buzzes, lower it. If it is steady but sloppy, raise it.

Each of those amounts is worth one penalty point. Twice as much is worth four, because the amounts are squared. LQR uses `A` and `B` to work out the K that gives the lowest total score over the whole move.

So you are saying "being 5° off is about as bad as using 6 V to fix it." The program prints the answer when it starts: **kP = 382, kD = 12.4**. As a sanity check, `6 V / (5/360) = 432 V per rotation`, which is close.

### Experiment: LQR against your own tuning

1. Set `kP` and `kD` by hand until you're happy. Write them down.
2. Enter the LQR gains and compare, with 0 kg and then 1 kg of extra mass.
3. In `ArmConstants.java`, halve `LQR_ANGLE_ERROR`. Predict what happens to kP, then restart. It goes from 382 to 730.
4. Halve `LQR_VOLTS` instead. kP drops to 202.

LQR didn't make tuning disappear. You now tune numbers that mean something. It is also only as good as the model, which is why it comes after you have checked kG, kV and kA.

## Step 7: Move to the real robot

This part has not been tested on hardware. The simulation leaves out friction, backlash, flex and the inertia of the motor and gears, so treat its gains as a starting point. A long arm flexes and has backlash, and will usually shake at a much lower kP than the simulation does.

**Before enabling**

- Update every value in `ArmConstants.java` for your mechanism, including both CAN IDs.
- Lower `CRUISE_VELOCITY` to about 0.1 and `ACCELERATION` to about 0.2.
- Keep people out of the arm's whole swing, and have someone ready to disable.
- Put the calculated kG in `ArmConstants.java`. Leave the other gains at 0 for now.

The [competition checklist](COMPETITION_CHECKLIST.md) has these steps in a form you can tick off, with a pass test for each.

**Then, in this order**

1. **Sensor direction.** With the robot disabled, lift the arm by hand. `Angle (deg)` must increase. If it decreases, flip `CANCODER_CLOCKWISE_IS_UP`.
2. **Zero.** Hold the arm horizontal, checked with a level. Read the position in Tuner, in rotations. Subtract that from `CANCODER_OFFSET`, redeploy, and check that it reads 0. Do the direction first, because changing it changes the reading.
3. **Motor direction.** The CANcoder can't tell you this. Restart, enable in Teleoperated, and apply a small positive voltage in Tuner, raising it from 0. The arm must go **up**. If it pushes down, disable and flip `MOTOR_CLOCKWISE_IS_UP`. The simulation can't catch either direction mistake, because it uses the same constants.
4. **kG and kS, in Phoenix Tuner, with the arm near horizontal.** Phoenix keeps repeating the last request the robot code made, which can compete with Tuner's. After a restart there isn't one yet.

   There is one difference from simulation. The simulation has no friction. On a real arm, friction helps, and **a range of voltages** will hold it. Find both ends: the voltage where it just starts to creep up, and the one where it just starts to creep down. kG is halfway between them. **kS**, the friction voltage, is half the difference.

   If the result is far from your calculation, don't just accept it. Check the mass, the balance point, the gearing and the zero.

   Copy the final values into `ArmConstants.java`. The robot code sends all its gains to the Talon at startup and whenever a tunable changes, so gains typed only into Tuner will be overwritten.
5. **kV.** Friction would spoil the one-voltage method from step 4, so apply two upward voltages and read the velocity for each as the arm passes horizontal. `kV = (volts2 - volts1) / (velocity2 - velocity1)`. Expect the measured value to be a little higher than the calculated one, because the calculation leaves out losses in the motor and gearbox. Two voltages cancel friction that stays the same at any speed, but not losses that grow with speed. If it is within about 20% of your calculation, use the measured value. If not, check the gearing, the units and whether something is binding. WPILib's SysId tool is a more thorough way to measure these.
6. **Feedforward only.** Keep kP and kD at 0 and make a slow move. It should roughly follow the profile.
7. **Feedback.** Start at about a quarter of the LQR gains and work up. Stop when it is good enough.
8. **Speed.** Raise the profile limits a little at a time.

Write down the predicted and measured value for each gain. The differences tell you what your model is missing.

## What goes wrong

| What you see | Likely cause |
| --- | --- |
| Runs away from the target | Sensor or motor direction is wrong. Disable, and check step 3, or step 7 on a robot |
| Doesn't move at all | kV and kP are both 0. kG only holds |
| Trails the profile while moving, then catches up | kV too low |
| Leads the profile while moving | kV too high |
| Stops a little low, or a little high | kG too small, or too large |
| Holds well at one angle and not at others | Zero is wrong, or the balance point isn't on the line you're calling the arm |
| Every angle is off by the same amount | `CANCODER_OFFSET` is wrong |
| Shakes or overshoots at the target | kP too high. In simulation this took about kP = 1500 |
| Motor buzzes and `Volts` is jagged | kD too high. Try kD = 80 to see it |
| Falls behind only on fast moves, with `Volts` flat at 12 | The profile asks for too much. Top speed at horizontal is `(12 - kG) / kV = 1.6` rotations/s. Try `CRUISE_VELOCITY = 2` |

## Check yourself

1. The arm's mass doubles, with the same shape. Which of kG, kV and kA change?
2. You swap the 60:1 gearbox for 120:1. What happens to kG and kV?
3. You move a heavy gripper closer to the pivot. What changes?
4. At what angle does gravity need no voltage? What happens to the sign past it?

<details>
<summary>Answers</summary>

1. kG and kA double. kV stays the same, because it depends only on the motor and gearing.
2. kG halves, because the motor has twice the leverage. kV doubles, because the motor must spin twice as fast.
3. The balance point moves in, so kG drops. The inertia drops too, and by more, so kA drops. kV doesn't change.
4. Straight up, 90°. Past it, gravity pulls the arm backward, the cosine is negative, and the voltage holding it is negative.

</details>
