package org.firstinspires.ftc.teamcode;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose2D;

@TeleOp(name="Shazam teleop thursday 2! ")
@Config
public class ShazamTeleop extends OpMode {
    private DcMotor frontLeftMotor;
    private DcMotor backLeftMotor;
    private DcMotor frontRightMotor;
    private DcMotor backRightMotor;
    private DcMotor intakeMotor;
  //  private DcMotor agitatorMotor;
    private DcMotor shooterMotor;

    FtcDashboard dashboard = FtcDashboard.getInstance();
    public static double intakePower = 0.0;
    public static double shooterPower = 0.0;


    @Override
    public void init() {
        telemetry = new MultipleTelemetry(
                telemetry, dashboard.getTelemetry()
        );
        frontLeftMotor = hardwareMap.dcMotor.get("fl");
        backLeftMotor = hardwareMap.dcMotor.get("bl");
        frontRightMotor = hardwareMap.dcMotor.get("fr");
        backRightMotor = hardwareMap.dcMotor.get("br");

        frontRightMotor.setDirection(DcMotorSimple.Direction.REVERSE);
        backRightMotor.setDirection(DcMotorSimple.Direction.REVERSE);
        intakeMotor = hardwareMap.dcMotor.get("intake");
        shooterMotor = hardwareMap.dcMotor.get("outtake");

        shooterMotor.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        shooterMotor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);


    }
    @Override
     public void loop() {
        double y = -gamepad1.left_stick_y;
        double x = gamepad1.left_stick_x;
        double rx = gamepad1.right_stick_x;

        double denominator = Math.max(Math.abs(y) + Math.abs(x) + Math.abs(rx), 1);
        frontLeftMotor.setPower((y + x + rx) / denominator);
        backLeftMotor.setPower((y - x + rx) / denominator);
        frontRightMotor.setPower((y - x - rx) / denominator);
        backRightMotor.setPower((y + x - rx) / denominator);

//        if (gamepad1.right_bumper ) {
//            intakePower = 1.0;
//        } else {
//            intakePower = 0.0;
//        }
//
//        if (gamepad1.right_trigger > 0.1) {
//            shooterPower = 1.0;
//        } else {
//            shooterPower = 0.0;
//        }

        intakeMotor.setPower(intakePower);
        shooterMotor.setPower(shooterPower);

        telemetry.addData("intake power", intakePower);
        telemetry.addData("shooter power", shooterPower);

        telemetry.update();
    }
};