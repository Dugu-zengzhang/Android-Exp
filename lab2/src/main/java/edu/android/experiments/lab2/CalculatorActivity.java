package edu.android.experiments.lab2;

import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import java.math.BigDecimal;

public class CalculatorActivity extends BaseActivity {
    private EditText expression;
    private TextView result;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_calculator);
        expression = findViewById(R.id.expression);
        result = findViewById(R.id.result);
        int[] keys = {R.id.key0, R.id.key1, R.id.key2, R.id.key3, R.id.key4,
                R.id.key5, R.id.key6, R.id.key7, R.id.key8, R.id.key9,
                R.id.key_dot, R.id.key_divide, R.id.key_multiply, R.id.key_plus};
        for (int id : keys) findViewById(id).setOnClickListener(v -> insert(((Button) v).getText().toString()));
        findViewById(R.id.key_plus).setOnLongClickListener(v -> { insert("-"); return true; });
        findViewById(R.id.key_clear).setOnClickListener(v -> {
            expression.setText(""); expression.setError(null); result.setText("0.0");
        });
        findViewById(R.id.key_equals).setOnClickListener(v -> calculate());
        expression.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) { calculate(); return true; }
            return false;
        });
    }

    private void insert(String value) {
        int start = Math.max(0, expression.getSelectionStart());
        int end = Math.max(start, expression.getSelectionEnd());
        expression.getText().replace(start, end, value);
        expression.setError(null);
    }

    private void calculate() {
        try {
            double value = ExpressionEvaluator.evaluate(expression.getText().toString());
            result.setText(BigDecimal.valueOf(value).stripTrailingZeros().toPlainString());
            expression.setError(null);
        } catch (IllegalArgumentException error) {
            expression.setError(error.getMessage());
            result.setText("—");
        }
    }
}
