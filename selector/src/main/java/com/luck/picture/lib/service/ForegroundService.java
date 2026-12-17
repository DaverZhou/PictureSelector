package com.luck.picture.lib.service;

import android.Manifest;
import android.app.Notification;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.util.Log;
import androidx.core.content.ContextCompat;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.os.IBinder;

import androidx.core.app.NotificationCompat;

import com.luck.picture.lib.BuildConfig;
import com.luck.picture.lib.R;
import com.luck.picture.lib.config.SelectMimeType;
import com.luck.picture.lib.utils.SdkVersionUtils;

/**
 * @author：luck
 * @date：2021/12/2 11:01 上午
 * @describe：ForegroundService
 */
public class ForegroundService extends Service {
    private static final String CHANNEL_ID = BuildConfig.LIBRARY_PACKAGE_NAME + "." + ForegroundService.class.getName();
    private static final String CHANNEL_NAME = BuildConfig.LIBRARY_PACKAGE_NAME;
    private static final int NOTIFICATION_ID = 1;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private static final String EXTRA_AUDIO = "audio";
    private static String requestedOwner;
    private static final String LEGACY_OWNER = "legacy";

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        boolean audio = intent != null && intent.getBooleanExtra(EXTRA_AUDIO, false);
        try {
            Notification notification = createForegroundNotification(audio);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                startForeground(NOTIFICATION_ID, notification, audio
                        ? ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                        : ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA);
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }
        } catch (SecurityException | IllegalStateException e) {
            Log.w(CHANNEL_NAME, "Capture foreground service could not start", e);
            requestedOwner = null;
            stopSelf(startId);
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        stopForeground(true);
        super.onDestroy();
    }

    /**
     * 创建前台通知Notification
     *
     * @return
     */
    private Notification createForegroundNotification(boolean audio) {
        int importance = 0;
        if (SdkVersionUtils.isMaxN()) {
            importance = NotificationManager.IMPORTANCE_HIGH;
        }
        if (SdkVersionUtils.isO()) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance);
            channel.setLightColor(Color.BLUE);
            channel.canBypassDnd();
            channel.setBypassDnd(true);
            channel.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
            NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            notificationManager.createNotificationChannel(channel);
        }
        String contentText = audio
                ? getString(R.string.ps_use_sound) : getString(R.string.ps_use_camera);
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ps_ic_trans_1px)
                .setContentTitle(getAppName())
                .setContentText(contentText)
                .setOngoing(true)
                .build();
    }

    private String getAppName() {
        try {
            PackageInfo packageInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            return packageInfo.applicationInfo.loadLabel(getPackageManager()).toString();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "";
    }

    /**
     * start foreground service
     *
     * @param context
     */
    public static void startForegroundService(Context context, boolean enabled) {
        startForegroundService(context, enabled, SelectMimeType.TYPE_IMAGE);
    }

    public static void startForegroundService(Context context, boolean enabled, int captureType) {
        startForegroundService(context, enabled, captureType, LEGACY_OWNER);
    }

    public static void startForegroundService(Context context, boolean enabled, int captureType, String requestId) {
        if (!enabled || context == null) return;
        if (requestedOwner != null) return;
        boolean audio = captureType == SelectMimeType.TYPE_AUDIO;
        String permission = audio ? Manifest.permission.RECORD_AUDIO : Manifest.permission.CAMERA;
        if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) return;
        Intent intent = new Intent(context, ForegroundService.class).putExtra(EXTRA_AUDIO, audio);
        try {
            ContextCompat.startForegroundService(context, intent);
            requestedOwner = requestId;
        } catch (SecurityException | IllegalStateException e) {
            Log.w(CHANNEL_NAME, "Capture foreground service could not be requested", e);
        }
    }

    public static void stopService(Context context) {
        stopService(context, LEGACY_OWNER);
    }

    public static void stopService(Context context, String requestId) {
        if (context != null && requestId.equals(requestedOwner)) {
            requestedOwner = null;
            context.stopService(new Intent(context, ForegroundService.class));
        }
    }
}
