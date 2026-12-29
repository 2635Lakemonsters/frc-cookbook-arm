# FRC cookbook: arm

The second recipe in a cookbook that teaches FRC students to control mechanisms, working in simulation before real hardware. It follows the structure of the elevator recipe (`../frc-cookbook-elevator`).

- `docs/ARM_RECIPE.md`: the teaching track, a student lesson in simulation
- `docs/WORKSHEET.md`: a blank sheet for the recipe's calculations, predictions and results. Keep its given values and experiments matching the recipe, and never fill in answers
- `docs/COMPETITION_CHECKLIST.md`: the competition track, for bringing up a real robot. It uses the same code and the same order, and links to the recipe for explanations. Keep it to about two pages, and keep its links to recipe headings working
- `docs/BUILD_GUIDE.md`: how to recreate the project from scratch, for teaching

**When code changes, update all three documents.** The recipe quotes gains and simulated results, so rerun the experiments if the mechanism, gains or simulation change.

## Who it is for

Students who know Java, Commands v2, Phoenix 6, Motion Magic, a gravity feedforward and hand-tuned PID. They do not know where kG, kV and kA come from, or state-space and LQR. Don't re-teach the basics. Introduce maths only when the mechanism needs it, in plain words before symbols.

Order of ideas: conventions, calculate kG, check directions using small voltages either side of kG, refine kG by hand, then kV and kA, feedback, state-space and LQR, hardware.

## Versions

- WPILib 2027 beta, Java 25. Packages are `org.wpilib...`. Check the installed sources in `C:\Users\Public\wpilib\2027` instead of relying on memory.
- **Commands v2** (`org.wpilib.command2`). Don't add Commands v3.
- Phoenix 6 27 beta.

## Conventions

- Angles are arm rotations, velocity rotations/s. Zero is horizontal. Up is positive. Degrees appear only in constants' definitions and in telemetry.
- All mechanism numbers live in `ArmConstants`. The mechanism is made up; it is not the team's robot.
- `Arm` is robot code and must not refer to simulation. `ArmSimulation` is the only simulation class.
- All gains in `ArmConstants` are 0 on purpose. The student finds them, and `MyGainsTest` checks them. Don't fill them in, print them, or put the answers in the recipe before the student needs them. The answers are in the build guide's mentor notes.
- Kt and R are derived from stall torque and stall current at 12 V, without FOC. The team has no Phoenix Pro license, so keep `withEnableFOC(false)` and use `RemoteCANcoder`, not fused or sync.
- `SingleJointedArmSim` works out gravity from a length, assuming a uniform rod. `ArmSimulation` passes an equivalent length so the mass, balance point and inertia are all respected.
- Keep the code short and readable. It is teaching material.

## Commands

Set `JAVA_HOME` to `C:\Users\Public\wpilib\2027\jdk\25` first when using a terminal outside WPILib's VS Code.

- Build: `./gradlew build`
- Test: `./gradlew test`
- Simulate: `./gradlew run`, or **WPILib: Simulate Robot Code**

Close the simulator before building. The Phoenix simulation runs in real time, so tests can't fast-forward it, and only one `Arm` can be active at a time.
