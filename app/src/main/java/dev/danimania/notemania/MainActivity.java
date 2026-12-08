package dev.danimania.notemania;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final int MIN_THICKNESS_DP = 1;
    private static final int MAX_THICKNESS_DP = 30;

    private static final int[] COLOR_PRESETS = {
            0xFF000000,
            0xFFFF0000,
            0xFF1976D2,
            0xFF388E3C,
            0xFFF57C00,
    };

    private final List<View> swatchViews = new ArrayList<>();
    private NoteCanvasView canvasView;
    private NoteCanvasSettings canvasSettings;
    private ColorPickerPopup colorPickerPopup;
    private View selectedSwatch;
    private int activeRingColor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        canvasView = findViewById(R.id.note_canvas);
        canvasSettings = canvasView.getSettings();
        ViewGroup rootLayout = findViewById(R.id.main);
        colorPickerPopup = new ColorPickerPopup(this, rootLayout, this::onColorPickedForSwatch);

        setupColorSwatches(findViewById(R.id.color_swatches));
        setupThicknessControl(
                findViewById(R.id.thickness_seekbar),
                findViewById(R.id.thickness_label)
        );

        findViewById(R.id.settings_button).setOnClickListener(v -> openSettingsDialog());
    }

    @Override
    protected void onDestroy() {
        if (colorPickerPopup != null) {
            colorPickerPopup.dismiss();
        }
        super.onDestroy();
    }

    private void setupColorSwatches(LinearLayout container) {
        activeRingColor = MaterialColors.getColor(
                container,
                com.google.android.material.R.attr.colorOnSurface,
                Color.DKGRAY
        );

        float density = getResources().getDisplayMetrics().density;
        int sizePx = Math.round(26 * density);
        int marginPx = Math.round(3 * density);
        int initialColor = canvasSettings.getCurrentColor();

        for (int color : COLOR_PRESETS) {
            View swatch = createColorSwatch(color, sizePx, marginPx);
            if (selectedSwatch == null && color == initialColor) {
                selectedSwatch = swatch;
            }
            swatchViews.add(swatch);
            container.addView(swatch);
        }

        updateSwatchSelection();
    }

    @NonNull
    private View createColorSwatch(int color, int sizePx, int marginPx) {
        View swatch = new View(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(sizePx, sizePx);
        params.setMargins(marginPx, marginPx, marginPx, marginPx);
        swatch.setLayoutParams(params);
        swatch.setTag(color);

        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(color);
        swatch.setBackground(drawable);

        swatch.setOnClickListener(v -> {
            selectedSwatch = v;
            canvasSettings.setCurrentColor((int) v.getTag());
            updateSwatchSelection();
        });

        swatch.setOnLongClickListener(v -> {
            colorPickerPopup.showForSwatch(v, (int) v.getTag());
            return true;
        });

        return swatch;
    }

    private void onColorPickedForSwatch(View swatch, int newColor) {
        swatch.setTag(newColor);
        GradientDrawable drawable = (GradientDrawable) swatch.getBackground();
        drawable.setColor(newColor);
        selectedSwatch = swatch;
        canvasSettings.setCurrentColor(newColor);
        updateSwatchSelection();
    }

    private void updateSwatchSelection() {
        float density = getResources().getDisplayMetrics().density;
        int activeStrokePx = Math.round(2.5f * density);
        int inactiveStrokePx = Math.round(1f * density);

        for (View swatch : swatchViews) {
            boolean isSelected = swatch == selectedSwatch;
            GradientDrawable drawable = (GradientDrawable) swatch.getBackground();
            drawable.setStroke(
                    isSelected ? activeStrokePx : inactiveStrokePx,
                    isSelected ? activeRingColor : 0x44888888
            );
            float scale = isSelected ? 1.15f : 1.0f;
            swatch.setScaleX(scale);
            swatch.setScaleY(scale);
        }
    }

    private void setupThicknessControl(SeekBar seekBar, TextView label) {
        seekBar.setMax(MAX_THICKNESS_DP - MIN_THICKNESS_DP);

        int initialThickness = Math.max(
                MIN_THICKNESS_DP,
                Math.min(MAX_THICKNESS_DP, Math.round(canvasSettings.getThicknessDp()))
        );
        seekBar.setProgress(initialThickness - MIN_THICKNESS_DP);
        label.setText(getString(R.string.thickness_dp_format, initialThickness));

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int thicknessDp = MIN_THICKNESS_DP + progress;
                canvasSettings.setThicknessDp(thicknessDp);
                label.setText(getString(R.string.thickness_dp_format, thicknessDp));
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }
        });
    }

    private void openSettingsDialog() {
        colorPickerPopup.dismiss();

        ViewGroup rootLayout = findViewById(R.id.main);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_settings, rootLayout, false);
        MaterialSwitch debugSwitch = dialogView.findViewById(R.id.dialog_debug_switch);

        debugSwitch.setChecked(canvasView.isShowDebugInfo());
        debugSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                canvasView.setShowDebugInfo(isChecked)
        );

        dialogView.findViewById(R.id.dialog_reset_view_button).setOnClickListener(v ->
                canvasView.resetView()
        );

        dialogView.findViewById(R.id.dialog_clear_canvas_button).setOnClickListener(v ->
                canvasView.clearStrokes()
        );

        GradientDrawable rectBackground = new GradientDrawable();
        rectBackground.setCornerRadius(0f);
        rectBackground.setColor(MaterialColors.getColor(
                rootLayout,
                com.google.android.material.R.attr.colorSurface,
                Color.WHITE
        ));
        rectBackground.setStroke(
                Math.round(1f * getResources().getDisplayMetrics().density),
                0x33888888
        );

        new MaterialAlertDialogBuilder(this)
                .setBackground(rectBackground)
                .setTitle(R.string.settings_title)
                .setView(dialogView)
                .setPositiveButton(R.string.settings_close, null)
                .show();
    }
}
