package dev.danimania.notemania;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.annotation.NonNull;
public class ColorPickerPopup {

    public interface OnColorSelectedListener {
        void onColorSelected(View anchorSwatch, int newColor);
    }

    private final PopupWindow popupWindow;
    private final View contentView;
    private final ColorPickerView colorPickerView;
    private final GradientDrawable previewDrawable;
    private final TextView hexLabel;
    private final OnColorSelectedListener listener;

    private View currentAnchor;

    public ColorPickerPopup(@NonNull Context context, @NonNull ViewGroup parent, @NonNull OnColorSelectedListener listener) {
        this.listener = listener;

        contentView = LayoutInflater.from(context).inflate(R.layout.popup_color_picker, parent, false);
        colorPickerView = contentView.findViewById(R.id.color_picker_view);
        View previewDot = contentView.findViewById(R.id.color_preview_dot);
        hexLabel = contentView.findViewById(R.id.color_hex_label);

        previewDrawable = new GradientDrawable();
        previewDrawable.setShape(GradientDrawable.OVAL);
        previewDrawable.setStroke(
                Math.round(1f * context.getResources().getDisplayMetrics().density),
                0x44888888
        );
        previewDot.setBackground(previewDrawable);

        popupWindow = new PopupWindow(
                contentView,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                false
        );
        popupWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popupWindow.setOutsideTouchable(true);
        popupWindow.setTouchable(true);

        colorPickerView.setOnColorChangedListener(color -> {
            updatePreview(color);
            if (currentAnchor != null) {
                this.listener.onColorSelected(currentAnchor, color);
            }
        });
    }

    public void showForSwatch(@NonNull View anchorSwatch, int initialColor) {
        currentAnchor = anchorSwatch;
        colorPickerView.setColor(initialColor);
        updatePreview(initialColor);

        contentView.measure(
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        );

        int popupW = contentView.getMeasuredWidth();
        int popupH = contentView.getMeasuredHeight();
        int[] loc = new int[2];
        anchorSwatch.getLocationInWindow(loc);

        View rootView = anchorSwatch.getRootView();
        float density = anchorSwatch.getResources().getDisplayMetrics().density;
        int outerPad = Math.round(12 * density);
        int edgeMargin = Math.round(8 * density);
        int gap = Math.round(4 * density);

        int minX = edgeMargin - outerPad;
        int maxX = Math.max(minX, rootView.getWidth() - popupW - edgeMargin + outerPad);
        int x = loc[0] + anchorSwatch.getWidth() / 2 - popupW / 2;
        x = Math.max(minX, Math.min(maxX, x));

        int y = loc[1] - popupH + outerPad - gap;
        if (y + outerPad < edgeMargin) {
            y = loc[1] + anchorSwatch.getHeight() - outerPad + gap;
        }

        if (popupWindow.isShowing()) {
            popupWindow.update(x, y, -1, -1);
        } else {
            popupWindow.showAtLocation(rootView, Gravity.NO_GRAVITY, x, y);
        }
    }

    public void dismiss() {
        currentAnchor = null;
        if (popupWindow.isShowing()) {
            popupWindow.dismiss();
        }
    }

    private void updatePreview(int color) {
        previewDrawable.setColor(color);
        hexLabel.setText(String.format("#%06X", 0xFFFFFF & color));
    }
}
