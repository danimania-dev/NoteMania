package dev.danimania.notemania;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import org.json.JSONException;

import java.io.IOException;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int MIN_THICKNESS_DP = 1;
    private static final int MAX_THICKNESS_DP = 30;
    private static final int MIN_CELL_SIZE_DP = 10;
    private static final int MAX_CELL_SIZE_DP = 80;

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
    private NoteStorage noteStorage;
    private ColorPickerPopup colorPickerPopup;
    private View selectedSwatch;
    private View eraserButton;
    private int activeRingColor;
    private String currentNoteTitle;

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
        noteStorage = new NoteStorage(this);

        ViewGroup rootLayout = findViewById(R.id.main);
        colorPickerPopup = new ColorPickerPopup(this, rootLayout, this::onColorPickedForSwatch);

        setupColorSwatches(findViewById(R.id.color_swatches));
        setupEraserButton(findViewById(R.id.eraser_button));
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

        updateToolSelection();
    }

    private void setupEraserButton(View button) {
        eraserButton = button;
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        eraserButton.setBackground(drawable);
        eraserButton.setOnClickListener(v -> {
            canvasSettings.setEraserEnabled(!canvasSettings.isEraserEnabled());
            updateToolSelection();
        });
        updateToolSelection();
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
            canvasSettings.setEraserEnabled(false);
            canvasSettings.setCurrentColor((int) v.getTag());
            updateToolSelection();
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
        canvasSettings.setEraserEnabled(false);
        canvasSettings.setCurrentColor(newColor);
        updateToolSelection();
    }

    private void updateToolSelection() {
        float density = getResources().getDisplayMetrics().density;
        int activeStrokePx = Math.round(2.5f * density);
        int inactiveStrokePx = Math.round(1f * density);
        boolean eraserActive = canvasSettings.isEraserEnabled();

        for (View swatch : swatchViews) {
            boolean isSelected = !eraserActive && swatch == selectedSwatch;
            GradientDrawable drawable = (GradientDrawable) swatch.getBackground();
            drawable.setStroke(
                    isSelected ? activeStrokePx : inactiveStrokePx,
                    isSelected ? activeRingColor : 0x44888888
            );
            float scale = isSelected ? 1.15f : 1.0f;
            swatch.setScaleX(scale);
            swatch.setScaleY(scale);
        }

        if (eraserButton != null) {
            GradientDrawable drawable = (GradientDrawable) eraserButton.getBackground();
            drawable.setColor(eraserActive ? 0x22888888 : Color.TRANSPARENT);
            drawable.setStroke(
                    eraserActive ? activeStrokePx : inactiveStrokePx,
                    eraserActive ? activeRingColor : 0x44888888
            );
            float scale = eraserActive ? 1.15f : 1.0f;
            eraserButton.setScaleX(scale);
            eraserButton.setScaleY(scale);
        }
    }

    private void setupThicknessControl(SeekBar seekBar, TextView label) {
        seekBar.setMax(MAX_THICKNESS_DP - MIN_THICKNESS_DP);

        int initialThickness = clamp(
                Math.round(canvasSettings.getThicknessDp()),
                MIN_THICKNESS_DP,
                MAX_THICKNESS_DP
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

        MaterialButtonToggleGroup bgModeGroup = dialogView.findViewById(R.id.dialog_bg_mode_group);
        View cellSizeHeader = dialogView.findViewById(R.id.dialog_cell_size_header);
        TextView cellSizeValue = dialogView.findViewById(R.id.dialog_cell_size_value);
        SeekBar cellSizeSeekBar = dialogView.findViewById(R.id.dialog_cell_size_seekbar);
        MaterialSwitch debugSwitch = dialogView.findViewById(R.id.dialog_debug_switch);

        bgModeGroup.check(buttonIdForMode(canvasSettings.getBackgroundMode()));
        updateCellSizeEnabledState(cellSizeHeader, cellSizeSeekBar, canvasSettings.getBackgroundMode());

        bgModeGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            BackgroundMode mode = modeForButtonId(checkedId);
            canvasSettings.setBackgroundMode(mode);
            updateCellSizeEnabledState(cellSizeHeader, cellSizeSeekBar, mode);
            canvasView.invalidate();
        });

        cellSizeSeekBar.setMax(MAX_CELL_SIZE_DP - MIN_CELL_SIZE_DP);
        int initialCellSize = clamp(
                Math.round(canvasSettings.getBackgroundCellSizeDp()),
                MIN_CELL_SIZE_DP,
                MAX_CELL_SIZE_DP
        );
        cellSizeSeekBar.setProgress(initialCellSize - MIN_CELL_SIZE_DP);
        cellSizeValue.setText(getString(R.string.thickness_dp_format, initialCellSize));
        cellSizeSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int cellSizeDp = MIN_CELL_SIZE_DP + progress;
                canvasSettings.setBackgroundCellSizeDp(cellSizeDp);
                cellSizeValue.setText(getString(R.string.thickness_dp_format, cellSizeDp));
                canvasView.invalidate();
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }
        });

        debugSwitch.setChecked(canvasView.isShowDebugInfo());
        debugSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                canvasView.setShowDebugInfo(isChecked)
        );

        AlertDialog settingsDialog = createRectangularDialogBuilder(rootLayout)
                .setTitle(R.string.settings_title)
                .setView(dialogView)
                .setPositiveButton(R.string.settings_close, null)
                .create();

        dialogView.findViewById(R.id.dialog_save_note_button).setOnClickListener(v ->
                openSaveNoteDialog(settingsDialog)
        );

        dialogView.findViewById(R.id.dialog_load_note_button).setOnClickListener(v ->
                openLoadNoteDialog(settingsDialog)
        );

        dialogView.findViewById(R.id.dialog_reset_view_button).setOnClickListener(v ->
                canvasView.resetView()
        );

        dialogView.findViewById(R.id.dialog_clear_canvas_button).setOnClickListener(v -> {
            canvasView.clearStrokes();
            currentNoteTitle = null;
        });

        settingsDialog.show();
    }

    private void openSaveNoteDialog(@Nullable AlertDialog parentSettingsDialog) {
        ViewGroup rootLayout = findViewById(R.id.main);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_save_note, rootLayout, false);
        EditText titleInput = dialogView.findViewById(R.id.save_note_title_input);

        String defaultTitle = currentNoteTitle != null && !currentNoteTitle.trim().isEmpty()
                ? currentNoteTitle
                : "Note " + new SimpleDateFormat("MMM d HH:mm", Locale.getDefault()).format(new Date());
        titleInput.setText(defaultTitle);
        titleInput.selectAll();

        AlertDialog saveDialog = createRectangularDialogBuilder(rootLayout)
                .setTitle(R.string.save_note_title)
                .setView(dialogView)
                .setNegativeButton(R.string.save_note_cancel, null)
                .setPositiveButton(R.string.save_note_confirm, null)
                .create();

        saveDialog.setOnShowListener(d ->
                saveDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                    String title = titleInput.getText().toString().trim();
                    if (title.isEmpty()) {
                        titleInput.setError(getString(R.string.save_note_empty_error));
                        return;
                    }
                    try {
                        noteStorage.saveNote(title, canvasView.getStrokes(), canvasSettings);
                        currentNoteTitle = title;
                        Toast.makeText(
                                this,
                                getString(R.string.save_note_success, title),
                                Toast.LENGTH_SHORT
                        ).show();
                        saveDialog.dismiss();
                        if (parentSettingsDialog != null) {
                            parentSettingsDialog.dismiss();
                        }
                    } catch (IOException | JSONException e) {
                        Toast.makeText(this, R.string.save_note_error, Toast.LENGTH_SHORT).show();
                    }
                })
        );

        saveDialog.show();
    }

    private void openLoadNoteDialog(@Nullable AlertDialog parentSettingsDialog) {
        ViewGroup rootLayout = findViewById(R.id.main);
        List<NoteStorage.SavedNoteInfo> notes = noteStorage.listNotes();

        if (notes.isEmpty()) {
            createRectangularDialogBuilder(rootLayout)
                    .setTitle(R.string.load_note_title)
                    .setMessage(R.string.load_note_empty)
                    .setPositiveButton(R.string.settings_close, null)
                    .show();
            return;
        }

        ScrollView scrollView = new ScrollView(this);
        LinearLayout listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        scrollView.addView(listContainer);

        AlertDialog loadDialog = createRectangularDialogBuilder(rootLayout)
                .setTitle(R.string.load_note_title)
                .setView(scrollView)
                .setNegativeButton(R.string.save_note_cancel, null)
                .create();

        populateSavedNotesList(listContainer, notes, loadDialog, parentSettingsDialog);
        loadDialog.show();
    }

    private void populateSavedNotesList(LinearLayout listContainer, List<NoteStorage.SavedNoteInfo> notes, AlertDialog loadDialog, @Nullable AlertDialog parentSettingsDialog) {
        listContainer.removeAllViews();
        DateFormat dateFormat = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT);

        for (NoteStorage.SavedNoteInfo note : notes) {
            View row = getLayoutInflater().inflate(R.layout.item_saved_note, listContainer, false);
            TextView titleView = row.findViewById(R.id.note_item_title);
            TextView metaView = row.findViewById(R.id.note_item_meta);
            View deleteBtn = row.findViewById(R.id.note_item_delete);

            titleView.setText(note.title);
            metaView.setText(getString(
                    R.string.load_note_meta_format,
                    note.strokeCount,
                    dateFormat.format(new Date(note.lastModifiedMs))
            ));

            row.setOnClickListener(v -> {
                try {
                    currentNoteTitle = noteStorage.loadNote(note.fileName, canvasView);
                    Toast.makeText(
                            this,
                            getString(R.string.load_note_success, currentNoteTitle),
                            Toast.LENGTH_SHORT
                    ).show();
                    loadDialog.dismiss();
                    if (parentSettingsDialog != null) {
                        parentSettingsDialog.dismiss();
                    }
                } catch (IOException | JSONException e) {
                    Toast.makeText(this, R.string.load_note_error, Toast.LENGTH_SHORT).show();
                }
            });

            deleteBtn.setOnClickListener(v -> {
                if (noteStorage.deleteNote(note.fileName)) {
                    if (note.title.equals(currentNoteTitle)) {
                        currentNoteTitle = null;
                    }
                    List<NoteStorage.SavedNoteInfo> remaining = noteStorage.listNotes();
                    if (remaining.isEmpty()) {
                        loadDialog.dismiss();
                    } else {
                        populateSavedNotesList(listContainer, remaining, loadDialog, parentSettingsDialog);
                    }
                }
            });

            listContainer.addView(row);
        }
    }

    private MaterialAlertDialogBuilder createRectangularDialogBuilder(ViewGroup rootLayout) {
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
        return new MaterialAlertDialogBuilder(this).setBackground(rectBackground);
    }

    private static void updateCellSizeEnabledState(View header, SeekBar seekBar, BackgroundMode mode) {
        boolean enabled = mode != BackgroundMode.NONE;
        seekBar.setEnabled(enabled);
        header.setAlpha(enabled ? 1.0f : 0.45f);
        seekBar.setAlpha(enabled ? 1.0f : 0.45f);
    }

    private static int buttonIdForMode(BackgroundMode mode) {
        if (mode == BackgroundMode.GRID) return R.id.dialog_bg_grid;
        if (mode == BackgroundMode.LINES) return R.id.dialog_bg_lines;
        return R.id.dialog_bg_none;
    }

    private static BackgroundMode modeForButtonId(int id) {
        if (id == R.id.dialog_bg_grid) return BackgroundMode.GRID;
        if (id == R.id.dialog_bg_lines) return BackgroundMode.LINES;
        return BackgroundMode.NONE;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
