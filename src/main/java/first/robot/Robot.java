package first.robot;

import static first.robot.constants.ArmConstants.*;

import first.robot.constants.DriverConstants;
import first.robot.subsystems.Arm;
import first.robot.subsystems.ArmSimulation;
import org.wpilib.command2.CommandScheduler;
import org.wpilib.command2.Commands;
import org.wpilib.command2.button.CommandGamepad;
import org.wpilib.command2.button.RobotModeTriggers;
import org.wpilib.framework.TimedRobot;

public class Robot extends TimedRobot {
  private final Arm arm = new Arm();
  private final CommandGamepad driver =
      new CommandGamepad(DriverConstants.DRIVER_CONTROLLER_PORT);

  public Robot() {
    configureBindings();

    if (isSimulation()) {
      var simulation = new ArmSimulation(arm);
      addPeriodic(simulation::update, ArmSimulation.PERIOD);
    }
  }

  private void configureBindings() {
    // Teleoperated: press a button to move to an angle.
    driver.faceDown().onTrue(arm.moveTo(BOTTOM)); // Keyboard 0: Z
    driver.faceRight().onTrue(arm.moveTo(MIDDLE)); // Keyboard 0: X
    driver.faceLeft().onTrue(arm.moveTo(TOP)); // Keyboard 0: C

    // Tell the arm it has picked up, or dropped, a game piece.
    driver.faceUp().onTrue(arm.toggleGamePiece()); // Keyboard 0: V

    // Utility: send a fixed voltage, to check the model before trusting any gains.
    RobotModeTriggers.utility().whileTrue(arm.applyTestVolts());

    RobotModeTriggers.disabled()
        .onTrue(Commands.runOnce(arm::stop, arm).ignoringDisable(true));
  }

  @Override
  public void robotPeriodic() {
    CommandScheduler.getInstance().run();
  }
}
