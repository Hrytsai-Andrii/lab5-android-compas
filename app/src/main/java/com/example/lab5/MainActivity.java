package com.example.lab5;

import android.annotation.SuppressLint;
import android.content.pm.ActivityInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.animation.Animation;
import android.view.animation.RotateAnimation;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    private ImageView compassImage;
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Sensor magnetometer;
    private TextView tvDegrees;

    private final float[] lastAccelerometer = new float[3];
    private final float[] lastMagnetometer = new float[3];
    private final float[] smoothedAccelerometer = new float[3];
    private final float[] smoothedMagnetometer = new float[3];
    private boolean lastAccelerometerSet = false;
    private boolean lastMagnetometerSet = false;
    private float currentDegree = 0f;
    private static final float ALPHA = 0.15f;
    private static final float MIN_CHANGE = 0.7f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        compassImage = findViewById(R.id.compass_needle);
        tvDegrees = findViewById(R.id.tv_degrees);

        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
    }

    @Override
    protected void onResume() {
        super.onResume();
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
        sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI);
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
    }

    private void lowPassFilter(float[] input, float[] output) {
        for (int i = 0; i < input.length; i++) {
            output[i] = output[i] + ALPHA * (input[i] - output[i]);
        }
    }

    @SuppressLint("DefaultLocale")
    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor == accelerometer) {
            lowPassFilter(event.values, smoothedAccelerometer);
            System.arraycopy(smoothedAccelerometer, 0, lastAccelerometer, 0, smoothedAccelerometer.length);
            lastAccelerometerSet = true;
        } else if (event.sensor == magnetometer) {
            lowPassFilter(event.values, smoothedMagnetometer);
            System.arraycopy(smoothedMagnetometer, 0, lastMagnetometer, 0, smoothedMagnetometer.length);
            lastMagnetometerSet = true;
        }

        if (lastAccelerometerSet && lastMagnetometerSet) {
            float[] rotationMatrix = new float[9];
            float[] orientation = new float[3];

            if (SensorManager.getRotationMatrix(rotationMatrix, null, lastAccelerometer, lastMagnetometer)) {
                SensorManager.getOrientation(rotationMatrix, orientation);

                float azimuthInDegrees = (float) Math.toDegrees(orientation[0]);
                float normalizedAzimuth = (azimuthInDegrees + 360) % 360;
                float rotationAngle = -normalizedAzimuth;

                float delta = Math.abs(rotationAngle - currentDegree);
                if (delta > 180) delta = 360 - delta;

                if (delta >= MIN_CHANGE) {
                    RotateAnimation ra = new RotateAnimation(
                            currentDegree,
                            rotationAngle,
                            Animation.RELATIVE_TO_SELF, 0.5f,
                            Animation.RELATIVE_TO_SELF, 0.5f
                    );
                    ra.setDuration(200);
                    ra.setFillAfter(true);

                    compassImage.startAnimation(ra);
                    currentDegree = rotationAngle;
                    tvDegrees.setText(String.format("%.0f°", normalizedAzimuth));
                }
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}