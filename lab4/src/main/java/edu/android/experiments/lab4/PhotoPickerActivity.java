package edu.android.experiments.lab4;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;

/**
 * 实验一：通过 Activity Result API 打开系统照片选择器（Photo Picker），
 * 选中的图片回到本页预览，再次选择会覆盖上一次的结果。
 */
public final class PhotoPickerActivity extends BaseActivity {
    private ImageView preview;
    private TextView hint;
    private TextView selectedLabel;
    private Button choose;
    private Button reselect;
    private Uri selected;

    private final ActivityResultLauncher<PickVisualMediaRequest> picker =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    selected = uri;
                    render();
                }
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_photo_picker);
        preview = findViewById(R.id.preview);
        hint = findViewById(R.id.hint);
        selectedLabel = findViewById(R.id.selected_label);
        choose = findViewById(R.id.choose);
        reselect = findViewById(R.id.reselect);
        View.OnClickListener open = view -> picker.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
        choose.setOnClickListener(open);
        reselect.setOnClickListener(open);
        if (savedInstanceState != null) {
            String value = savedInstanceState.getString("selected");
            if (value != null) {
                selected = Uri.parse(value);
            }
        }
        render();
    }

    private void render() {
        boolean hasImage = selected != null;
        hint.setVisibility(hasImage ? View.GONE : View.VISIBLE);
        selectedLabel.setVisibility(hasImage ? View.VISIBLE : View.GONE);
        preview.setVisibility(hasImage ? View.VISIBLE : View.GONE);
        choose.setVisibility(hasImage ? View.GONE : View.VISIBLE);
        reselect.setVisibility(hasImage ? View.VISIBLE : View.GONE);
        if (!hasImage) {
            preview.setImageDrawable(null);
            return;
        }
        try {
            // 对 ACTION_OPEN_DOCUMENT 回退路径可持久化读取权限；系统照片选择器是临时授权，忽略异常。
            getContentResolver().takePersistableUriPermission(
                    selected, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (RuntimeException ignored) {
            // 临时授权无法持久化，属于正常情况。
        }
        try (java.io.InputStream input = getContentResolver().openInputStream(selected)) {
            if (input == null) throw new java.io.IOException("empty stream");
            // 用 BitmapFactory 逐字节解码：系统照片选择器的 URI 可能不支持 ImageDecoder 需要的随机访问。
            android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeStream(input);
            if (bitmap == null) throw new java.io.IOException("decode failed");
            preview.setImageBitmap(bitmap);
        } catch (Exception error) {
            selected = null;
            Toast.makeText(this, R.string.photo_error, Toast.LENGTH_SHORT).show();
            render();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (selected != null) {
            outState.putString("selected", selected.toString());
        }
    }
}
