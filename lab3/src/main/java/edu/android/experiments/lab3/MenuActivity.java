package edu.android.experiments.lab3;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.TextView;
import android.widget.Toast;

public final class MenuActivity extends BaseActivity {
    private int fontSize = 16;
    private int fontColor = Color.BLACK;
    private TextView sample;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setTitle(R.string.open_menu);
        setContentView(R.layout.activity_menu);
        sample = findViewById(R.id.sample_text);
        if (state != null) {
            fontSize = state.getInt("font_size", 16);
            fontColor = state.getInt("font_color", Color.BLACK);
        }
        updateText();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.font_menu, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        int selectedSize = fontSize == 10 ? R.id.font_small :
                fontSize == 20 ? R.id.font_large : R.id.font_medium;
        menu.findItem(selectedSize).setChecked(true);
        menu.findItem(fontColor == Color.RED ? R.id.color_red : R.id.color_black).setChecked(true);
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.font_small) fontSize = 10;
        else if (id == R.id.font_medium) fontSize = 16;
        else if (id == R.id.font_large) fontSize = 20;
        else if (id == R.id.color_red) fontColor = Color.RED;
        else if (id == R.id.color_black) fontColor = Color.BLACK;
        else if (id == R.id.ordinary_item) {
            Toast.makeText(this, R.string.ordinary_toast, Toast.LENGTH_SHORT).show();
            return true;
        } else return super.onOptionsItemSelected(item);
        item.setChecked(true);
        updateText();
        return true;
    }

    private void updateText() {
        sample.setTextSize(fontSize); // TextView uses sp for this overload.
        sample.setTextColor(fontColor);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt("font_size", fontSize);
        outState.putInt("font_color", fontColor);
        super.onSaveInstanceState(outState);
    }
}
