package dev.danimania.notemania;

public class NoteCanvasSettings {
    private int currentColor;
    private float thicknessDp;

    private Point offset;
    private float zoom;

    private BackgroundMode backgroundMode;
    private float backgroundCellSizeDp;
    private boolean eraserEnabled;

    public NoteCanvasSettings(int currentColor, float thicknessDp) {
        this.currentColor = currentColor;
        this.thicknessDp = thicknessDp;

        this.offset = new Point();
        this.zoom = 1.0f;
        this.backgroundMode = BackgroundMode.NONE;
        this.backgroundCellSizeDp = 24.0f;
        this.eraserEnabled = false;
    }

    public int getCurrentColor() {
        return currentColor;
    }

    public float getThicknessDp() {
        return thicknessDp;
    }

    public Point getOffset() {
        return offset;
    }

    public float getZoom() {
        return zoom;
    }

    public BackgroundMode getBackgroundMode() {
        return backgroundMode;
    }

    public float getBackgroundCellSizeDp() {
        return backgroundCellSizeDp;
    }

    public boolean isEraserEnabled() {
        return eraserEnabled;
    }

    public void setCurrentColor(int currentColor) {
        this.currentColor = currentColor;
    }

    public void setThicknessDp(float thicknessDp) {
        this.thicknessDp = thicknessDp;
    }

    public void setOffset(Point offset) {
        this.offset = offset;
    }

    public void setZoom(float zoom) {
        this.zoom = zoom;
    }

    public void setBackgroundMode(BackgroundMode backgroundMode) {
        this.backgroundMode = backgroundMode != null ? backgroundMode : BackgroundMode.NONE;
    }

    public void setBackgroundCellSizeDp(float backgroundCellSizeDp) {
        this.backgroundCellSizeDp = Math.max(4.0f, backgroundCellSizeDp);
    }

    public void setEraserEnabled(boolean eraserEnabled) {
        this.eraserEnabled = eraserEnabled;
    }
}
