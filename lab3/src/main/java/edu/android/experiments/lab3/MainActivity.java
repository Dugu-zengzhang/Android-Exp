package edu.android.experiments.lab3;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

public final class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        open(R.id.open_list, AnimalListActivity.class);
        open(R.id.open_dialog, DialogActivity.class);
        open(R.id.open_menu, MenuActivity.class);
        open(R.id.open_action, ActionModeActivity.class);
        open(R.id.open_recycler, RecyclerActivity.class);
    }

    private void open(int buttonId, Class<?> destination) {
        findViewById(buttonId).setOnClickListener(view ->
                startActivity(new Intent(this, destination)));
    }
}
