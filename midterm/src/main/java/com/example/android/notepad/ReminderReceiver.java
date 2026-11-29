package com.example.android.notepad;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;

public class ReminderReceiver extends BroadcastReceiver {
    public static final String EXTRA_ID = "note_id";
    private static final String CHANNEL = "todo_reminder";

    @Override public void onReceive(Context context, Intent intent) {
        long id = intent.getLongExtra(EXTRA_ID, -1);
        if (id < 0) return;
        String title = queryTitle(context, id);
        if (title == null || title.isEmpty()) title = "待办";
        notify(context, id, title);
        reschedule(context, id);
    }

    private void notify(Context context, long id, String title) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationChannel channel = new NotificationChannel(CHANNEL, "待办提醒", NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription("待办到时间提醒");
        nm.createNotificationChannel(channel);
        Intent open = new Intent(context, NotesList.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        open.putExtra(NotesList.EXTRA_PIN_ID, id);
        PendingIntent pi = PendingIntent.getActivity(context, (int) id, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = new Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.app_notes)
                .setContentTitle("待办提醒")
                .setContentText(title)
                .setContentIntent(pi)
                .setOngoing(true)
                .setAutoCancel(false);
        nm.notify((int) id, b.build());
    }

    private void reschedule(Context context, long id) {
        Cursor c = context.getContentResolver().query(ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, id),
                new String[]{NotePad.Notes.COLUMN_NAME_REMIND_REPEAT, NotePad.Notes.COLUMN_NAME_REMIND_DAYS}, null, null, null);
        if (c == null) return;
        int repeat = 0, days = 0;
        if (c.moveToFirst()) { repeat = c.getInt(0); days = c.getInt(1); }
        c.close();
        long now = System.currentTimeMillis();
        long next = 0;
        if (repeat == 1) { next = now + 24L * 3600_000L; }
        else if (repeat == 2) { next = now + 7L * 24 * 3600_000L; }
        else if (repeat == 3 && days > 0) { next = now + 24L * 3600_000L; days--; }
        else return;
        ContentValues v = new ContentValues();
        v.put(NotePad.Notes.COLUMN_NAME_REMIND_AT, next);
        v.put(NotePad.Notes.COLUMN_NAME_REMIND_DAYS, days);
        context.getContentResolver().update(ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, id), v, null, null);
        schedule(context, id, next);
    }

    static void schedule(Context context, long id, long at) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra(EXTRA_ID, id);
        PendingIntent pi = PendingIntent.getBroadcast(context, (int) id, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
    }

    private String queryTitle(Context context, long id) {
        Cursor c = context.getContentResolver().query(ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, id),
                new String[]{NotePad.Notes.COLUMN_NAME_TITLE}, null, null, null);
        if (c == null) return null;
        String t = null;
        if (c.moveToFirst()) t = c.getString(0);
        c.close();
        return t;
    }
}
