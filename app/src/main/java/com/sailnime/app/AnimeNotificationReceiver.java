package com.sailnime.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.os.Build;

public class AnimeNotificationReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return;
        }

        String title = intent.getStringExtra("title");
        int episode = intent.getIntExtra("episode", 0);

        if (title == null) title = "Anime";

        String message = episode > 0
            ? "Episode " + episode + " dijadwalkan tayang sekarang."
            : "Episode baru dijadwalkan tayang sekarang.";

        Intent launch = context.getPackageManager()
            .getLaunchIntentForPackage(context.getPackageName());

        PendingIntent openApp = null;
        if (launch != null) {
            openApp = PendingIntent.getActivity(
                context,
                title.hashCode(),
                launch,
                PendingIntent.FLAG_UPDATE_CURRENT |
                PendingIntent.FLAG_IMMUTABLE
            );
        }

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {
            builder = new Notification.Builder(context, "sailnime_episodes");
        } else {
            builder = new Notification.Builder(context);
            builder.setPriority(Notification.PRIORITY_DEFAULT);
        }

        builder.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("SAILNIME • " + title)
            .setContentText(message)
            .setAutoCancel(true);

        if (openApp != null) builder.setContentIntent(openApp);

        NotificationManager manager =
            (NotificationManager) context.getSystemService(
                Context.NOTIFICATION_SERVICE
            );

        manager.notify(title.hashCode(), builder.build());
    }
}
