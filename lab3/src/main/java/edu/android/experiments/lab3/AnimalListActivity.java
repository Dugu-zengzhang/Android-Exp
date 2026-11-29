package edu.android.experiments.lab3;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.ListView;
import android.widget.SimpleAdapter;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AnimalListActivity extends BaseActivity {
    private static final String CHANNEL = "animal_selection";
    private String pendingName;
    private boolean permissionRequestPending;

    private final ActivityResultLauncher<String> permission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                permissionRequestPending = false;
                if (granted && pendingName != null) {
                    sendNotification(pendingName);
                } else if (!granted) {
                    Toast.makeText(this, R.string.notification_denied, Toast.LENGTH_LONG).show();
                }
                pendingName = null;
            });

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setTitle(R.string.open_list);
        setContentView(R.layout.activity_list);
        if (state != null) {
            pendingName = state.getString("pending_name");
            permissionRequestPending = state.getBoolean("permission_pending");
        }
        NotificationChannel channel = new NotificationChannel(CHANNEL,
                getString(R.string.notification_channel), NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription(getString(R.string.notification_description));
        getSystemService(NotificationManager.class).createNotificationChannel(channel);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Animal animal : Animal.initial()) {
            Map<String, Object> row = new HashMap<>();
            row.put("name", animal.name);
            row.put("image", animal.image);
            rows.add(row);
        }
        ListView list = findViewById(R.id.animal_list);
        SimpleAdapter adapter = new SimpleAdapter(this, rows, R.layout.row_animal,
                new String[]{"name", "image"}, new int[]{R.id.animal_name, R.id.animal_image});
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            String name = (String) rows.get(position).get("name");
            Toast.makeText(this, name, Toast.LENGTH_SHORT).show();
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                pendingName = name;
                if (!permissionRequestPending) {
                    permissionRequestPending = true;
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS);
                }
            } else {
                sendNotification(name);
            }
        });
    }

    private void sendNotification(String name) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (!manager.areNotificationsEnabled()) {
            Toast.makeText(this, R.string.notification_disabled, Toast.LENGTH_LONG).show();
            return;
        }
        Intent target = new Intent(this, AnimalListActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent content = PendingIntent.getActivity(this, 0, target,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        // Same icon resource as android:icon in the application manifest.
        manager.notify(1, new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_android)
                .setContentTitle(name)
                .setContentText(getString(R.string.notification_body, name))
                .setContentIntent(content)
                .setAutoCancel(true)
                .build());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString("pending_name", pendingName);
        outState.putBoolean("permission_pending", permissionRequestPending);
        super.onSaveInstanceState(outState);
    }
}
