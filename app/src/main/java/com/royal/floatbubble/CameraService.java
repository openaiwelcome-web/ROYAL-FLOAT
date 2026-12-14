package com.royal.floatbubble;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.ImageFormat;
import android.hardware.camera2.*;
import android.media.Image;
import android.media.ImageReader;
import android.os.*;
import java.util.Arrays;

public class CameraService extends Service {

    private static final String CHANNEL = "royal_camera";
    private CameraDevice camera;
    private CameraCaptureSession session;
    private ImageReader reader;
    private HandlerThread thread;
    private Handler handler;

    private void notification() {
        NotificationManager nm =
            getSystemService(NotificationManager.class);

        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(
                CHANNEL, "ROYAL FLOAT Camera",
                NotificationManager.IMPORTANCE_LOW));
        }

        Intent stopIntent = new Intent(this, CameraService.class);
        stopIntent.setAction("STOP_CAMERA");

        PendingIntent stop = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT |
            (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));

        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL)
            : new Notification.Builder(this);

        Notification n = builder
            .setContentTitle("ROYAL FLOAT")
            .setContentText("Front camera is active")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause,
                "STOP CAMERA", stop)
            .build();

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(2, n,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA);
        } else {
            startForeground(2, n);
        }
    }

    private void openCamera() {
        try {
            CameraManager manager =
                (CameraManager) getSystemService(CAMERA_SERVICE);

            String selected = null;

            for (String id : manager.getCameraIdList()) {
                CameraCharacteristics c =
                    manager.getCameraCharacteristics(id);

                Integer facing = c.get(
                    CameraCharacteristics.LENS_FACING);

                if (facing != null &&
                    facing == CameraCharacteristics.LENS_FACING_FRONT) {
                    selected = id;
                    break;
                }
            }

            if (selected == null) {
                stopSelf();
                return;
            }

            CameraCharacteristics characteristics =
                manager.getCameraCharacteristics(selected);

            android.util.Size[] sizes = characteristics
                .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                .getOutputSizes(ImageFormat.YUV_420_888);

            android.util.Size size = sizes[0];

            reader = ImageReader.newInstance(
                size.getWidth(), size.getHeight(),
                ImageFormat.YUV_420_888, 2);

            reader.setOnImageAvailableListener(r -> {
                Image image = r.acquireLatestImage();
                if (image != null) image.close();
            }, handler);

            manager.openCamera(selected,
                new CameraDevice.StateCallback() {

                @Override
                public void onOpened(CameraDevice device) {
                    camera = device;
                    try {
                        device.createCaptureSession(
                            Arrays.asList(reader.getSurface()),
                            new CameraCaptureSession.StateCallback() {

                            @Override
                            public void onConfigured(
                                CameraCaptureSession s) {
                                session = s;
                                try {
                                    CaptureRequest.Builder request =
                                        camera.createCaptureRequest(
                                            CameraDevice.TEMPLATE_PREVIEW);

                                    request.addTarget(reader.getSurface());

                                    request.set(
                                        CaptureRequest.CONTROL_MODE,
                                        CameraMetadata.CONTROL_MODE_AUTO);

                                    s.setRepeatingRequest(
                                        request.build(), null, handler);
                                } catch (Exception e) {
                                    stopSelf();
                                }
                            }

                            @Override
                            public void onConfigureFailed(
                                CameraCaptureSession s) {
                                stopSelf();
                            }
                        }, handler);
                    } catch (Exception e) {
                        stopSelf();
                    }
                }

                @Override
                public void onDisconnected(CameraDevice device) {
                    device.close();
                    stopSelf();
                }

                @Override
                public void onError(CameraDevice device, int error) {
                    device.close();
                    stopSelf();
                }
            }, handler);

        } catch (Exception e) {
            stopSelf();
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        notification();

        thread = new HandlerThread("RoyalCamera");
        thread.start();
        handler = new Handler(thread.getLooper());

        openCamera();
    }

    @Override
    public int onStartCommand(
        Intent intent, int flags, int startId) {

        if (intent != null &&
            "STOP_CAMERA".equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }

        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        try {
            if (session != null) session.close();
            if (camera != null) camera.close();
            if (reader != null) reader.close();
            if (thread != null) thread.quitSafely();
        } catch (Exception ignored) {}

        stopForeground(true);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
