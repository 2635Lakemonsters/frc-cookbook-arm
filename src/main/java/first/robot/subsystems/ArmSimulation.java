package first.robot.subsystems;

import static first.robot.constants.ArmConstants.*;

import com.ctre.phoenix6.sim.CANcoderSimState;
import com.ctre.phoenix6.sim.ChassisReference;
import com.ctre.phoenix6.sim.TalonFXSimState;
import org.wpilib.simulation.SingleJointedArmSim;
import org.wpilib.system.RobotController;
import org.wpilib.tunable.TunableDouble;
import org.wpilib.tunable.Tunables;

/**
 * Pretends to be the real arm. Only created in simulation.
 *
 * <p>Each step: read the Talon's voltage, work out how the arm moves, then tell the CANcoder and the
 * Talon what their sensors would have seen.
 */
public class ArmSimulation {
  /** Faster than the robot loop, because the real Talon also reacts faster than the robot loop. */
  public static final double PERIOD = 0.005; // s

  private final TalonFXSimState motor;
  private final CANcoderSimState cancoder;

  /** Mass at the end of the arm that the model does not know about, like a new gripper. */
  private final TunableDouble extraMass = Tunables.addDouble("Arm/Sim extra mass (kg)", 0.0);

  /** How far the CANcoder's idea of horizontal is from the truth, like a bad offset. */
  private final TunableDouble zeroError = Tunables.addDouble("Arm/Sim zero error (deg)", 0.0);

  private double simulatedExtraMass = 0.0;
  private SingleJointedArmSim physics = createPhysics(0.0, MIN_ANGLE);

  public ArmSimulation(Arm arm) {
    motor = arm.motor.getSimState();
    motor.Orientation = orientation(MOTOR_CLOCKWISE_IS_UP);
    cancoder = arm.cancoder.getSimState();
    cancoder.Orientation = orientation(CANCODER_CLOCKWISE_IS_UP);
    // Cancels the offset in the robot code, as if the magnet were mounted to need exactly that.
    cancoder.SensorOffset = CANCODER_OFFSET;
  }

  /** Advances the physics by {@link #PERIOD}. */
  public void update() {
    if (extraMass.get() != simulatedExtraMass) {
      simulatedExtraMass = extraMass.get();
      physics = createPhysics(simulatedExtraMass, getTrueAngle());
    }

    motor.setSupplyVoltage(RobotController.getBatteryVoltage());
    cancoder.setSupplyVoltage(RobotController.getBatteryVoltage());
    physics.setInputVoltage(motor.getMotorVoltage());
    physics.update(PERIOD);

    double velocity = physics.getVelocity() / (2 * Math.PI);
    cancoder.setRawPosition(getTrueAngle() + zeroError.get() / 360.0);
    cancoder.setVelocity(velocity);
    // The motor's own sensor is before the gearing.
    motor.setRawRotorPosition(getTrueAngle() * GEARING);
    motor.setRotorVelocity(velocity * GEARING);
  }

  /** The true angle in rotations, which a real robot can never know exactly. */
  public double getTrueAngle() {
    return physics.getAngle() / (2 * Math.PI);
  }

  private static ChassisReference orientation(boolean clockwiseIsUp) {
    return clockwiseIsUp
        ? ChassisReference.Clockwise_Positive
        : ChassisReference.CounterClockwise_Positive;
  }

  private static SingleJointedArmSim createPhysics(double extraMass, double startAngle) {
    double mass = Math.max(0.5, ARM_MASS + extraMass);
    double massTimesDistance = ARM_MASS * CENTER_OF_MASS + (mass - ARM_MASS) * ARM_LENGTH;
    double inertia = MOMENT_OF_INERTIA + (mass - ARM_MASS) * ARM_LENGTH * ARM_LENGTH;

    // SingleJointedArmSim works out gravity from a length, assuming the arm is a plain rod. This
    // is the length of the rod that gravity would treat the same as our arm.
    double equivalentRodLength = 1.5 * inertia / massTimesDistance;

    return new SingleJointedArmSim(
        MOTOR,
        GEARING,
        inertia,
        equivalentRodLength,
        MIN_ANGLE * 2 * Math.PI,
        MAX_ANGLE * 2 * Math.PI,
        true,
        startAngle * 2 * Math.PI);
  }
}
