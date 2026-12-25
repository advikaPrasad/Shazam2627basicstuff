package org.firstinspires.ftc.teamcode;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

@Autonomous(name = "Shazam Auto 3!", group = "Autonomous",
        preselectTeleOp = "Shazam teleop Break! ")
@Config
public class ShazamAuto3 extends LinearOpMode {

    public static String SHOOTER_NAME = "outtake";
    public static String FEEDER_NAME  = "intake";

    public static double TICKS_PER_INCH        = 41.8;
    public static double STRAFE_TICKS_PER_INCH = 48.0;
    public static double DRIVE_POWER  = 0.60;
    public static double STRAFE_POWER = 0.50;
    public static double HEADING_KP   = 0.02;
    public static double MAX_HEADING_CORRECTION = 0.30;

    public static double SHOOTER_POWER  = 1.0;
    public static double FEEDER_POWER   = 1.0;
    public static double SPINUP_SECONDS = 1.5;
    public static double SHOOT_SECONDS  = 4.0;

    public static double AIM_TURN_DEGREES = 0.0;
    public static double TURN_KP          = 0.015;
    public static double MIN_TURN_POWER   = 0.12;
    public static double TURN_TOLERANCE_DEGREES = 2.0;
    public static double TURN_TIMEOUT_SECONDS   = 2.0;

    public static double CLEAR_STRAFE_INCHES = 30.0;
    public static double DRIVE_UP_INCHES     = 97.0;
    public static double PARK_STRAFE_INCHES  = 16.0;
    public static double MOVE_TIMEOUT_SECONDS = 6.0;
    public static double AUTO_BUDGET_SECONDS  = 28.0;

    public static RevHubOrientationOnRobot.LogoFacingDirection LOGO_FACING =
            RevHubOrientationOnRobot.LogoFacingDirection.UP;
    public static RevHubOrientationOnRobot.UsbFacingDirection USB_FACING =
            RevHubOrientationOnRobot.UsbFacingDirection.FORWARD;

    private DcMotor frontLeft, backLeft, frontRight, backRight;
    private DcMotor[] drive;
    private DcMotor shooter, feeder;
    private IMU imu;
    private double targetHeadingDeg;

    private final ElapsedTime matchTimer = new ElapsedTime();

    private boolean red = true;
    private boolean parkToRight = false;
    private boolean doShoot = true;
    private boolean doPark = true;

    @Override
    public void runOpMode() {
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());
        initHardware();
        selectOptionsUntilStart();
        if (!opModeIsActive()) return;

