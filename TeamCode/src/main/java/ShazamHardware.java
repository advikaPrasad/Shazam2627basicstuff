package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose2D;

final class ShazamHardware {
    // Verify these measurements and encoder directions on the physical robot.
    static final double X_OFFSET_MM = -84.0, Y_OFFSET_MM = -168.0;
    static final GoBildaPinpointDriver.EncoderDirection X_POD_DIRECTION =
            GoBildaPinpointDriver.EncoderDirection.FORWARD;
    static final GoBildaPinpointDriver.EncoderDirection Y_POD_DIRECTION =
            GoBildaPinpointDriver.EncoderDirection.FORWARD;
    static final double JOYSTICK_DEAD_ZONE = 0.05f;
    static final double SHOOTER_SPINUP_SECONDS = 0.50;
    private final DcMotor[] motors = new DcMotor[7];
    private static final String[] NAMES = {"fl", "bl", "fr", "br", "intake", "agitator", "shooter"};
    GoBildaPinpointDriver pinpoint;

    void init(HardwareMap map) {
        for (int i = 0; i < motors.length; i++) {
            motors[i] = map.dcMotor.get(NAMES[i]);
            motors[i].setPower(0);
        }
        for (int i = 0; i < 4; i++) {
            motors[i].setDirection(i < 2 ? DcMotorSimple.Direction.FORWARD : DcMotorSimple.Direction.REVERSE);
            motors[i].setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            motors[i].setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        }
        motors[6].setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        motors[6].setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        pinpoint = map.get(GoBildaPinpointDriver.class, "pinpoint");
        pinpoint.setEncoderResolution(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
        pinpoint.setOffsets(X_OFFSET_MM, Y_OFFSET_MM, DistanceUnit.MM);
        pinpoint.setEncoderDirections(X_POD_DIRECTION, Y_POD_DIRECTION);
        pinpoint.resetPosAndIMU();
    }

    void updateSensor() { pinpoint.update(); }
    GoBildaPinpointDriver.DeviceStatus status() { return pinpoint.getDeviceStatus(); }
    Pose2D readyPose() {
        updateSensor();
        return checkedPose();
    }
    Pose2D checkedPose() {
        if (status() != GoBildaPinpointDriver.DeviceStatus.READY)
            throw new IllegalStateException("Pinpoint not ready: " + status());
        Pose2D pose = pinpoint.getPosition();
        if (pose == null || !finite(pose.getX(DistanceUnit.INCH)) ||
                !finite(pose.getY(DistanceUnit.INCH)) || !finite(pose.getHeading(AngleUnit.DEGREES)))
            throw new IllegalStateException("Invalid Pinpoint pose");
        return pose;
    }
    static boolean finite(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }
    static double joystick(double v) {
        if (!finite(v) || Math.abs(v) > 1) throw new IllegalArgumentException("Invalid joystick input");
        return Math.abs(v) <= JOYSTICK_DEAD_ZONE ? 0 : v;
    }
    void drive(double fl, double bl, double fr, double br) {
        double[] powers = {fl, bl, fr, br};
        for (double p : powers) if (!finite(p) || Math.abs(p) > 1)
            throw new IllegalArgumentException("Invalid drive power");
        for (int i = 0; i < 4; i++) motors[i].setPower(powers[i]);
    }
    void mecanum(double forward, double right, double turn) {
        double d = Math.max(1, Math.abs(forward) + Math.abs(right) + Math.abs(turn));
        drive((forward+right+turn)/d, (forward-right+turn)/d,
                (forward-right-turn)/d, (forward+right-turn)/d);
    }
    void intake(boolean on) { motors[4].setPower(on ? 1 : 0); }
    void shooter(boolean on, boolean feed) {
        if (!on) { motors[5].setPower(0); motors[6].setPower(0); }
        else { motors[6].setPower(1); motors[5].setPower(feed ? 1 : 0); }
    }
    String stopAll() {
        String failures = "";
        for (int i = 0; i < motors.length; i++) {
            if (motors[i] == null) continue;
            try { motors[i].setPower(0); }
            catch (RuntimeException e) { failures += (failures.isEmpty() ? "" : ", ") + NAMES[i]; }
        }
        return failures;
    }
}