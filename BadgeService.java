package com.custom.dadabadge;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.IBinder;
import java.util.HashSet;
import java.util.Set;

public class BadgeService extends Service {
    private static final String CHANNEL_ID = "app_keep_channel";
    private final Set<String> activePackages = new HashSet<>();

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;

        String action = intent.getStringExtra("action");
        String pkg = intent.getStringExtra("pkg");
        if (pkg == null || pkg.isEmpty()) return START_NOT_STICKY;

        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null) return START_NOT_STICKY;

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "后台应用状态栏常驻指示", NotificationManager.IMPORTANCE_DEFAULT);
        channel.setSound(null, null);
        channel.enableVibration(false);
        nm.createNotificationChannel(channel);

        int notifyId = Math.abs(pkg.hashCode()) + 1000;

        if ("hide".equals(action)) {
            activePackages.remove(pkg);
            nm.cancel(notifyId);
            // 当所有监控的应用都关闭后，停止前台服务彻底释放资源
            if (activePackages.isEmpty()) {
                stopForeground(STOP_FOREGROUND_REMOVE);
                stopSelf();
            }
            return START_NOT_STICKY;
        }

        // 默认或 action="show"：动态提取目标应用的真实名称与图标
        activePackages.add(pkg);
        PackageManager pm = getPackageManager();
        String appName = getAppName(pm, pkg);
        Icon appIcon = getInstalledAppIcon(pm, pkg);

        Intent launchIntent = pm.getLaunchIntentForPackage(pkg);
        PendingIntent pi = null;
        if (launchIntent != null) {
            pi = PendingIntent.getActivity(
                    this, notifyId, launchIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        }

        Notification.Builder builder = new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle(appName)
                .setContentText("后台运行中")
                .setSmallIcon(appIcon != null ? appIcon : Icon.createWithResource(this, R.drawable.ic_dada_status))
                .setOngoing(true)
                .setOnlyAlertOnce(true);

        if (pi != null) {
            builder.setContentIntent(pi);
        }

        Notification notification = builder.build();

        // 确保前台服务至少绑定一个有效通知，其余应用通过 nm.notify 独立挂载状态栏图标
        if (activePackages.size() == 1) {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(notifyId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(notifyId, notification);
            }
        } else {
            nm.notify(notifyId, notification);
        }

        return START_NOT_STICKY;
    }

    private String getAppName(PackageManager pm, String pkg) {
        try {
            ApplicationInfo info = pm.getApplicationInfo(pkg, 0);
            return pm.getApplicationLabel(info).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    private Icon getInstalledAppIcon(PackageManager pm, String pkg) {
        try {
            Drawable drawable = pm.getApplicationIcon(pkg);
            int size = 96;
            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            drawable.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
            drawable.draw(canvas);
            return Icon.createWithBitmap(bitmap);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public void onDestroy() {
        activePackages.clear();
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
