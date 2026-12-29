package first.robot.subsystems;

import static first.robot.constants.ArmConstants.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks the robot code and the simulated devices together. Takes a few seconds: it is real time. */
class ArmTest {
  @Test
  void positiveVoltageRaisesTheArm() {
    try (var bench = new ArmBench()) {
      bench.arm.setVolts(2.0);
      bench.run(0.5, t -> {});
      assertTrue(bench.simulation.getTrueAngle() > MIN_ANGLE + 20 / 360.0);
    }
  }

  @Test
  void talonReportsTheTrueAngleFromTheCancoder() {
    try (var bench = new ArmBench()) {
      bench.arm.setGoal(MIDDLE);
      bench.run(1.5, t -> {});
      assertEquals(
          bench.simulation.getTrueAngle(), bench.arm.getAngle(), 0.5 / 360.0);
    }
  }

  @Test
  void changesGainSlotWhileHoldingButNotAfterStop() {
    try (var bench = new ArmBench()) {
      bench.arm.setGoal(MIDDLE);
      bench.run(0.3, t -> {});
      bench.arm.setHasGamePiece(true);
      bench.run(0.3, t -> {});
      assertEquals(1, bench.arm.motor.getClosedLoopSlot().refresh().getValue());

      bench.arm.stop();
      bench.arm.setHasGamePiece(false);
      assertEquals("NeutralOut", bench.arm.motor.getAppliedControl().getName());
    }
  }

  @Test
  void reachesVerticalAndStaysInsideItsTravel() {
    try (var bench = new ArmBench()) {
      bench.arm.setGoal(TOP);
      bench.run(2.0, t -> assertTrue(bench.simulation.getTrueAngle() < MAX_ANGLE));
      assertEquals(TOP, bench.simulation.getTrueAngle(), TOLERANCE);
      assertTrue(bench.arm.atGoal());
    }
  }
}
