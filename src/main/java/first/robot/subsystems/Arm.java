package first.robot.subsystems;

import static first.robot.constants.ArmConstants.*;

import com.ctre.phoenix6.BaseStatusSignal;
import com.ctre.phoenix6.CANBus;
import com.ctre.phoenix6.StatusCode;
import com.ctre.phoenix6.StatusSignal;
import com.ctre.phoenix6.configs.CANcoderConfiguration;
import com.ctre.phoenix6.configs.Slot0Configs;
import com.ctre.phoenix6.configs.Slot1Configs;
import com.ctre.phoenix6.configs.SlotConfigs;
import com.ctre.phoenix6.configs.TalonFXConfiguration;
import com.ctre.phoenix6.controls.MotionMagicVoltage;
import com.ctre.phoenix6.controls.VoltageOut;
import com.ctre.phoenix6.hardware.CANcoder;
import com.ctre.phoenix6.hardware.TalonFX;
import com.ctre.phoenix6.signals.GravityTypeValue;
import com.ctre.phoenix6.signals.InvertedValue;
import com.ctre.phoenix6.signals.NeutralModeValue;
import com.ctre.phoenix6.signals.SensorDirectionValue;
import org.wpilib.command2.Command;
import org.wpilib.command2.Commands;
import org.wpilib.command2.SubsystemBase;
import org.wpilib.smartdashboard.Mechanism2d;
import org.wpilib.smartdashboard.MechanismLigament2d;
import org.wpilib.telemetry.Telemetry;
import org.wpilib.tunable.TunableDouble;
import org.wpilib.tunable.Tunables;
import org.wpilib.units.measure.Angle;
import org.wpilib.units.measure.AngularVelocity;
import org.wpilib.units.measure.Voltage;
import org.wpilib.util.Color;
import org.wpilib.util.Color8Bit;

/** The arm. This is the code that runs on the robot; it does not know about simulation. */
public class Arm extends SubsystemBase implements AutoCloseable {
  final TalonFX motor = new TalonFX(MOTOR_ID, new CANBus());
  final CANcoder cancoder = new CANcoder(CANCODER_ID, new CANBus());

  // FOC is off so the motor matches DCMotor.getKrakenX60 in the model.
  private final MotionMagicVoltage moveRequest = new MotionMagicVoltage(0).withEnableFOC(false);
  private final VoltageOut voltsRequest = new VoltageOut(0).withEnableFOC(false);

  // The CANcoder is on the pivot, so the Talon reports arm rotations.
  private final StatusSignal<Angle> angle = motor.getPosition(false);
  private final StatusSignal<AngularVelocity> velocity = motor.getVelocity(false);
  private final StatusSignal<Voltage> volts = motor.getMotorVoltage(false);
  private final StatusSignal<Double> profileAngle = motor.getClosedLoopReference(false);
  private final StatusSignal<Double> profileVelocity = motor.getClosedLoopReferenceSlope(false);

  // Gains you can change while the program runs.
  private final TunableDouble kG = Tunables.addDouble("Arm/kG", KG);
  private final TunableDouble kV = Tunables.addDouble("Arm/kV", KV);
  private final TunableDouble kA = Tunables.addDouble("Arm/kA", KA);
  private final TunableDouble kS = Tunables.addDouble("Arm/kS", KS);
  private final TunableDouble kP = Tunables.addDouble("Arm/kP", KP);
  private final TunableDouble kD = Tunables.addDouble("Arm/kD", KD);
  private final TunableDouble kGGamePiece =
      Tunables.addDouble("Arm/kG game piece", KG_GAME_PIECE);
  private final TunableDouble testVolts = Tunables.addDouble("Arm/Test volts at horizontal", 0.0);

  // Slot 0 is for an empty arm. Slot 1 is the same, plus the extra kG for a game piece.
  private Slot0Configs emptyGains = readGains(0.0);
  private Slot1Configs loadedGains = readLoadedGains();

  private double goal = 0.0;

