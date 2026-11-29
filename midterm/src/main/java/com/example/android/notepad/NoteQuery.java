package com.example.android.notepad;

import java.util.ArrayList;
import java.util.List;

/** Parameter binding keeps quote characters safe; escaping makes % and _ literal. */
final class NoteQuery {
    final String selection;
    final String[] args;
    final String order;
    NoteQuery(String keyword, String category, int sort) { this(keyword, category, sort, 0); }

    NoteQuery(String keyword, String category, int sort, int mode) { this(keyword, category, sort, mode, false); }

    NoteQuery(String keyword, String category, int sort, int mode, boolean ascending) {
        List<String> clauses = new ArrayList<>();
        List<String> values = new ArrayList<>();
        if (!keyword.isEmpty()) {
            clauses.add("(title LIKE ? ESCAPE '\\' OR note LIKE ? ESCAPE '\\')");
            String escaped = keyword.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
            values.add("%" + escaped + "%");
            values.add("%" + escaped + "%");
        }
        if (!category.isEmpty()) { clauses.add("category = ?"); values.add(category); }
        if (mode == 1) { clauses.add("deleted = 1"); }
        else if (mode == 2) { clauses.add("deleted = 0"); clauses.add("favorite = 1"); }
        else { clauses.add("deleted = 0"); }
        selection = clauses.isEmpty() ? null : String.join(" AND ", clauses);
        args = values.isEmpty() ? null : values.toArray(new String[0]);
        String field;
        switch (sort) {
            case 1: field = "category"; break;
            case 2: field = "created"; break;
            case 3: field = "done"; break;
            default: field = "modified"; break;
        }
        order = "pinned DESC, " + field + (ascending ? " ASC" : " DESC") + ", _id DESC";
    }
}
