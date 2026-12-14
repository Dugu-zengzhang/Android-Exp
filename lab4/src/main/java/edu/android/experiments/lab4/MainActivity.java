package edu.android.experiments.lab4;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

public final class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        findViewById(R.id.open_photo).setOnClickListener(view ->
                startActivity(new Intent(this, PhotoPickerActivity.class)));
        findViewById(R.id.open_toolbox).setOnClickListener(view ->
                startActivity(new Intent(this, IntentToolboxActivity.class)));
    }
}
