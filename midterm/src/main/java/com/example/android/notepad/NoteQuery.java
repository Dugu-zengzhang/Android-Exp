package com.example.android.notepad;

import java.util.ArrayList;
import java.util.List;

/** Parameter binding keeps quote characters safe; escaping makes % and _ literal. */
final class NoteQuery {
    final String selection;
    final String[] args;
    final String order;
    NoteQuery(String keyword, String category, int sort) {
        List<String> clauses = new ArrayList<>();
        List<String> values = new ArrayList<>();
        if (!keyword.isEmpty()) {
            clauses.add("(title LIKE ? ESCAPE '\\' OR note LIKE ? ESCAPE '\\')");
            String escaped = keyword.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
            values.add("%" + escaped + "%");
            values.add("%" + escaped + "%");
        }
        if (!category.isEmpty()) { clauses.add("category = ?"); values.add(category); }
        selection = clauses.isEmpty() ? null : String.join(" AND ", clauses);
        args = values.isEmpty() ? null : values.toArray(new String[0]);
        String[] sorts = {"modified DESC", "created ASC", "title COLLATE NOCASE ASC"};
        order = "pinned DESC, " + sorts[Math.max(0, Math.min(sort, 2))] + ", _id DESC";
    }
}
