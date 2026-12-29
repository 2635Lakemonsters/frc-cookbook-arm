package first.robot.subsystems;

import static first.robot.constants.ArmConstants.*;

import com.ctre.phoenix6.controls.NeutralOut;
import com.ctre.phoenix6.unmanaged.Unmanaged;
import java.util.function.Consumer;
import org.wpilib.backend.NetworkTablesTunableBackend;
import org.wpilib.hardware.hal.HAL;
import org.wpilib.hardware.hal.RobotMode;
import org.wpilib.networktables.NetworkTableInstance;
import org.wpilib.simulation.DriverStationSim;
import org.wpilib.telemetry.DiscardTelemetryBackend;
import org.wpilib.telemetry.TelemetryRegistry;
import org.wpilib.tunable.TunableRegistry;
import org.wpilib.tunable.Tunables;

/** Runs the real Arm code against the simulated arm, without the simulator window. */
class ArmBench implements AutoCloseable {
  final Arm arm;
  final ArmSimulation simulation;

  ArmBench() {
    HAL.initialize();
    DriverStationSim.setDsAttached(true);
    DriverStationSim.setRobotMode(RobotMode.TELEOPERATED);
    DriverStationSim.setEnabled(true);
    DriverStationSim.notifyNewData();
    TunableRegistry.registerBackend(
        "", new NetworkTablesTunableBackend(NetworkTableInstance.getDefault(), "/Tunables"));
    TelemetryRegistry.registerBackend("", new DiscardTelemetryBackend());

    // The simulated Talon outlives each test, so forget where the last test left it.
    arm = new Arm();
    arm.motor.setControl(new NeutralOut());
    var model = new ArmModel(MOTOR, GEARING, ARM_MASS, CENTER_OF_MASS, MOMENT_OF_INERTIA);
    arm.setGains(model.kG, model.kV, model.kA, 0.0, 0.0);
    simulation = new ArmSimulation(arm);
    run(0.6, t -> {});
  }

  /** Runs for some seconds. The Talon simulation runs in real time, so this does too. */
  void run(double seconds, Consumer<Double> every20ms) {
    long start = System.nanoTime();
    int steps = (int) Math.round(seconds / ArmSimulation.PERIOD);
    for (int i = 0; i < steps; i++) {
      long due = start + (long) (i * ArmSimulation.PERIOD * 1e9);
      while (System.nanoTime() < due) {
        Thread.onSpinWait();
      }
      Unmanaged.feedEnable(100);
      simulation.update();
      if (i % 4 == 0) {
        arm.periodic();
        every20ms.accept(i * ArmSimulation.PERIOD);
      }
    }
  }

  @Override
  public void close() {
    arm.close();
    for (String name :
        new String[] {
          "kG",
          "kG game piece",
          "kV",
          "kA",
          "kS",
          "kP",
          "kD",
          "Test volts at horizontal",
          "Sim extra mass (kg)",
          "Sim zero error (deg)"
        }) {
      Tunables.remove("Arm/" + name);
    }
  }
}
