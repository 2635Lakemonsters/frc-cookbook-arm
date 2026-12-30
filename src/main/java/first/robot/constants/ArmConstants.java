package first.robot.constants;

import org.wpilib.math.system.DCMotor;

/**
 * Every number that describes the arm.
 *
 * <p>Conventions, used everywhere in this project:
 *
 * <ul>
 *   <li>Angle is in arm rotations, velocity in rotations per second, mass in kg.
 *   <li>Zero is the arm horizontal, pointing forward. Straight up is 0.25.
 *   <li>Up from horizontal is positive. Positive voltage turns the arm that way.
 * </ul>
 *
 * <p>Angles are written in degrees here and converted, because degrees are easier to picture.
 *
 * <p>The mechanism is made up. Search for TODO to find every value to replace with your own.
 */
public final class ArmConstants {
  // --- Hardware ---
  // TODO: your CAN IDs.
  public static final int MOTOR_ID = 20;
  public static final int CANCODER_ID = 21;

  // TODO: check on your robot.
  /** True if the motor must turn clockwise to raise the arm. Check this on the robot! */
  public static final boolean MOTOR_CLOCKWISE_IS_UP = false;

  // TODO: check on your robot.
  /** True if the CANcoder sees clockwise rotation when the arm rises. Check this on the robot! */
  public static final boolean CANCODER_CLOCKWISE_IS_UP = false;

  // TODO: measure with your arm horizontal.
  /** Added to the CANcoder reading so that it reads 0 with the arm horizontal. In rotations. */
  public static final double CANCODER_OFFSET = 0.0;

  // --- Mechanism: the numbers the model is calculated from ---
  // TODO: your motor type, how many, and FOC or not.
  /**
   * One Kraken X60, without FOC. WPILib uses these figures at 12 V: stall torque 7.157 N*m, stall
   * current 374.4 A, free speed 6065 RPM.
   */
  public static final DCMotor MOTOR = DCMotor.getKrakenX60(1);

  // TODO: your gear ratio.
  /** Motor turns per arm turn. */
  public static final double GEARING = 60.0;

  // TODO: weigh your arm, or get it from CAD.
  /** Everything that swings, in kg. */
  public static final double ARM_MASS = 6.0;

  // TODO: find your balance point.
  /** Distance from the pivot to the center of mass (the balance point), in meters. */
  public static final double CENTER_OF_MASS = 0.45;

  // TODO: get this from the CAD model of your arm.
  /** Moment of inertia about the pivot, in kg*m^2. CAD can tell you this. */
  public static final double MOMENT_OF_INERTIA = 1.6;

  // TODO: measure your arm.
  /** Distance from the pivot to where the game piece is held, in meters. */
  public static final double ARM_LENGTH = 0.70;

  // TODO: weigh your game piece.
  /** The game piece, in kg. Not part of ARM_MASS, because it comes and goes. */
  public static final double GAME_PIECE_MASS = 1.0;

  // TODO: your arm's safe range of travel.
  public static final double MIN_ANGLE = -30 / 360.0;
  public static final double MAX_ANGLE = 110 / 360.0;

  // TODO: choose a current limit for your robot.
  /** Limits the motor's torque, in amps (stator current). */
  public static final double CURRENT_LIMIT = 60;

  // --- Motion profile ---
  // TODO: how fast your arm should move.
  public static final double CRUISE_VELOCITY = 0.5; // rotations/s
  public static final double ACCELERATION = 2.0; // rotations/s^2

  // --- Gains: all start at zero on purpose. You find each one in the recipe. ---
  // TODO: find these for your robot with the recipe. Leave them at 0 until then.
  public static final double KG = 0.0; // volts to hold the arm horizontal (steps 2 and 3)
  public static final double KV = 0.0; // volts per rotation/s (step 4)
  public static final double KA = 0.0; // volts per rotation/s^2 (step 4)
  public static final double KS = 0.0; // volts to overcome friction (step 7, real robot only)
  public static final double KP = 0.0; // volts per rotation of error (steps 5 and 6)
  public static final double KD = 0.0; // volts per rotation/s of error (steps 5 and 6)

  /** Extra volts to hold the game piece, arm horizontal (step 5). Slot 1 uses KG plus this. */
  public static final double KG_GAME_PIECE = 0.0;

  // --- LQR: how much error, and how much voltage, is acceptable? ---
  public static final double LQR_ANGLE_ERROR = 5 / 360.0;
  public static final double LQR_VELOCITY_ERROR = 0.5; // rotations/s
  public static final double LQR_VOLTS = 6.0; // V

  // --- Angles ---
  // TODO: your angles, and how close is close enough.
  public static final double BOTTOM = -20 / 360.0;
  public static final double MIDDLE = 0.0; // horizontal, where gravity pulls hardest
  public static final double TOP = 90 / 360.0;
  public static final double TOLERANCE = 2 / 360.0;

  private ArmConstants() {}
}
