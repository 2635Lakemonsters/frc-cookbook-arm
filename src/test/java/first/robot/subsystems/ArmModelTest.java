package first.robot.subsystems;

import static first.robot.constants.ArmConstants.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.wpilib.hardware.hal.HAL;
import org.wpilib.simulation.SingleJointedArmSim;

/** Checks the calculated numbers against WPILib's arm physics. No motor controller involved. */
class ArmModelTest {
  private final ArmModel model =
      new ArmModel(MOTOR, GEARING, ARM_MASS, CENTER_OF_MASS, MOMENT_OF_INERTIA);

  @BeforeAll
  static void startHal() {
    HAL.initialize();
  }

  /** The same equivalent rod that ArmSimulation uses. */
  private static SingleJointedArmSim sim(double startRadians) {
    return new SingleJointedArmSim(
        MOTOR,
        GEARING,
        MOMENT_OF_INERTIA,
        1.5 * MOMENT_OF_INERTIA / (ARM_MASS * CENTER_OF_MASS),
        MIN_ANGLE * 2 * Math.PI,
        MAX_ANGLE * 2 * Math.PI,
        true,
        startRadians);
  }

  /** Holds the gravity voltage, plus some extra, and returns the velocity in rotations/s. */
  private double velocity(double startRadians, double extraVolts) {
    var sim = sim(startRadians);
    for (int i = 0; i < 60; i++) {
      sim.setInputVoltage(model.kG * Math.cos(sim.getAngle()) + extraVolts);
      sim.update(0.005);
    }
    return sim.getVelocity() / (2 * Math.PI);
  }

  @Test
  void fallsAtZeroVolts() {
    var sim = sim(0.0);
    sim.update(0.1);
    assertTrue(sim.getVelocity() < -0.05);
  }

  @Test
  void holdsStillAtKgTimesCosine() {
    for (double degrees : new double[] {-20, 0, 45, 100}) {
      assertEquals(0.0, velocity(Math.toRadians(degrees), 0.0), 0.001);
    }
  }

  @Test
  void extraVoltageGivesTheSpeedKvPredicts() {
    assertEquals(0.1, velocity(0.0, model.kV * 0.1), 0.002);
  }

  @Test
  void ourStateSpaceModelMatchesWpilib() {
    var wpilib =
        org.wpilib.math.system.Models.angularPositionFromPhysicalConstants(
            MOTOR, MOMENT_OF_INERTIA, GEARING);
    // WPILib works in radians, so its input matrix is 2 pi times ours. A is the same.
    assertTrue(model.stateSpace().getA().isEqual(wpilib.getA(), 0.3));
    assertEquals(
        wpilib.getB().get(1, 0), model.stateSpace().getB().get(1, 0) * 2 * Math.PI, 0.001);
  }
}