  private final Mechanism2d drawing = new Mechanism2d(2.0, 1.6);
  private final MechanismLigament2d arm =
      drawing.getRoot("Pivot", 1.0, 0.7).append(new MechanismLigament2d("Arm", ARM_LENGTH, 0));

  public Arm() {
    // A fixed gray tower, so you can see where the pivot is.
    drawing
        .getRoot("Tower base", 1.0, 0.0)
        .append(new MechanismLigament2d("Tower", 0.7, 90, 4, new Color8Bit(Color.GRAY)));

    var sensorConfig = new CANcoderConfiguration();
    sensorConfig.MagnetSensor.MagnetOffset = CANCODER_OFFSET;
    sensorConfig.MagnetSensor.SensorDirection =
        CANCODER_CLOCKWISE_IS_UP
            ? SensorDirectionValue.Clockwise_Positive
            : SensorDirectionValue.CounterClockwise_Positive;
    check("CANcoder", cancoder.getConfigurator().apply(sensorConfig));

    var config = new TalonFXConfiguration();
    // Use the CANcoder for position and velocity. "Remote" needs no Phoenix Pro license.
    config.Feedback.withRemoteCANcoder(cancoder);
    // The CANcoder turns once when the arm turns once.
    config.Feedback.SensorToMechanismRatio = 1.0;
    config.MotorOutput.Inverted =
        MOTOR_CLOCKWISE_IS_UP
            ? InvertedValue.Clockwise_Positive
            : InvertedValue.CounterClockwise_Positive;
    config.MotorOutput.NeutralMode = NeutralModeValue.Brake;

    config.Slot0 = emptyGains;
    config.Slot1 = loadedGains;
    config.MotionMagic.MotionMagicCruiseVelocity = CRUISE_VELOCITY;
    config.MotionMagic.MotionMagicAcceleration = ACCELERATION;

    config.SoftwareLimitSwitch.ForwardSoftLimitEnable = true;
    config.SoftwareLimitSwitch.ForwardSoftLimitThreshold = MAX_ANGLE;
    config.SoftwareLimitSwitch.ReverseSoftLimitEnable = true;
    config.SoftwareLimitSwitch.ReverseSoftLimitThreshold = MIN_ANGLE;
    config.CurrentLimits.StatorCurrentLimitEnable = true;
    config.CurrentLimits.StatorCurrentLimit = CURRENT_LIMIT;

    check("motor", motor.getConfigurator().apply(config));

    BaseStatusSignal.setUpdateFrequencyForAll(
        100, angle, velocity, volts, profileAngle, profileVelocity);

    // For step 6 of the recipe.
    var lqr =
        new ArmModel(MOTOR, GEARING, ARM_MASS, CENTER_OF_MASS, MOMENT_OF_INERTIA)
            .lqr(LQR_ANGLE_ERROR, LQR_VELOCITY_ERROR, LQR_VOLTS, 0.005);
    System.out.printf("LQR suggests: kP = %.0f V/rot, kD = %.1f V/(rot/s)%n", lqr.kP(), lqr.kD());
  }

  private static void check(String device, StatusCode status) {
    if (!status.isOK()) {
      System.err.println("Arm " + device + " configuration failed: " + status);
    }
  }

  /** Moves to an angle, then finishes. The Talon keeps holding the angle afterwards. */
  public Command moveTo(double rotations) {
    return run(() -> setGoal(rotations))
        .until(this::atGoal)
        .withName("Arm to " + Math.round(rotations * 360.0) + " deg");
  }

  /**
   * Applies the "Test volts at horizontal" value (3 V at most), scaled by the cosine of the arm's
   * angle, the way gravity is. There is no other feedforward and no feedback.
   */
  public Command applyTestVolts() {
    return runEnd(
            () -> {
              double atHorizontal = Math.clamp(testVolts.get(), -3.0, 3.0);
              setVolts(atHorizontal * Math.cos(getAngle() * 2 * Math.PI));
            },
            this::stop)
        .withName("Arm test volts");
  }

