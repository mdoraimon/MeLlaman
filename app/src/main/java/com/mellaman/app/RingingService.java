package com.mellaman.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Person;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;

public class RingingService extends Service {
    public static final String ACTION_RING = "com.mellaman.app.RING";
    public static final String ACTION_STOP = "com.mellaman.app.STOP_RINGING";
    public static final String EXTRA_CONTACT = "contact";

    private static final String CHANNEL_ID = "fake_incoming_calls";
    private static final int NOTIFICATION_ID = 7001;
    private static final long MAX_RING_TIME_MS = 60_000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Ringtone ringtone;
    private Vibrator vibrator;

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }

        String contact = intent == null
                ? Prefs.getContact(this)
                : intent.getStringExtra(EXTRA_CONTACT);
        if (contact == null || contact.trim().isEmpty()) {
            contact = "Trabajo";
        }

        startForeground(NOTIFICATION_ID, buildNotification(contact));
        startRinging();
        handler.removeCallbacksAndMessages(null);
        handler.postDelayed(this::stopSelf, MAX_RING_TIME_MS);
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (ringtone != null && ringtone.isPlaying()) {
            ringtone.stop();
        }
        if (vibrator != null) {
            vibrator.cancel();
        }
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    public static void stop(Context context) {
        context.stopService(new Intent(context, RingingService.class));
        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.cancel(NOTIFICATION_ID);
        }
    }

    private Notification buildNotification(String contact) {
        PendingIntent fullScreenIntent = PendingIntent.getActivity(
                this,
                1,
                new Intent(this, IncomingCallActivity.class)
                        .putExtra(EXTRA_CONTACT, contact)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                                | Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        PendingIntent answerIntent = PendingIntent.getActivity(
                this,
                2,
                new Intent(this, ActiveCallActivity.class)
                        .putExtra(EXTRA_CONTACT, contact)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                | Intent.FLAG_ACTIVITY_CLEAR_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        PendingIntent declineIntent = PendingIntent.getBroadcast(
                this,
                3,
                new Intent(this, CallActionReceiver.class)
                        .setAction(CallActionReceiver.ACTION_DECLINE),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification.Builder builder = new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_app)
                .setContentTitle(contact)
                .setContentText(getString(R.string.incoming_call))
                .setCategory(Notification.CATEGORY_CALL)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setColor(getColor(R.color.green))
                .setContentIntent(fullScreenIntent)
                .setFullScreenIntent(fullScreenIntent, true);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Person person = new Person.Builder()
                    .setName(contact)
                    .setImportant(true)
                    .build();
            builder.setStyle(Notification.CallStyle.forIncomingCall(
                    person,
                    declineIntent,
                    answerIntent
            ));
        } else {
            builder.addAction(
                    new Notification.Action.Builder(
                            null,
                            getString(R.string.decline),
                            declineIntent
                    ).build()
            );
            builder.addAction(
                    new Notification.Action.Builder(
                            null,
                            getString(R.string.answer),
                            answerIntent
                    ).build()
            );
        }

        return builder.build();
    }

    private void createChannel() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Llamadas simuladas",
                NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription("Avisos de llamadas simuladas programadas por ti");
        channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        channel.enableLights(true);
        channel.setLightColor(Color.GREEN);
        channel.setSound(null, null);
        channel.enableVibration(false);
        manager.createNotificationChannel(channel);
    }

    private void startRinging() {
        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();

        Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
        if (uri == null) {
            uri = Settings.System.DEFAULT_NOTIFICATION_URI;
        }
        ringtone = RingtoneManager.getRingtone(this, uri);
        if (ringtone != null) {
            ringtone.setAudioAttributes(attributes);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone.setLooping(true);
            }
            ringtone.play();
        }

        vibrator = getSystemService(Vibrator.class);
        if (vibrator != null && vibrator.hasVibrator()) {
            long[] pattern = {0, 700, 500, 700, 1_200};
            vibrator.vibrate(
                    VibrationEffect.createWaveform(pattern, 0),
                    attributes
            );
        }
    }
}
