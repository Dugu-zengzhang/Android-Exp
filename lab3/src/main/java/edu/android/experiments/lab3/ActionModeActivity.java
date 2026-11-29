package edu.android.experiments.lab3;

import android.os.Bundle;
import android.util.SparseBooleanArray;
import android.view.ActionMode;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.AbsListView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Arrays;

public final class ActionModeActivity extends BaseActivity {
    private ArrayList<String> items;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setTitle(R.string.open_action);
        setContentView(R.layout.activity_action_mode);
        items = state == null ? null : state.getStringArrayList("items");
        if (items == null) {
            items = new ArrayList<>(Arrays.asList("One", "Two", "Three", "Four", "Five"));
        }
        ListView list = findViewById(R.id.selection_list);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.row_selection,
                R.id.selection_name, items);
        list.setAdapter(adapter);
        list.setEmptyView(findViewById(R.id.empty_list));
        list.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE_MODAL);
        list.setMultiChoiceModeListener(new AbsListView.MultiChoiceModeListener() {
            @Override
            public boolean onCreateActionMode(ActionMode mode, Menu menu) {
                mode.getMenuInflater().inflate(R.menu.selection_menu, menu);
                return true;
            }

            @Override
            public void onItemCheckedStateChanged(ActionMode mode, int position,
                    long id, boolean checked) {
                int count = list.getCheckedItemCount();
                mode.setTitle(getString(R.string.selection_count, count));
                if (count == 0) mode.finish();
            }

            @Override
            public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
                return false;
            }

            @Override
            public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
                if (item.getItemId() != R.id.delete_selected) return false;
                SparseBooleanArray selected = list.getCheckedItemPositions();
                int count = list.getCheckedItemCount();
                // Remove from the end so deleting one row cannot shift a later target.
                for (int i = items.size() - 1; i >= 0; i--) {
                    if (selected.get(i)) items.remove(i);
                }
                mode.finish();
                adapter.notifyDataSetChanged();
                Toast.makeText(ActionModeActivity.this,
                        getString(R.string.deleted_count, count), Toast.LENGTH_SHORT).show();
                return true;
            }

            @Override
            public void onDestroyActionMode(ActionMode mode) {
                list.clearChoices();
                list.requestLayout();
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putStringArrayList("items", new ArrayList<>(items));
        super.onSaveInstanceState(outState);
    }
}