  /** Switches between the empty and loaded gains. It doesn't interrupt a move. */
  public Command toggleGamePiece() {
    return Commands.runOnce(() -> setHasGamePiece(!hasGamePiece()));
  }

  /**
   * Forgets the last request. Without this, the Talon would carry on with its old request as soon
   * as the robot is enabled again.
   */
  public void stop() {
    motor.stopMotor();
  }

  public void setGoal(double rotations) {
    goal = Math.clamp(rotations, MIN_ANGLE, MAX_ANGLE);
    motor.setControl(moveRequest.withPosition(goal));
  }

  /** Chooses the gain slot: 1 when carrying a game piece, 0 when empty. */
  public void setHasGamePiece(boolean hasGamePiece) {
    moveRequest.withSlot(hasGamePiece ? 1 : 0);
    // The Talon doesn't see the new slot until the request is sent again.
    if (motor.getAppliedControl() == moveRequest) {
      motor.setControl(moveRequest);
    }
  }

  public boolean hasGamePiece() {
    return moveRequest.Slot == 1;
  }

  public void setVolts(double value) {
    motor.setControl(voltsRequest.withOutput(value));
  }

  public boolean atGoal() {
    return Math.abs(goal - getAngle()) < TOLERANCE;
  }

  /** Angle in rotations from horizontal, as of the last {@link #periodic()}. */
  public double getAngle() {
    return angle.getValueAsDouble();
  }

  /** Where the motion profile wants the arm right now, in rotations. */
  public double getProfileAngle() {
    return profileAngle.getValueAsDouble();
  }

  /** Reads the sensors, applies changed gains and publishes the plots. */
  @Override
  public void periodic() {
    BaseStatusSignal.refreshAll(angle, velocity, volts, profileAngle, profileVelocity);

    var empty = readGains(0.0);
    if (!empty.serialize().equals(emptyGains.serialize())) {
      motor.getConfigurator().apply(empty);
      emptyGains = empty;
    }
    var loaded = readLoadedGains();
    if (!loaded.serialize().equals(loadedGains.serialize())) {
      motor.getConfigurator().apply(loaded);
      loadedGains = loaded;
    }

    // Angles are published in degrees. Gains use rotations.
    Telemetry.log("Arm/Goal (deg)", goal * 360.0);
    Telemetry.log("Arm/Profile angle (deg)", getProfileAngle() * 360.0);
    Telemetry.log("Arm/Angle (deg)", getAngle() * 360.0);
    Telemetry.log("Arm/Error (deg)", (getProfileAngle() - getAngle()) * 360.0);
    Telemetry.log("Arm/Profile velocity (rps)", profileVelocity.getValueAsDouble());
    Telemetry.log("Arm/Velocity (rps)", velocity.getValueAsDouble());
    Telemetry.log("Arm/Volts", volts.getValueAsDouble());
    Telemetry.log("Arm/Gain slot", moveRequest.Slot);

    arm.setAngle(getAngle() * 360.0);
    Telemetry.log("Arm/Drawing", drawing);
  }

  /** Replaces the tunable gains. The tests use this, so they work before you've found yours. */
  void setGains(double g, double v, double a, double p, double d) {
    kG.set(g);
    kV.set(v);
    kA.set(a);
    kP.set(p);
    kD.set(d);
  }

  private Slot0Configs readGains(double extraKG) {
    return new Slot0Configs()
        .withGravityType(GravityTypeValue.Arm_Cosine)
        .withKG(kG.get() + extraKG)
        .withKV(kV.get())
        .withKA(kA.get())
        .withKS(kS.get())
        .withKP(kP.get())
        .withKD(kD.get());
  }

  private Slot1Configs readLoadedGains() {
    return Slot1Configs.from(SlotConfigs.from(readGains(kGGamePiece.get())));
  }

  @Override
  public void close() {
    motor.close();
    cancoder.close();
  }
}
