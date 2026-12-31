# Worksheet: control an arm

Fill this in as you work through [the recipe](ARM_RECIPE.md), so your numbers are in one place. Write each prediction **before** you run it. Include units. Write results to three significant figures, but keep all the digits in your calculator for the next step.

Name: ______________________    Date: ______________

## Given

| Quantity | Value |
| --- | --- |
| Arm mass | 6 kg |
| Pivot to balance point | 0.45 m |
| Moment of inertia | 1.6 kg·m² |
| Gearing | 60 : 1 |
| Game piece | 1 kg, 0.70 m from the pivot |
| Stall torque (12 V, no FOC) | 7.157 N·m |
| Stall current | 374.4 A |
| Free speed | 6065 RPM |
| Current limit | 60 A |

## Calculate

In **Your calculation**, write the formula with your numbers in it. In **Result**, write what you get, with its unit.

| Quantity | Your calculation | Result |
| --- | --- | --- |
| R = 12 / stall current | | |
| Kt = stall torque / stall current | | |
| Torque to hold the arm horizontal | | |
| Torque per volt | | |
| **kG** | | |
| Holding current = kG / R | | |
| Top speed (arm rotations/s) | | |
| **kV** = 12 / top speed | | |
| **kA** = inertia × 2π / torque per volt | | |
| **kG for the game piece** (extra volts) | | |

## Measure

| Quantity | Value |
| --- | --- |
| kG after refining | |
| kG with 0.5 kg extra mass | |
| Added mass, worked back from the two values of kG | |
| Velocity at horizontal with 2 V | |
| kV = (2 − kG) / velocity | |

## Experiments

| Step | Experiment | Predicted | Actual |
| --- | --- | --- | --- |
| 4 | No feedback: final angle after a move to 90° | | |
| 5 | No kV or kA, kP = 100: largest error during the move | | |
| 5 | No kV or kA, kP = 400: largest error during the move | | |
| 5 | 1 kg extra mass, kP = 0: what happens at horizontal | | |
| 5 | 1 kg extra mass, kP = 100: error at horizontal | | |
| 5 | kG 0.05 V low, kP = 50: error at horizontal | | |
| 5 | Constant kG, kP = 100: error at horizontal | | |
| 5 | Constant kG, kP = 100: error at 90° | | |
| 5 | Zero error 10°: angle shown / real angle | | |
| 5 | Game piece, empty gains: error at horizontal | | |
| 5 | Game piece, loaded slot: error at horizontal | | |
| 5 | Empty, but in the loaded slot: error at horizontal | | |

## Feedback gains

| | kP | kD | What you noticed |
| --- | --- | --- | --- |
| Tuned by hand | | | |
| LQR | | | |
| LQR with half the angle error | | | |
| LQR with half the volts | | | |

## Final values for `ArmConstants.java`

| KG | KV | KA | KP | KD | KG_GAME_PIECE |
| --- | --- | --- | --- | --- | --- |
| | | | | | |
