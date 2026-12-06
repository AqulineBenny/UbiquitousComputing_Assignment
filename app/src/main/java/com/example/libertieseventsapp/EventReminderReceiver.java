package com.example.libertieseventsapp;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

public class EventReminderReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "event_reminders";

    @Override
    public void onReceive(Context context, Intent intent) {

        String eventId = intent.getStringExtra("eventId");
        String eventTitle = intent.getStringExtra("eventTitle");

        if (eventTitle == null || eventTitle.trim().isEmpty()) {
            eventTitle = "Community event";
        }

        createNotificationChannel(context);

        // Android 13 and later require notification permission.
        if (Build.VERSION.SDK_INT >= 33) {

            if (context.checkSelfPermission(
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(
                        Context.NOTIFICATION_SERVICE
                );

        if (notificationManager == null) {
            return;
        }

        Notification.Builder builder;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(context, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(context);
            builder.setPriority(Notification.PRIORITY_DEFAULT);
        }

        builder.setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Event reminder")
                .setContentText(eventTitle + " is coming up soon.")
                .setStyle(
                        new Notification.BigTextStyle()
                                .bigText(
                                        "A reminder that "
                                                + eventTitle
                                                + " is coming up soon. Open Liberties Events to view the event details."
                                )
                )
                .setAutoCancel(true);

        int notificationId = eventId == null
                ? (int) System.currentTimeMillis()
                : eventId.hashCode() & 0x7fffffff;

        notificationManager.notify(notificationId, builder.build());
    }

    private void createNotificationChannel(Context context) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Event reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
            );

            channel.setDescription(
                    "Notifications reminding users about events they subscribed to."
            );

            NotificationManager notificationManager =
                    context.getSystemService(NotificationManager.class);

            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }
}