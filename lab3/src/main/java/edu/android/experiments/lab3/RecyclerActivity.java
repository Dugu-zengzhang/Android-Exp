package edu.android.experiments.lab3;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public final class RecyclerActivity extends BaseActivity {
    private AnimalAdapter adapter;
    private String lastSelected;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setTitle(R.string.open_recycler);
        setContentView(R.layout.activity_recycler);
        List<Animal> animals = Animal.initial();
        int count = state == null ? animals.size() : state.getInt("count", animals.size());
        for (int i = animals.size(); i < count; i++) animals.add(Animal.at(i));
        RecyclerView recycler = findViewById(R.id.animal_recycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        adapter = new AnimalAdapter(animals, animal -> {
            lastSelected = animal.name;
            showSelection();
            Toast.makeText(this, animal.name, Toast.LENGTH_SHORT).show();
        });
        recycler.setAdapter(adapter);
        if (state != null) lastSelected = state.getString("last_selected");
        showSelection();
        updateCount();
        findViewById(R.id.add_animal).setOnClickListener(view -> {
            Animal animal = Animal.at(adapter.getItemCount());
            adapter.append(animal);
            updateCount();
            recycler.smoothScrollToPosition(adapter.getItemCount() - 1);
            Toast.makeText(this, getString(R.string.record_added, animal.name), Toast.LENGTH_SHORT).show();
        });
    }

    private void updateCount() {
        ((TextView) findViewById(R.id.record_count))
                .setText(getString(R.string.record_count, adapter.getItemCount()));
    }

    private void showSelection() {
        TextView selection = findViewById(R.id.last_selected);
        selection.setVisibility(lastSelected == null ? View.GONE : View.VISIBLE);
        if (lastSelected != null) selection.setText(getString(R.string.selected_animal, lastSelected));
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt("count", adapter.getItemCount());
        outState.putString("last_selected", lastSelected);
        super.onSaveInstanceState(outState);
    }
}
