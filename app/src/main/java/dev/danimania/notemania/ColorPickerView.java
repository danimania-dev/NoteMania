package dev.danimania.notemania;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

public class ColorPickerView extends View {

    public interface OnColorChangedListener {
        void onColorChanged(int color);
    }

    private static final int[] HUE_COLORS = {
            0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000
    };

    private static final int MODE_NONE = 0;
    private static final int MODE_SV = 1;
    private static final int MODE_HUE = 2;

    private final float density = getResources().getDisplayMetrics().density;
    private final float[] hsv = {0f, 1f, 1f};

    private final Paint svPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint svValueOverlayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint huePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint indicatorOuterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint indicatorInnerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF svRect = new RectF();
    private final RectF hueRect = new RectF();

    private float cachedHue = -1f;
    private int activeMode = MODE_NONE;
    private OnColorChangedListener colorChangedListener;

    public ColorPickerView(Context context) {
        this(context, null);
    }

    public ColorPickerView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(1f * density);
        borderPaint.setColor(0x33888888);

        indicatorOuterPaint.setStyle(Paint.Style.STROKE);
        indicatorOuterPaint.setStrokeWidth(2.5f * density);
        indicatorOuterPaint.setColor(Color.WHITE);

        indicatorInnerPaint.setStyle(Paint.Style.STROKE);
        indicatorInnerPaint.setStrokeWidth(1.2f * density);
        indicatorInnerPaint.setColor(0xCC000000);
    }

    public void setOnColorChangedListener(@Nullable OnColorChangedListener listener) {
        this.colorChangedListener = listener;
    }

    public int getColor() {
        return Color.HSVToColor(hsv);
    }

    public void setColor(int color) {
        Color.colorToHSV(color, hsv);
        cachedHue = -1f;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredWidth = Math.round(200 * density);
        int desiredHeight = Math.round((136 + 10 + 18 + 8) * density);

        int width = resolveSize(desiredWidth, widthMeasureSpec);
        int height = resolveSize(desiredHeight, heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);

        float pad = 4 * density;
        float gap = 10 * density;
        float hueHeight = 18 * density;

        svRect.set(pad, pad, w - pad, h - pad - hueHeight - gap);
        hueRect.set(pad, svRect.bottom + gap, w - pad, h - pad);

        svValueOverlayPaint.setShader(new LinearGradient(
                0f, svRect.top, 0f, svRect.bottom,
                Color.TRANSPARENT, Color.BLACK, Shader.TileMode.CLAMP
        ));
        huePaint.setShader(new LinearGradient(
                hueRect.left, 0f, hueRect.right, 0f,
                HUE_COLORS, null, Shader.TileMode.CLAMP
        ));
        cachedHue = -1f;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (svRect.isEmpty() || hueRect.isEmpty()) return;

        if (cachedHue != hsv[0]) {
            int pureHue = Color.HSVToColor(new float[]{hsv[0], 1f, 1f});
            svPaint.setShader(new LinearGradient(
                    svRect.left, 0f, svRect.right, 0f,
                    Color.WHITE, pureHue, Shader.TileMode.CLAMP
            ));
            cachedHue = hsv[0];
        }

        float svRadius = 8 * density;
        canvas.drawRoundRect(svRect, svRadius, svRadius, svPaint);
        canvas.drawRoundRect(svRect, svRadius, svRadius, svValueOverlayPaint);
        canvas.drawRoundRect(svRect, svRadius, svRadius, borderPaint);

        float hueRadius = hueRect.height() / 2f;
        canvas.drawRoundRect(hueRect, hueRadius, hueRadius, huePaint);
        canvas.drawRoundRect(hueRect, hueRadius, hueRadius, borderPaint);

        float svX = svRect.left + hsv[1] * svRect.width();
        float svY = svRect.top + (1f - hsv[2]) * svRect.height();
        drawIndicator(canvas, svX, svY, 7 * density);

        float hueX = hueRect.left + (hsv[0] / 360f) * hueRect.width();
        float hueY = hueRect.centerY();
        drawIndicator(canvas, hueX, hueY, hueRect.height() / 2f + 1.5f * density);
    }

    private void drawIndicator(Canvas canvas, float cx, float cy, float radius) {
        canvas.drawCircle(cx, cy, radius, indicatorOuterPaint);
        canvas.drawCircle(cx, cy, radius - 1.5f * density, indicatorInnerPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (y >= hueRect.top - 6 * density) {
                    activeMode = MODE_HUE;
                } else {
                    activeMode = MODE_SV;
                }
                updateFromPoint(x, y);
                return true;

            case MotionEvent.ACTION_MOVE:
                if (activeMode != MODE_NONE) {
                    updateFromPoint(x, y);
                    return true;
                }
                break;

            case MotionEvent.ACTION_UP:
                if (activeMode != MODE_NONE) {
                    updateFromPoint(x, y);
                    activeMode = MODE_NONE;
                    performClick();
                    return true;
                }
                break;

            case MotionEvent.ACTION_CANCEL:
                activeMode = MODE_NONE;
                return true;
        }

        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private void updateFromPoint(float x, float y) {
        if (activeMode == MODE_SV && svRect.width() > 0 && svRect.height() > 0) {
            float sat = clamp01((x - svRect.left) / svRect.width());
            float val = clamp01(1f - (y - svRect.top) / svRect.height());
            hsv[1] = sat;
            hsv[2] = val;
        } else if (activeMode == MODE_HUE && hueRect.width() > 0) {
            float hueNorm = clamp01((x - hueRect.left) / hueRect.width());
            hsv[0] = hueNorm * 360f;
            cachedHue = -1f;
        } else {
            return;
        }

        invalidate();
        if (colorChangedListener != null) {
            colorChangedListener.onColorChanged(getColor());
        }
    }

    private static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
