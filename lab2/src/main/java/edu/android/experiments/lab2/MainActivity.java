package edu.android.experiments.lab2;

import android.content.Intent;
import android.os.Bundle;

public class MainActivity extends BaseActivity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        findViewById(R.id.open_linear).setOnClickListener(v -> open(LinearActivity.class));
        findViewById(R.id.open_table).setOnClickListener(v -> open(TableActivity.class));
        findViewById(R.id.open_calculator).setOnClickListener(v -> open(CalculatorActivity.class));
        findViewById(R.id.open_space).setOnClickListener(v -> open(SpaceActivity.class));
        findViewById(R.id.open_tasks).setOnClickListener(v -> open(TasksActivity.class));
    }

    private void open(Class<?> screen) { startActivity(new Intent(this, screen)); }
}
