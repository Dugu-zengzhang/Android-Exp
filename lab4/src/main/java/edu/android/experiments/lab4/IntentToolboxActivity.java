package edu.android.experiments.lab4;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;
import androidx.annotation.Nullable;

/**
 * 实验二：用隐式 Intent 调用系统或其他应用，演示 Action / Data / MIME Type
 * 的匹配方式，并在目标应用缺失时给出提示。
 */
public final class IntentToolboxActivity extends BaseActivity {
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_intent_toolbox);
        findViewById(R.id.btn_web).setOnClickListener(view ->
                launch(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.android.com/"))));
        findViewById(R.id.btn_dial).setOnClickListener(view ->
                launch(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:10086"))));
        findViewById(R.id.btn_sms).setOnClickListener(view -> openSms());
        findViewById(R.id.btn_map).setOnClickListener(view ->
                launch(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=天安门"))));
        findViewById(R.id.btn_mail).setOnClickListener(view -> openMail());
        findViewById(R.id.btn_share).setOnClickListener(view -> shareText());
        findViewById(R.id.btn_settings).setOnClickListener(view ->
                launch(new Intent(Settings.ACTION_SETTINGS)));
    }

    private void openSms() {
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:10086"));
        intent.putExtra("sms_body", "这是实验4的短信演示内容。");
        launch(intent);
    }

    private void openMail() {
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:demo@example.com"));
        intent.putExtra(Intent.EXTRA_SUBJECT, "实验4 邮件演示");
        intent.putExtra(Intent.EXTRA_TEXT, "这是一封预填了收件人、主题和正文的邮件。");
        launch(intent);
    }

    private void shareText() {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, "来自实验4 Intent 工具箱的分享文本。");
        launch(intent);
    }

    private void launch(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException error) {
            Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show();
        }
    }
}
