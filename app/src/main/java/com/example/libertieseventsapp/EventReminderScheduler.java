package com.example.libertieseventsapp;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class EventReminderScheduler {

    public static boolean scheduleReminder(
            Context context,
            String eventId,
            String eventTitle,
            String eventStart) {

        if (eventId == null || eventStart == null) {
            return false;
        }

        Date eventDate = parseEventDate(eventStart);

        if (eventDate == null) {
            return false;
        }

        long currentTime = System.currentTimeMillis();

        long reminderTime = eventDate.getTime() - (24 * 60 * 60 * 1000L);

        if (reminderTime <= currentTime) {
            reminderTime = eventDate.getTime() - (60 * 60 * 1000L);
        }

        if (reminderTime <= currentTime) {
            return false;
        }

        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        if (alarmManager == null) {
            return false;
        }

        Intent intent = new Intent(context, EventReminderReceiver.class);

        intent.setAction("com.example.libertieseventsapp.EVENT_REMINDER");

        intent.putExtra("eventId", eventId);
        intent.putExtra("eventTitle", eventTitle);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                getRequestCode(eventId),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                reminderTime,
                pendingIntent
        );

        return true;
    }

    public static void cancelReminder(Context context, String eventId) {

        if (eventId == null) {
            return;
        }

        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        if (alarmManager == null) {
            return;
        }

        Intent intent = new Intent(context, EventReminderReceiver.class);

        intent.setAction("com.example.libertieseventsapp.EVENT_REMINDER");

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                getRequestCode(eventId),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        alarmManager.cancel(pendingIntent);
        pendingIntent.cancel();
    }

    private static int getRequestCode(String eventId) {
        return eventId.hashCode() & 0x7fffffff;
    }

    private static Date parseEventDate(String value) {

        String[] formats = {
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mmXXX",
                "yyyy-MM-dd'T'HH:mm:ssX",
                "yyyy-MM-dd'T'HH:mmX",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm'Z'",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd'T'HH:mm",
                "yyyy-MM-dd"
        };

        for (String format : formats) {

            try {

                SimpleDateFormat dateFormat =
                        new SimpleDateFormat(format, Locale.getDefault());

                dateFormat.setLenient(false);

                if (format.contains("'Z'")) {
                    dateFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
                }

                ParsePosition position = new ParsePosition(0);

                Date parsedDate = dateFormat.parse(value, position);

                if (parsedDate != null
                        && position.getIndex() == value.length()) {

                    return parsedDate;
                }

            } catch (Exception e) {
            }
        }

        return null;
    }
}