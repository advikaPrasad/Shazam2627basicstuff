package org.firstinspires.ftc.teamcode;

import com.acmerobotics.dashboard.config.Config;
import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

@Autonomous(name = "Shazam Auto no od pod", group = "Autonomous")
@Config
public class ShazamAuto extends LinearOpMode {
    private static final int TARGET_TICKS = 2000;
    private static final double DRIVE_POWER = 0.15;
    private static final double HEADING_GAIN = 0.015;
    private static final double MAX_CORRECTION = 0.05;
    private static final double TIMEOUT_SECONDS = 20.0;

    @Override
    public void runOpMode() {
        DcMotor frontLeft = hardwareMap.get(DcMotor.class, "fl");
        DcMotor backLeft = hardwareMap.get(DcMotor.class, "bl");
        DcMotor frontRight = hardwareMap.get(DcMotor.class, "fr");
        DcMotor backRight = hardwareMap.get(DcMotor.class, "br");
        DcMotor[] driveMotors = {frontLeft, backLeft, frontRight, backRight};

        frontLeft.setDirection(DcMotorSimple.Direction.FORWARD);
        backLeft.setDirection(DcMotorSimple.Direction.FORWARD);
        frontRight.setDirection(DcMotorSimple.Direction.REVERSE);
        backRight.setDirection(DcMotorSimple.Direction.REVERSE);

        for (DcMotor motor : driveMotors) {
            motor.setPower(0);
            motor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        }
        frontLeft.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        for (DcMotor motor : driveMotors) {
            motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        }

        IMU imu = hardwareMap.get(IMU.class, "imu");
        // Match these directions to the Control Hub's physical mounting.
        RevHubOrientationOnRobot hubOrientation = new RevHubOrientationOnRobot(
                RevHubOrientationOnRobot.LogoFacingDirection.UP,
                RevHubOrientationOnRobot.UsbFacingDirection.FORWARD);
        if (!imu.initialize(new IMU.Parameters(hubOrientation))) {
            telemetry.addLine("IMU initialization failed.");
            telemetry.update();
            return;
        }

        telemetry.addLine("Ready to crawl forward 20 inches.");
        telemetry.update();
        waitForStart();
        if (!opModeIsActive()) {
            return;
        }

        int ticks = frontRight.getCurrentPosition();
        double startHeading = imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES);
        ElapsedTime timer = new ElapsedTime();
        try {
            while (opModeIsActive() && ticks < TARGET_TICKS && timer.seconds() < TIMEOUT_SECONDS) {
                double heading = imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES);
                double error = AngleUnit.normalizeDegrees(startHeading - heading);
                if (!Double.isFinite(error)) {
                    telemetry.addLine("Invalid IMU heading.");
                    return;
                }

                double correction = Range.clip(error * HEADING_GAIN, -MAX_CORRECTION, MAX_CORRECTION);
                double leftPower = DRIVE_POWER - correction;
                double rightPower = DRIVE_POWER + correction;
                frontLeft.setPower(leftPower);
                backLeft.setPower(leftPower);
                frontRight.setPower(rightPower);
                backRight.setPower(rightPower);

                telemetry.addData("Front-left ticks", "%d / %d", ticks, TARGET_TICKS);
                telemetry.addData("Heading error (deg)", "%.1f", error);
                telemetry.update();
                idle();
                ticks = frontLeft.getCurrentPosition();
            }
            if (opModeIsActive()) {
                telemetry.addLine(ticks >= TARGET_TICKS ? "Target reached." : "Drive timed out.");
            }
        } finally {
            for (DcMotor motor : driveMotors) {
                motor.setPower(0);
            }
            telemetry.addData("Final front-left ticks", "%d / %d", ticks, TARGET_TICKS);
            telemetry.update();
        }
    }
}
