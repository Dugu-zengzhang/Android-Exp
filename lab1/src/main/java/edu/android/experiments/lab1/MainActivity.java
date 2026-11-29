package edu.android.experiments.lab1;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

/** First Android application: XML resources, click handling and saved instance state. */
public class MainActivity extends Activity {
    private static final String STATE_COUNT = "click_count";
    private int clickCount;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        clickCount = state == null ? 0 : state.getInt(STATE_COUNT);
        updateCount();
        findViewById(R.id.hello_button).setOnClickListener(view -> {
            clickCount++;
            updateCount();
            Toast.makeText(this, R.string.welcome_message, Toast.LENGTH_SHORT).show();
        });
    }

    private void updateCount() {
        TextView counter = findViewById(R.id.click_count);
        counter.setText(getString(R.string.click_count, clickCount));
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putInt(STATE_COUNT, clickCount);
        super.onSaveInstanceState(state);
    }
}
