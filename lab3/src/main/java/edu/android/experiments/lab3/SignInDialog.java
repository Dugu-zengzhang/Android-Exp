package edu.android.experiments.lab3;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

/** The sample validates input locally; it never stores or sends the password. */
public final class SignInDialog extends DialogFragment {
    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View form = getLayoutInflater().inflate(R.layout.dialog_sign_in, null);
        EditText username = form.findViewById(R.id.username);
        EditText password = form.findViewById(R.id.password);
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(form)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.sign_in, null)
                .create();
        // Replace the default listener so invalid input does not close the dialog.
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String name = username.getText().toString().trim();
                    if (name.isEmpty()) {
                        username.setError(getString(R.string.username_required));
                        username.requestFocus();
                        return;
                    }
                    if (password.getText().toString().isEmpty()) {
                        password.setError(getString(R.string.password_required));
                        password.requestFocus();
                        return;
                    }
                    Bundle result = new Bundle();
                    result.putString("username", name);
                    getParentFragmentManager().setFragmentResult("sign_in_result", result);
                    password.getText().clear();
                    dismiss();
                }));
        return dialog;
    }
}
