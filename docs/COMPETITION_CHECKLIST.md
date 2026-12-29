# Arm checklist: competition robot

Use this to bring up a real arm. The [recipe](ARM_RECIPE.md) teaches the ideas, and each step here links to the part that explains it. Both use the same code.

**Rule:** don't start a step until the one before it passes. This checklist has not been run on a real robot yet, so adjust the pass values to suit yours.

**An arm can hurt people.** Keep everyone out of its whole swing whenever the robot is enabled, and support it before anyone works on it.

Robot: ______________  Date: ______________  Who: ______________

## 1. Enter the real numbers

Everything goes in `ArmConstants.java`. [Why these matter](ARM_RECIPE.md#step-2-calculate-kg)

| Value | Ours | Where to get it |
| --- | --- | --- |
| Motor type, how many, and FOC or not | | See the notes below |
| Motor and CANcoder CAN IDs | | Tuner |
| Gearing (motor turns per arm turn) | | Count teeth, including any chain stage |
| Mass of everything that swings | | A scale, or CAD |
| Pivot to balance point | | Balance the arm on an edge, or CAD |
| Moment of inertia about the pivot | | CAD |
| Pivot to game piece, and its mass | | Tape measure and scale |
| Travel. Set the limits about 3° inside the hard stops | | Protractor or digital level |

- **FOC:** it needs a Phoenix Pro license, which we don't have, so the code turns it off. If that changes, change `getKrakenX60` to `getKrakenX60Foc`, and set `withEnableFOC(true)` in both places in `Arm.java`.
- **Two motors:** use `getKrakenX60(2)`. The code drives only one motor, so you must also add the second as a follower. Check its direction before the two are mechanically connected.
- **Balance point off the arm's line** (a gripper that sticks out sideways): "horizontal" means the line from the pivot to the balance point is level.
- **CANcoder not on the pivot:** set `SensorToMechanismRatio` in `Arm.java` to CANcoder turns per arm turn. If the CANcoder turns more than once over the arm's travel, it is no longer absolute.

- [ ] **Pass:** two people checked every number separately.

## 2. Calculate the gains and try them in simulation

- [ ] Calculate kG, kV and kA. [How](ARM_RECIPE.md#step-2-calculate-kg)
- [ ] Gearing check: holding current (`kG / R`, per motor) is no more than about half of the full-speed `CURRENT_LIMIT`. If it's more, change the gearing. [Why](ARM_RECIPE.md#is-the-gearing-sensible)
- [ ] Run **Test Robot Code**. `MyGainsTest` passes.
- [ ] Run the simulator and move to every angle.
- [ ] **Pass:** it reaches every angle, and `Volts` stays under about 10. If not, lower the profile limits or change the gearing now, while it's cheap.

## 3. Before first power

- [ ] Kraken and CANcoder firmware are from the same year as the robot code's Phoenix 6, and both CAN IDs are right.
- [ ] Nothing catches when you move the arm by hand through its full travel, including wires and hoses.
- [ ] The CANcoder magnet is fixed to the pivot and can't slip.
- [ ] `CURRENT_LIMIT` is low for now: about twice the holding current from step 2.
- [ ] `CRUISE_VELOCITY = 0.1`, `ACCELERATION = 0.2`, and kV, kA, kS, kP and kD are 0. `KG` is your calculated value.
- [ ] Hands are clear, and one person does nothing but watch, ready to disable.

## 4. Check the sensor, disabled

Lift the arm by hand. [Why](ARM_RECIPE.md#step-7-move-to-the-real-robot)

- [ ] `Angle (deg)` goes **up**. If it goes down, flip `CANCODER_CLOCKWISE_IS_UP`, and redeploy.
- [ ] Hold it level (check with a digital level). Note the position in Tuner, subtract it from `CANCODER_OFFSET`, and redeploy.
- [ ] Hold it at two other angles and measure them.
- [ ] **Pass:** it reads within 1° at level and at both other angles. If only level is right, check the CANcoder's gearing.
- [ ] Power off and on. The reading is unchanged.

## 5. Check motor direction, then refine kG in Phoenix Tuner

Restart the robot code. Enable in Teleoperated, and don't press any angle buttons. Use voltage control in Tuner. [Details](ARM_RECIPE.md#step-7-move-to-the-real-robot)

- [ ] **Only one thing may command the motor.** Leave Tuner's control off, enable, and check that the motor voltage reads 0.
- [ ] Raise the voltage slowly from 0. The arm goes **up**. If it pushes down, **disable**, and flip `MOTOR_CLOCKWISE_IS_UP`.
- [ ] Bring the arm to near level. Tuner does not apply the cosine, so measure only within about 10° of level. It speeds up as it rises past level, so be ready to lower the voltage.
- [ ] Find the voltage where it just starts to creep **up**: ______ V
- [ ] Find the voltage where it just starts to creep **down**: ______ V
- [ ] kG is halfway between them. kS is half the difference, and always positive. Within 0.05 V is close enough, because kP covers the rest. [Why](ARM_RECIPE.md#experiment-how-close-does-kg-need-to-be)
- [ ] **Pass:** kG is within about 20% of your calculation. If not, find out why before going on.

## 6. Measure kV

[Why](ARM_RECIPE.md#step-4-find-kv-and-ka)

- [ ] From near the bottom, apply kG + kS + 0.5 V. Read the velocity as it passes level, then stop.
- [ ] Do it again with kG + kS + 1.0 V.
- [ ] `kV = 0.5 / (velocity2 - velocity1)`
- [ ] **Pass:** kV is within about 20% of your calculation. Use the calculated kA.
- [ ] Put kG, kS, kV and kA in `ArmConstants.java`, and redeploy.

## 7. Slow moves with feedforward only

- [ ] Plot `Profile angle (deg)` and `Angle (deg)`. Move between all the angles.
- [ ] **Pass:** it follows the profile within about 10°, and nothing binds or slips.

## 8. Add feedback

[Why](ARM_RECIPE.md#step-5-add-a-little-feedback)

- [ ] Start with kP = 40. Double it until the error is small enough. If it shakes or overshoots, go back to half.
- [ ] Add a little kD only if it still overshoots.
- [ ] **Pass:** it stops within 2° of every angle, five times in a row, with and without a game piece.
- [ ] Only if it fails **with** the game piece and raising kP makes it shake: use a second gain slot. Set `KG_GAME_PIECE`, and call `setHasGamePiece()` from your sensor. [How](ARM_RECIPE.md#experiment-carrying-a-game-piece)

If that passes, you're done tuning. [LQR](ARM_RECIPE.md#step-6-let-lqr-choose-kp-and-kd) is optional.

## 9. Speed up

- [ ] Raise `CURRENT_LIMIT`, then `CRUISE_VELOCITY` and `ACCELERATION`, a little at a time.
- [ ] **Pass:** step 8 still passes at full speed, and also with a battery that isn't fresh. `Volts` never sits flat at its maximum.

## 10. Record it

- [ ] Final values are in `ArmConstants.java`, not only in Tuner. The code overwrites Tuner's gains.
- [ ] Restart the robot and run every angle once more.
- [ ] Commit the code.

| Gain | Calculated | Final |
| --- | --- | --- |
| kG | | |
| kS | not calculated | |
| kV | | |
| kA | | |
| kP | not calculated | |
| kD | not calculated | |

## In the pit

| Symptom | Check first |
| --- | --- |
| Every angle is off by the same amount | The magnet or CANcoder moved. Redo step 4 |
| Sinks slowly after arriving | kG too low, or something heavier was added |
| Now stops low, but used to be fine | More mass, more friction or a weak battery. Look for a mechanical cause before retuning |
| Holds well at one angle, not at others | Zero is wrong (step 4) |
| Trails the profile on every move | kV too low, or something is binding |
| Trails only on fast moves | Voltage or current limit reached. Slow the profile down |
| Shakes | kP too high, backlash, or a loose frame |
| Overshoots | kP too high, or acceleration too high |
| Doesn't move at all | Wrong CAN ID, breaker, a soft limit, or `Angle (deg)` isn't what you think it is |
| Runs the wrong way | **Disable.** Go back to steps 4 and 5 |

**If the mechanism changed,** don't tune around it:

- **Mass, length or gearing:** go back to step 1.
- **CANcoder or pivot taken apart:** redo step 4.
- **Bearings, chain, springs or added parts:** measure kG and kS again (step 5).
