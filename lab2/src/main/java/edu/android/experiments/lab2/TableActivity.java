package edu.android.experiments.lab2;

import android.os.Bundle;
import android.widget.Toast;

public class TableActivity extends BaseActivity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_table);
        int[] rows = {R.id.file_open, R.id.file_save, R.id.file_save_as,
                R.id.file_import, R.id.file_export};
        String[] names = {"Open...", "Save...", "Save As...", "Import...", "Export..."};
        for (int i = 0; i < rows.length; i++) {
            final String name = names[i];
            findViewById(rows[i]).setOnClickListener(v ->
                    Toast.makeText(this, "表格布局演示：" + name, Toast.LENGTH_SHORT).show());
        }
        findViewById(R.id.file_quit).setOnClickListener(v -> finish());
    }
}
