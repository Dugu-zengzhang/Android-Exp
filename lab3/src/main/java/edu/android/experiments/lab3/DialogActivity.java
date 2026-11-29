package edu.android.experiments.lab3;

import android.os.Bundle;
import android.widget.TextView;

public final class DialogActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setTitle(R.string.open_dialog);
        setContentView(R.layout.activity_dialog);
        if (state != null) {
            ((TextView) findViewById(R.id.login_result)).setText(state.getString("result", ""));
        }
        findViewById(R.id.show_dialog).setOnClickListener(view -> {
            if (getSupportFragmentManager().findFragmentByTag("sign_in") == null) {
                new SignInDialog().show(getSupportFragmentManager(), "sign_in");
            }
        });
        getSupportFragmentManager().setFragmentResultListener("sign_in_result", this,
                (key, result) -> ((TextView) findViewById(R.id.login_result))
                        .setText(getString(R.string.signed_in, result.getString("username"))));
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString("result", ((TextView) findViewById(R.id.login_result)).getText().toString());
        super.onSaveInstanceState(outState);
    }
}