        matchTimer.reset();
        try {
            if (imu != null) {
                imu.resetYaw();
                targetHeadingDeg = 0;
            }

            if (doShoot && timeLeft()) {
                turnToHeading(AIM_TURN_DEGREES, "Aim");
                shootPreloads();
                turnToHeading(0, "Square up");
            }

            if (doPark && timeLeft()) {
                double side = parkToRight ? 1 : -1;
                strafeInches(side * CLEAR_STRAFE_INCHES, "Clear HIVE");
                driveInches(DRIVE_UP_INCHES, "Drive up field");
                strafeInches(side * PARK_STRAFE_INCHES, "Park");
            }

            stopDrive();
            status("Done", "Finished in %.1f s", matchTimer.seconds());
            while (opModeIsActive()) { idle(); }
        } finally {
            stopAll();
        }
    }

    private void initHardware() {
        frontLeft  = hardwareMap.dcMotor.get("fl");
        backLeft   = hardwareMap.dcMotor.get("bl");
        frontRight = hardwareMap.dcMotor.get("fr");
        backRight  = hardwareMap.dcMotor.get("br");
        drive = new DcMotor[]{frontLeft, backLeft, frontRight, backRight};

        frontLeft.setDirection(DcMotorSimple.Direction.FORWARD);
        backLeft.setDirection(DcMotorSimple.Direction.FORWARD);
        frontRight.setDirection(DcMotorSimple.Direction.REVERSE);
        backRight.setDirection(DcMotorSimple.Direction.REVERSE);
        for (DcMotor m : drive) {
            m.setPower(0);
            m.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
            m.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            m.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        }

        shooter = hardwareMap.tryGet(DcMotor.class, SHOOTER_NAME);
        feeder  = hardwareMap.tryGet(DcMotor.class, FEEDER_NAME);
        if (shooter != null) {
            shooter.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            shooter.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            shooter.setPower(0);
        }
        if (feeder != null) {
            feeder.setDirection(DcMotorSimple.Direction.FORWARD);
            feeder.setPower(0);
        }

        imu = hardwareMap.tryGet(IMU.class, "imu");
        if (imu != null) {
            imu.initialize(new IMU.Parameters(new RevHubOrientationOnRobot(LOGO_FACING, USB_FACING)));
        }
    }

    private void selectOptionsUntilStart() {
        boolean prevA = false, prevY = false;
        while (!isStarted() && !isStopRequested()) {
            if (gamepad1.x) red = true;
            if (gamepad1.b) red = false;
            if (gamepad1.dpad_left)  parkToRight = false;
            if (gamepad1.dpad_right) parkToRight = true;
            if (gamepad1.a && !prevA) doShoot = !doShoot;
            if (gamepad1.y && !prevY) doPark = !doPark;
            prevA = gamepad1.a;
            prevY = gamepad1.y;

            telemetry.addLine("=== Shazam Auto: bottom wall start, CELL straight ahead ===");
            telemetry.addData("Alliance (X/B)", red ? "RED" : "BLUE");
            telemetry.addData("Park box is to the robot's (D-pad)", parkToRight ? "RIGHT" : "LEFT");
            telemetry.addData("Aim turn", "%.0f deg (+ = left)", AIM_TURN_DEGREES);
            telemetry.addData("Shoot preloads (A)", doShoot ? "YES" : "no");
            telemetry.addData("Park in LOADING ZONE (Y)", doPark ? "YES" : "no");
            telemetry.addLine();
            telemetry.addData("Shooter '" + SHOOTER_NAME + "'", shooter != null ? "ok" : "NOT FOUND");
            telemetry.addData("Feeder '" + FEEDER_NAME + "'", feeder != null ? "ok" : "NOT FOUND");
            telemetry.addData("IMU", imu != null ? String.format("ok, yaw %.1f", yawDeg()) : "not found (open loop)");
            telemetry.update();
            sleep(50);
        }
    }

    private void shootPreloads() {
        if (shooter == null) { status("Shoot", "skipped: shooter not found"); return; }
        shooter.setPower(SHOOTER_POWER);
        ElapsedTime t = new ElapsedTime();
        while (opModeIsActive() && t.seconds() < SPINUP_SECONDS) {
            status("Shoot", "spinning up %.1f / %.1f s", t.seconds(), SPINUP_SECONDS);
        }
        if (feeder != null) feeder.setPower(FEEDER_POWER);
        t.reset();
        while (opModeIsActive() && t.seconds() < SHOOT_SECONDS) {
            status("Shoot", "feeding %.1f / %.1f s", t.seconds(), SHOOT_SECONDS);
        }
        if (feeder != null) feeder.setPower(0);
        shooter.setPower(0);
    }

    private void driveInches(double inches, String label) {
        moveEncoders(Math.signum(inches) * DRIVE_POWER, 0,
                Math.abs(inches) * TICKS_PER_INCH, label);
    }

    private void strafeInches(double inches, String label) {
        moveEncoders(0, Math.signum(inches) * STRAFE_POWER,
                Math.abs(inches) * STRAFE_TICKS_PER_INCH, label);
    }

    private void moveEncoders(double forward, double right, double targetTicks, String label) {
        if (targetTicks <= 0) return;
        resetDriveEncoders();
        ElapsedTime t = new ElapsedTime();
        double ticks = 0;
        while (opModeIsActive() && ticks < targetTicks && t.seconds() < MOVE_TIMEOUT_SECONDS) {
            mecanum(forward, right, headingCorrection());
            ticks = averageAbsTicks();
            status(label, "%.0f / %.0f ticks, heading err %.1f", ticks, targetTicks,
                    imu == null ? 0 : angleDiff(targetHeadingDeg, yawDeg()));
        }
        stopDrive();
        sleep(100);
    }

    private void turnToHeading(double headingDeg, String label) {
        if (imu == null || Math.abs(angleDiff(headingDeg, yawDeg())) <= TURN_TOLERANCE_DEGREES) {
            targetHeadingDeg = headingDeg;
            return;
        }
        ElapsedTime t = new ElapsedTime();
        double error = angleDiff(headingDeg, yawDeg());
        while (opModeIsActive() && Math.abs(error) > TURN_TOLERANCE_DEGREES
                && t.seconds() < TURN_TIMEOUT_SECONDS) {
            double turn = -TURN_KP * error;
            if (Math.abs(turn) < MIN_TURN_POWER) turn = Math.copySign(MIN_TURN_POWER, turn);
            turn = Math.max(-MAX_HEADING_CORRECTION, Math.min(MAX_HEADING_CORRECTION, turn));
            mecanum(0, 0, turn);
            error = angleDiff(headingDeg, yawDeg());
            status(label, "heading %.1f -> %.1f", yawDeg(), headingDeg);
        }
        stopDrive();
        targetHeadingDeg = headingDeg;
        sleep(100);
    }

    private boolean timeLeft() {
        return opModeIsActive() && matchTimer.seconds() < AUTO_BUDGET_SECONDS;
    }

    private double headingCorrection() {
        if (imu == null) return 0;
        double error = angleDiff(targetHeadingDeg, yawDeg());
        double turn = -HEADING_KP * error;
        return Math.max(-MAX_HEADING_CORRECTION, Math.min(MAX_HEADING_CORRECTION, turn));
    }

    private double yawDeg() {
        return imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES);
    }

    private static double angleDiff(double target, double current) {
        double d = (target - current) % 360;
        if (d >= 180) d -= 360;
        if (d < -180) d += 360;
        return d;
    }

    private void mecanum(double forward, double right, double turn) {
        double d = Math.max(1, Math.abs(forward) + Math.abs(right) + Math.abs(turn));
        frontLeft.setPower((forward + right + turn) / d);
        backLeft.setPower((forward - right + turn) / d);
        frontRight.setPower((forward - right - turn) / d);
        backRight.setPower((forward + right - turn) / d);
    }

    private void resetDriveEncoders() {
        for (DcMotor m : drive) {
            m.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            m.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        }
    }

    private double averageAbsTicks() {
        double sum = 0;
        for (DcMotor m : drive) sum += Math.abs(m.getCurrentPosition());
        return sum / drive.length;
    }

    private void stopDrive() {
        for (DcMotor m : drive) m.setPower(0);
    }

    private void stopAll() {
        stopDrive();
        if (shooter != null) shooter.setPower(0);
        if (feeder != null) feeder.setPower(0);
    }

    private void status(String step, String fmt, Object... args) {
        telemetry.addData("Step", step);
        telemetry.addData("Detail", fmt, args);
        telemetry.addData("Match time", "%.1f s", matchTimer.seconds());
        telemetry.update();
    }
}
