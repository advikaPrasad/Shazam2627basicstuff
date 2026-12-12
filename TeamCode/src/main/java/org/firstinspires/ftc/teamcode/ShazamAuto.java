package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

@Autonomous(name="Shazam Auto no od pod", group="Autonomous")
public class ShazamAuto extends LinearOpMode {
    private DcMotor frontLeftMotor;
    private DcMotor backLeftMotor;
    private DcMotor frontRightMotor;
    private DcMotor backRightMotor;
    private DcMotor intakeMotor;
    private DcMotor agitatorMotor;
    private DcMotor shooterMotor;

    @Override
    public void runOpMode() {
        frontLeftMotor = hardwareMap.dcMotor.get("fl");
        backLeftMotor = hardwareMap.dcMotor.get("bl");
        frontRightMotor = hardwareMap.dcMotor.get("fr");
        backRightMotor = hardwareMap.dcMotor.get("br");

        frontRightMotor.setDirection(DcMotorSimple.Direction.REVERSE);
        backRightMotor.setDirection(DcMotorSimple.Direction.REVERSE);

        intakeMotor = hardwareMap.dcMotor.get("intake");
        agitatorMotor = hardwareMap.dcMotor.get("agitator");
        shooterMotor = hardwareMap.dcMotor.get("shooter");

        shooterMotor.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        shooterMotor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);

        telemetry.addData("Status", "Auto Initialized (Fixed Shooter, No Pods). Ready!");
        telemetry.update();

        waitForStart();

        if (opModeIsActive()) {
            driveForward(0.8, 0.35);
            runShooter(2.0);
            strafeSideways(1.0, -0.40);
        }

        stopAllMotors();
    }

    private void driveForward(double seconds, double power) {
        double startTime = getRuntime();
        while (opModeIsActive() && (getRuntime() - startTime < seconds)) {
            setDrivePower(power, power, power, power);
            telemetry.addData("Action", "Driving Forward");
            telemetry.addData("Elapsed (s)", getRuntime() - startTime);
            telemetry.update();
            idle();
        }
        setDrivePower(0, 0, 0, 0);
    }

    private void runShooter(double seconds) {
        double startTime = getRuntime();
        while (opModeIsActive() && (getRuntime() - startTime < seconds)) {
            shooterMotor.setPower(1.0);
            if (getRuntime() - startTime >= 0.4) {
                agitatorMotor.setPower(1.0);
            }
            telemetry.addData("Action", "Shooting");
            telemetry.addData("Elapsed (s)", getRuntime() - startTime);
            telemetry.update();
            idle();
        }
        agitatorMotor.setPower(0.0);
        shooterMotor.setPower(0.0);
    }

    private void strafeSideways(double seconds, double strafePower) {
        double startTime = getRuntime();
        while (opModeIsActive() && (getRuntime() - startTime < seconds)) {
            setDrivePower(strafePower, -strafePower, -strafePower, strafePower);
            telemetry.addData("Action", "Strafing Sideways");
            telemetry.addData("Elapsed (s)", getRuntime() - startTime);
            telemetry.update();
            idle();
        }
        setDrivePower(0, 0, 0, 0);
    }

    private void setDrivePower(double fl, double bl, double fr, double br) {
        frontLeftMotor.setPower(fl);
        backLeftMotor.setPower(bl);
        frontRightMotor.setPower(fr);
        backRightMotor.setPower(br);
    }

    private void stopAllMotors() {
        setDrivePower(0, 0, 0, 0);
        intakeMotor.setPower(0);
        agitatorMotor.setPower(0);
        shooterMotor.setPower(0);
    }
}