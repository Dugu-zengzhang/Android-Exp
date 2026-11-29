package edu.android.experiments.lab2;

import android.os.Bundle;
import android.graphics.drawable.Drawable;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class SpaceActivity extends BaseActivity {
    private boolean reversed;
    private int travellers = 1;
    private Switch oneWay;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_space);
        setTabIcon(R.id.stations, R.drawable.space_station_icon);
        setTabIcon(R.id.flights, R.drawable.rocket_icon);
        setTabIcon(R.id.rovers, R.drawable.rover_icon);
        oneWay = findViewById(R.id.one_way);
        if (state != null) {
            reversed = state.getBoolean("reversed");
            travellers = state.getInt("travellers", 1);
            oneWay.setChecked(state.getBoolean("one_way"));
        }
        oneWay.setOnCheckedChangeListener((button, checked) -> updateRoute());
        findViewById(R.id.swap).setOnClickListener(v -> { reversed = !reversed; updateRoute(); });
        findViewById(R.id.travellers).setOnClickListener(v -> { travellers = travellers % 6 + 1; updateRoute(); });
        for (int id : new int[]{R.id.stations, R.id.flights, R.id.rovers}) {
            findViewById(id).setOnClickListener(v -> Toast.makeText(this,
                    getString(R.string.selected_tab, ((TextView) v).getText()), Toast.LENGTH_SHORT).show());
        }
        findViewById(R.id.depart).setOnClickListener(v -> Toast.makeText(this,
                getString(R.string.booking, reversed ? "MARS" : "DCA", reversed ? "DCA" : "MARS",
                        travellers, oneWay.isChecked() ? "单程" : "往返"), Toast.LENGTH_LONG).show());
        updateRoute();
    }

    private void setTabIcon(int viewId, int drawableId) {
        Drawable icon = getDrawable(drawableId);
        int height = Math.round(30 * getResources().getDisplayMetrics().density);
        int width = Math.round((float) height * icon.getIntrinsicWidth() / icon.getIntrinsicHeight());
        icon.setBounds(0, 0, width, height);
        ((TextView) findViewById(viewId)).setCompoundDrawables(null, icon, null, null);
    }

    private void updateRoute() {
        ((TextView) findViewById(R.id.origin)).setText(reversed ? "MARS" : "DCA");
        ((TextView) findViewById(R.id.destination)).setText(reversed ? "DCA" : "MARS");
        ((Button) findViewById(R.id.travellers)).setText(getString(R.string.travellers, travellers));
        ((ImageButton) findViewById(R.id.swap)).setImageResource(
                oneWay.isChecked() ? R.drawable.single_arrow : R.drawable.double_arrows);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putBoolean("reversed", reversed);
        out.putInt("travellers", travellers);
        out.putBoolean("one_way", oneWay.isChecked());
        super.onSaveInstanceState(out);
    }
}
