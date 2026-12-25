package com.custom.dadabadge;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

public class BadgeService extends Service {
    private static final String CHANNEL_ID = "dada_keep_channel";
    private static final int NOTIFY_ID = 1001;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) {
            // 重要程度设为 DEFAULT，确保状态栏左上角显示图标且不发出提示音/弹窗
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "京东秒送骑士状态指示", NotificationManager.IMPORTANCE_DEFAULT);
            channel.setSound(null, null);
            channel.enableVibration(false);
            nm.createNotificationChannel(channel);
        }

        // 点击通知栏卡片时，直接拉起京东秒送骑士
        Intent launchIntent = getPackageManager().getLaunchIntentForPackage("com.dada.mobile.android");
        PendingIntent pi = null;
        if (launchIntent != null) {
            pi = PendingIntent.getActivity(
                    this, 0, launchIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        }

        Notification.Builder builder = new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("京东秒送骑士")
                .setContentText("在线运行中")
                .setSmallIcon(R.drawable.ic_dada_status)
                .setOngoing(true)
                .setOnlyAlertOnce(true);

        if (pi != null) {
            builder.setContentIntent(pi);
        }

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFY_ID, builder.build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFY_ID, builder.build());
        }

        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
