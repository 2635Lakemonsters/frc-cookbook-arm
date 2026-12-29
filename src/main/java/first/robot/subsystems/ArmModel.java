package first.robot.subsystems;

import org.wpilib.math.controller.LinearQuadraticRegulator;
import org.wpilib.math.linalg.VecBuilder;
import org.wpilib.math.numbers.N1;
import org.wpilib.math.numbers.N2;
import org.wpilib.math.system.DCMotor;
import org.wpilib.math.system.LinearSystem;
import org.wpilib.math.system.Models;

/**
 * Predicts how the arm behaves, using only its motor, gearing, mass, balance point and inertia.
 *
 * <p>The whole model is one line: {@code volts = kG * cos(angle) + kV * velocity + kA *
 * acceleration}
 *
 * <p>Spoiler: this does the calculations from steps 2 and 4 of the recipe. Try them yourself first.
 * The tests use this class to check your answers.
 */
public class ArmModel {
  private static final double GRAVITY = 9.8; // m/s^2, the same value SingleJointedArmSim uses

  /** Volts to hold the arm still when it is horizontal. */
  public final double kG;

  /** Extra volts for each rotation/s of velocity. */
  public final double kV;

  /** Extra volts for each rotation/s^2 of acceleration. */
  public final double kA;

  public ArmModel(
      DCMotor motor, double gearing, double mass, double centerOfMass, double momentOfInertia) {
    // WPILib gets these the way step 2 does: R = 12 V / stall current, Kt = stall torque / stall
    // current.
    // More volts -> more current -> more torque on the arm.
    double torquePerVolt = gearing * motor.Kt / motor.R;

    kG = mass * GRAVITY * centerOfMass / torquePerVolt; // torque = m * g * distance
    // torque = inertia * acceleration, with acceleration in radians/s^2
    kA = momentOfInertia * 2 * Math.PI / torquePerVolt;
    // cancels the voltage a spinning motor generates. motor.Kv is in (radians/s) per volt.
    kV = gearing * 2 * Math.PI / motor.Kv;
  }

  /** Feedback gains: volts = kP * (angle error) + kD * (velocity error). */
  public record FeedbackGains(double kP, double kD) {}

  /** The same model in the form WPILib calls "state-space". Gravity is left to kG. */
  public LinearSystem<N2, N1, N2> stateSpace() {
    return Models.linearPositionFromSysId(kV, kA);
  }

  /**
   * Lets LQR choose kP and kD.
   *
   * @param angleError acceptable angle error, in rotations
   * @param velocityError acceptable velocity error, in rotations/s
   * @param volts voltage we are willing to spend on correcting errors
   * @param loopSeconds how often the controller really sees new measurements
   */
  public FeedbackGains lqr(
      double angleError, double velocityError, double volts, double loopSeconds) {
    var lqr =
        new LinearQuadraticRegulator<N2, N1, N2>(
            stateSpace(),
            VecBuilder.fill(angleError, velocityError),
            VecBuilder.fill(volts),
            loopSeconds);
    return new FeedbackGains(lqr.getK().get(0, 0), lqr.getK().get(0, 1));
  }
}
